<template>
  <div class="aside-inner">
    <div class="logo-bar">
      <el-image class="logo-img" :src="logoUrl">
        <template #error>
          <el-icon class="logo-fallback">
            <Failed />
          </el-icon>
        </template>
      </el-image>
      <span v-show="!isCollapse" class="logo-text">公寓数据管理平台</span>
    </div>

    <el-menu :router="true" :default-active="activeIndex" class="el-menu-vertical-demo" :collapse="isCollapse"
      @open="handleOpen" @close="handleClose" @select="handleSelect" unique-opened>

      <el-menu-item index="/index">
        <el-icon>
          <HomeFilled />
        </el-icon>
        <template #title>
          <span>首页</span>
        </template>
      </el-menu-item>

      <el-sub-menu index="2">
        <template #title>
          <el-icon>
            <OfficeBuilding />
          </el-icon>
          <span>公寓管理</span>
        </template>

        <el-menu-item index="/apartmentManagement/apartmentManagement">
          <el-icon>
            <OfficeBuilding />
          </el-icon>
          <template #title>
            <span>公寓管理</span>
          </template>
        </el-menu-item>

        <el-menu-item index="/apartmentManagement/roomManagement">
          <el-icon>
            <Key />
          </el-icon>
          <template #title>
            <span>房间管理</span>
          </template>
        </el-menu-item>

        <el-menu-item index="/apartmentManagement/attributeManagement/attributeManagement">
          <el-icon>
            <Operation />
          </el-icon>
          <template #title>
            <span>属性管理</span>
          </template>
        </el-menu-item>
      </el-sub-menu>

      <el-sub-menu index="3">
        <template #title>
          <el-icon>
            <Notebook />
          </el-icon>
          <span>租赁管理</span>
        </template>
        <el-menu-item index="/leaseManagement/appointManagement">
          <el-icon>
            <Clock />
          </el-icon>
          <template #title>
            <span>看房预约管理</span>
          </template>
        </el-menu-item>
        <el-menu-item index="/leaseManagement/agreementManagement">
          <el-icon>
            <Document />
          </el-icon>
          <template #title>
            <span>租约管理</span>
          </template>
        </el-menu-item>


      </el-sub-menu>
      <el-menu-item index="/customerManagement">
        <el-icon>
          <User />
        </el-icon>
        <template #title>
          <span>客户管理</span>
        </template>
      </el-menu-item>
      <el-sub-menu v-if="canAccessStaff" index="5">
        <template #title>
          <el-icon>
            <Setting />
          </el-icon>
          <span>系统管理</span>
        </template>
        <el-menu-item v-if="canAccessPost" index="/system/postManagement">
          <el-icon>
            <Postcard />
          </el-icon>
          <template #title>
            <span>岗位管理</span>
          </template>
        </el-menu-item>
        <el-menu-item index="/system/staffsManagement">
          <el-icon>
            <UserFilled />
          </el-icon>
          <template #title>
            <span>员工管理</span>
          </template>
        </el-menu-item>
      </el-sub-menu>
    </el-menu>
  </div>
</template>

<script setup>
import {
  Document,
  Notebook,
  Failed,
  HomeFilled,
  Key,
  OfficeBuilding,
  Operation,
  Clock,
  User,
  Setting,
  Postcard,
  UserFilled
} from '@element-plus/icons-vue'
import logoUrl from '@/assets/icons/logo3.png'
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router';
import { resetScrollPosition } from '@/router';
import { resetListState } from '@/stores/listState';
import { addHeaderTabs } from '@/stores/state';
import { useUserStore } from '@/stores/user';
import { ROLE } from '@/config/config';
const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const canAccessStaff = computed(() => {
  const type = userStore.roleType
  return type === ROLE.ADMIN || type === ROLE.SUPER_ADMIN
})
const canAccessPost = computed(() => userStore.roleType === ROLE.SUPER_ADMIN)

// 当前该点亮哪一项菜单
const activeIndex = computed(() => route.meta.activeMenu ?? route.path)

defineProps({
  isCollapse: {
    type: Boolean,
    default: false,
  }
})


const handleSelect = (index) => {
  resetScrollPosition(index)
  resetListState(index)
  // 点的是当前页时，手动回到顶部
  if (index === route.path) {
    document.querySelector('.layout-main')?.scrollTo({ top: 0, behavior: 'smooth' })
  }
  // 把 path 解析成完整路由记录
  const target = router.resolve(index)
  addHeaderTabs({
    topic: target.meta.title ?? index,
    path: target.path,
  })

}

const handleOpen = (key, keyPath) => {
  console.log(key, keyPath)
}
const handleClose = (key, keyPath) => {
  console.log(key, keyPath)
}
</script>

<style>
/* el-menu 自带 border-right，但它只画在菜单自身高度上（展开 400px / 折叠后更矮），
   跟 .layout-aside 那条整屏的线对不齐，看着像断断续续的虚线。统一清掉，只留 aside 那条。
   选择器抬到 .el-menu.el-menu-vertical-demo 是为了压过 EP 的 .el-menu 默认值 */
.el-menu.el-menu-vertical-demo {
  border-right: none;
}

/* 宽度交给 .layout-aside 的 :width 统一控制，这里撑满就行，
   免得两处各写一个数字、改一处忘一处 */
.el-menu-vertical-demo:not(.el-menu--collapse) {
  width: 100%;
  min-height: 400px;
}
</style>

<style scoped>
.aside-inner {
  display: flex;
  flex-direction: column;
  height: 100%;


}

/* 选中那一项的蓝底。为什么要写成这样：
   1. .el-menu-item 是 el-menu 内部渲染出来的，不在本组件的模板里，
      加了 scoped 属性之后裸写选择器匹配不到，必须用 :deep() 钻进去；
   2. :deep() 展开后是 .aside-inner[data-v-x] .el-menu-item.is-active（四个类），
      优先级压得过 EP 那条 hover 规则 .el-menu-item:not(.is-disabled):hover
      （三个类），所以鼠标划过选中项时蓝底不会被 hover 的浅灰顶掉。
   底色本身定义在 index.vue 的 .layout-aside 里，跟其它配色放一起 */
.aside-inner :deep(.el-menu-item.is-active) {
  background-color: var(--aside-active-bg);
}

.logo-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  flex-shrink: 0;
  height: 60px;
  padding: 0 16px;
  overflow: hidden;
  white-space: nowrap;

}


.logo-img {
  width: 50px;
  height: 40px;
  flex-shrink: 0;
}

.logo-fallback {
  font-size: 32px;
  color: var(--el-text-color-placeholder);
}

.logo-text {
  font-size: 20px;
  font-weight: 600;
  /* 原来取 --el-text-color-primary（近黑），换成深色侧边栏后等于隐形。
     --aside-text-color 由 index.vue 的 .layout-aside 定义，
     CSS 变量会继承，这里直接取得到 —— 深色底的文字色只有那一个来源 */
  color: var(--aside-text-color);
}
</style>
