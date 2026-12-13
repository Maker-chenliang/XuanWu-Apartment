import {
  HOME_URL,
  LOGIN_URL,
  APP_TITLE,
  ROLE
} from '@/config/config'
import {
  createRouter,
  createWebHistory
} from 'vue-router'
import {
  ROUTER_WHITE_LIST
} from '@/config/config'
import {
  useUserStore
} from '@/stores/user'
import {
  ElMessage
} from 'element-plus'

// 每个路由各自的滚动位置。key 用 fullPath（带 id），不同房间的编辑页互不干扰
const scrollPositions = new Map()

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [{
      path: LOGIN_URL,
      component: () => import('@/views/login.vue'),
      meta: {
        title: '登录'
      },
    },
    {
      path: '/',
      component: () => import('@/layouts/index.vue'),
      redirect: HOME_URL,
      children: [{
          path: '/index',
          component: () => import('@/views/home.vue'),
          meta: {
            title: '首页'
          },
        },
        {
          path: '/apartmentManagement/apartmentManagement',
          component: () => import('@/views/apartmentManagement/apartmentManagement.vue'),
          meta: {
            title: '公寓管理',

          },

        },
        {
          path: '/apartmentManagement/addOrEditApartment/:id?',
          name: 'addOrEditApartment',
          component: () => import('@/views/apartmentManagement/addOrEditApartment.vue'),
          meta: {
            title: '编辑或新增公寓信息',
            // 值必须跟 aside.vue 里那个 el-menu-item 的 index 一模一样，
            activeMenu: '/apartmentManagement/apartmentManagement',
            // 编辑页不保留上次的滚动位置
            resetScroll: true
          }
        },
        {
          path: '/apartmentManagement/attributeManagement/attributeManagement',
          component: () => import(
            '@/views/apartmentManagement/attributeManagement/attributeManagement.vue'),
          meta: {
            title: '属性管理'
          }

        },
        {
          path: '/apartmentManagement/roomManagement',
          component: () => import('@/views/apartmentManagement/roomManagement.vue'),
          meta: {
            title: '房间管理'
          }
        },
        {
          path: '/apartmentManagement/addOrEditRoom/:id?',
          name: 'addOrEditRoom',
          component: () => import('@/views/apartmentManagement/addOrEditRoom.vue'),
          meta: {
            title: '编辑或新增房间信息',
            activeMenu: '/apartmentManagement/roomManagement',
            resetScroll: true
          }
        },
        {
          path: '/leaseManagement/agreementManagement',
          component: () => import('@/views/leaseManagement/agreementManagement.vue'),
          meta: {
            title: '租约管理'
          }
        },
        {
          path: '/leaseManagement/addOrEditAgreement/:id?',
          name: 'addOrEditAgreement',
          component: () => import('@/views/leaseManagement/addOrEditAgreement.vue'),
          meta: {
            title: '编辑或新增租约信息',
            activeMenu: '/leaseManagement/agreementManagement',
            resetScroll: true
          }
        },
        {
          path: '/leaseManagement/appointManagement',
          component: () => import('@/views/leaseManagement/appointmentManagement.vue'),
          meta: {
            title: '看房预约管理'
          }
        },
        {
          path: '/system/postManagement',
          component: () => import('@/views/system/postManagement.vue'),
          meta: {
            title: '岗位管理',
            // 只能超级管理员访问
            roles: [ROLE.SUPER_ADMIN]
          }
        },
        {
          path: '/system/staffsManagement',
          component: () => import('@/views/system/staffManagement.vue'),
          meta: {
            title: '员工管理',
            // 管理员 + 超级管理员访问
            roles: [ROLE.ADMIN, ROLE.SUPER_ADMIN]
          }
        },
        {
          path: '/customerManagement',
          component: () => import('@/views/customerManagement.vue'),
          meta: {
            title: '客户管理'
          }
        },

      ]
    },
    {
      path: '/:pathMatch(.*)*',
      component: () => import('@/views/404.vue'),
      meta: {
        title: '404'
      },
    },
  ],
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  // 已登录，还去登录页 → 回首页
  if (to.path === LOGIN_URL && userStore.token) {
    return HOME_URL
  }
  // 白名单放行
  if (ROUTER_WHITE_LIST.includes(to.path)) {
    return true
  }
  // 没登录 → 踢回登录页，记住原路径
  if (!userStore.token) {
    return {
      path: LOGIN_URL,
      query: {
        redirect: to.fullPath
      }
    }
  }

  // 角色校验
  const allowRoles = to.meta.roles
  if (allowRoles && !allowRoles.includes(userStore.roleType)) {
    ElMessage.error('没有访问该页面的权限')
    // 已经在首页就返回 false 取消导航
    return to.path === HOME_URL ? false : {
      path: HOME_URL
    }
  }
  return true
})

// 真正滚动的容器是布局里的 .layout-main（overflow-y: auto），不是 window。
// vue-router 的 scrollBehavior 只认 window，所以这里自己按路由存取。
const getScrollContainer = () => document.querySelector('.layout-main')

// 离开前：把当前页面的位置记下来
router.beforeEach((to, from) => {
  if (to.fullPath === from.fullPath) return // 同一路由重复导航，不用记
  const main = getScrollContainer()
  if (main) scrollPositions.set(from.fullPath, main.scrollTop)
})

// 回来时：恢复对应路由的位置
router.afterEach((to) => {
  // 浏览器标签页标题：页面名 - 应用名
  document.title = to.meta.title ? `${to.meta.title} - ${APP_TITLE}` : APP_TITLE

  const main = getScrollContainer()
  if (!main) return
  // 编辑类页面每次都从头开始；列表页则回到自己上次的位置
  const top = to.meta.resetScroll ? 0 : (scrollPositions.get(to.fullPath) ?? 0)
  // 新页面的数据是异步加载的，容器高度会从小变大。
  // 直接设一次会被浏览器按当前高度截断，所以在 1 秒内逐帧校正，直到位置对上
  const deadline = performance.now() + 1000
  const restore = () => {
    main.scrollTop = top
    if (top > 0 && Math.abs(main.scrollTop - top) > 1 && performance.now() < deadline) {
      requestAnimationFrame(restore)
    }
  }
  requestAnimationFrame(restore)
})

// 侧边栏点菜单时调用：丢掉这个路由记住的滚动位置，
// 这样从菜单进去永远是从顶部开始的
export function resetScrollPosition(path) {
  scrollPositions.delete(path)
  // fullPath 可能带 query（比如 ?page=2），一并清掉
  for (const key of scrollPositions.keys()) {
    if (key.startsWith(path + '?')) scrollPositions.delete(key)
  }
}

export default router
