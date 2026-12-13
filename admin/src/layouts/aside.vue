<template>
  <nav class="sidebar" :class="{ 'sidebar-collapsed': isCollapse }" aria-label="管理导航">
    <RouterLink
      :to="HOME_URL"
      class="sidebar-brand"
      aria-label="玄武公寓首页"
      @click="handleSelect(HOME_URL)"
    >
      <img :src="logoUrl" class="brand-logo" width="50" height="40" alt="" />
      <span v-if="!isCollapse" class="brand-name">玄武公寓</span>
    </RouterLink>

    <el-menu
      ref="menu"
      router
      unique-opened
      class="sidebar-menu"
      :collapse="isCollapse"
      :collapse-transition="false"
      :default-active="activeIndex"
      :default-openeds="activeGroup ? [activeGroup] : []"
      @select="handleSelect"
    >
      <el-menu-item :index="HOME_URL">
        <el-icon :size="24"><GridIcon /></el-icon>
        <template #title>首页</template>
      </el-menu-item>

      <el-sub-menu v-for="group in businessGroups" :key="group.id" :index="group.id">
        <template #title>
          <el-icon><component :is="group.icon" /></el-icon>
          <span>{{ group.title }}</span>
        </template>
        <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
          {{ item.title }}
        </el-menu-item>
      </el-sub-menu>

      <el-menu-item index="/customerManagement">
        <el-icon><User /></el-icon>
        <template #title>客户管理</template>
      </el-menu-item>

      <el-sub-menu v-if="canAccessStaff" index="system">
        <template #title>
          <el-icon><Setting /></el-icon>
          <span>系统管理</span>
        </template>
        <el-menu-item v-if="canAccessPost" index="/system/postManagement">岗位管理</el-menu-item>
        <el-menu-item index="/system/staffsManagement">员工管理</el-menu-item>
      </el-sub-menu>
    </el-menu>
  </nav>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Notebook, OfficeBuilding, Setting, User } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import logoUrl from '@/assets/icons/logo3.png'
import GridIcon from '@/components/GridIcon.vue'
import { HOME_URL, ROLE } from '@/config/config'
import { resetScrollPosition } from '@/router'
import { resetListState } from '@/stores/listState'
import { useUserStore } from '@/stores/user'

defineOptions({ name: 'AdminSidebar' })

const props = defineProps({ isCollapse: Boolean })
const emit = defineEmits(['navigate'])
const route = useRoute()
const userStore = useUserStore()
const menu = ref()

const businessGroups = [
  {
    id: 'apartments',
    title: '公寓管理',
    icon: OfficeBuilding,
    items: [
      { path: '/apartmentManagement/apartmentManagement', title: '公寓管理' },
      { path: '/apartmentManagement/roomManagement', title: '房间管理' },
      { path: '/apartmentManagement/attributeManagement/attributeManagement', title: '属性管理' },
    ],
  },
  {
    id: 'leases',
    title: '租赁管理',
    icon: Notebook,
    items: [
      { path: '/leaseManagement/appointManagement', title: '看房预约管理' },
      { path: '/leaseManagement/agreementManagement', title: '租约管理' },
    ],
  },
]

const canAccessStaff = computed(() => [ROLE.ADMIN, ROLE.SUPER_ADMIN].includes(userStore.roleType))
const canAccessPost = computed(() => userStore.roleType === ROLE.SUPER_ADMIN)
const activeIndex = computed(() => route.meta.activeMenu ?? route.path)
const activeGroup = computed(() => {
  const group = businessGroups.find(({ items }) => items.some(({ path }) => path === activeIndex.value))
  return group?.id ?? (canAccessStaff.value && activeIndex.value.startsWith('/system/') ? 'system' : '')
})

watch([activeGroup, () => props.isCollapse], ([group, collapsed]) => {
  if (group && !collapsed) menu.value?.open(group)
}, { flush: 'post' })

function handleSelect(path) {
  resetScrollPosition(path)
  resetListState(path)
  if (path === route.fullPath) {
    document.querySelector('.layout-main')?.scrollTo({ top: 0, behavior: 'smooth' })
  }
  emit('navigate')
}
</script>

<style scoped>
.sidebar {
  padding-bottom: 16px;
  --el-menu-base-level-padding: 20px;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--admin-muted);
  --el-menu-hover-text-color: var(--admin-ink);
  --el-menu-hover-bg-color: var(--admin-canvas);
  --el-menu-active-color: var(--admin-accent);
}

.sidebar-brand {
  display: flex;
  height: 76px;
  align-items: center;
  gap: 11px;
  padding: 0 16px;
  color: var(--admin-ink);
  text-decoration: none;
  white-space: nowrap;
}

.brand-logo {
  flex: none;
  object-fit: contain;
}

.brand-name {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.sidebar-menu {
  width: 100%;
  border: 0;
}

.sidebar-menu :deep(.el-menu-item),
.sidebar-menu :deep(.el-sub-menu__title) {
  height: 42px;
  margin-bottom: 4px;
  line-height: 42px;
}

.sidebar-menu :deep(.el-menu-item > .el-icon),
.sidebar-menu :deep(.el-sub-menu__title > .el-icon:first-child) {
  margin-right: 10px;
  font-size: 18px;
}

.sidebar-menu:not(.el-menu--collapse) :deep(.el-sub-menu .el-menu) {
  margin-block: 2px 7px;
  border-left: 0;
}

.sidebar-menu:not(.el-menu--collapse) :deep(.el-sub-menu .el-menu-item) {
  min-width: 0;
  height: 37px;
  font-size: 13px;
  line-height: 37px;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: var(--el-color-primary);
  font-weight: 600;
}

.sidebar-collapsed .sidebar-brand {
  justify-content: center;
  padding: 0;
}

.sidebar-collapsed :deep(.el-menu-item .el-icon),
.sidebar-collapsed :deep(.el-sub-menu__title .el-icon:first-child) {
  margin-right: 0;
}
</style>
