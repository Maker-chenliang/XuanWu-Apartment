<template>
  <nav class="sidebar" :class="{ 'sidebar-collapsed': isCollapse }" aria-label="管理导航">
    <el-menu
      ref="menu"
      router
      class="sidebar-menu"
      popper-class="admin-menu-popup"
      :collapse="isCollapse"
      :collapse-transition="false"
      :default-active="activeIndex"
      :default-openeds="activeGroup ? [activeGroup] : []"
      @select="emit('navigate', $event)"
    >
      <el-menu-item :index="HOME_URL">
        <el-icon><GridIcon /></el-icon>
        <template #title>首页</template>
      </el-menu-item>

      <el-sub-menu v-for="group in businessGroups" :key="group.id" :index="group.id">
        <template #title>
          <el-icon><component :is="group.icon" /></el-icon>
          <span>{{ group.title }}</span>
        </template>
        <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
          <el-icon><component :is="menuIcons[item.path]" /></el-icon>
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
        <el-menu-item v-if="canAccessPost" index="/system/postManagement">
          <el-icon><Postcard /></el-icon>
          岗位管理
        </el-menu-item>
        <el-menu-item index="/system/staffsManagement">
          <el-icon><UserFilled /></el-icon>
          员工管理
        </el-menu-item>
      </el-sub-menu>
    </el-menu>
    <div class="sidebar-footer">
      <button
        type="button"
        class="sidebar-toggle"
        aria-controls="admin-sidebar"
        :aria-expanded="!isCollapse"
        :aria-label="isCollapse ? '展开导航' : '收起导航'"
        :title="isCollapse ? '展开导航' : '收起导航'"
        @click="emit('toggle')"
      >
        <el-icon><Expand v-if="isCollapse" /><Fold v-else /></el-icon>
      </button>
    </div>
  </nav>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Expand, Fold, Notebook, OfficeBuilding, Postcard, Setting, User, UserFilled } from '@element-plus/icons-vue'
import { useRoute } from 'vue-router'
import { menuIcons } from './menuIcons'
import GridIcon from '@/components/GridIcon.vue'
import { HOME_URL, ROLE } from '@/config/config'
import { useUserStore } from '@/stores/user'

defineOptions({ name: 'AdminSidebar' })

const props = defineProps({ isCollapse: Boolean })
const emit = defineEmits(['navigate', 'toggle'])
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
</script>

<style scoped>
.sidebar {
  display: flex;
  flex-direction: column;
  height: 100%;
  font: 400 14px var(--nav-font);
  color: #191919;
}

.sidebar-menu {
  --el-menu-base-level-padding: 16px;
  --el-menu-level-padding: 28px;
  --el-menu-icon-width: 20px;
  --el-menu-item-height: 36px;
  --el-menu-sub-item-height: 36px;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #666;
  --el-menu-hover-bg-color: #f3f3f3;
  --el-menu-active-color: var(--nav-active);
  flex: 1;
  min-height: 0;
  width: 100%;
  padding: 12px 0;
  overflow: hidden auto;
  border: 0;
  scrollbar-width: thin;
}

.sidebar-menu :deep(.el-menu-item),
.sidebar-menu :deep(.el-sub-menu__title),
:global(.admin-menu-popup .el-menu-item) {
  height: 36px;
  margin: 0 6px 4px;
  border-radius: 3px;
  font-size: 14px;
  font-weight: 400;
  line-height: 36px;
}

.sidebar-menu :deep(.el-sub-menu__title:hover),
.sidebar-menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title),
.sidebar-menu :deep(.el-menu-item:hover) {
  color: #191919;
}

.sidebar-menu :deep(.el-menu-item .el-icon),
.sidebar-menu :deep(.el-sub-menu__title > .el-icon:first-child),
:global(.admin-menu-popup .el-menu-item .el-icon) {
  width: 20px;
  margin-right: 8px;
  font-size: 20px;
}

.sidebar-menu :deep(.el-sub-menu .el-menu-item) {
  min-width: 0;
}

.sidebar-menu :deep(.el-menu-item.is-active),
.sidebar-collapsed :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
  background: var(--nav-selected);
  color: var(--nav-active);
}

:global(.admin-menu-popup .el-menu-item) {
  font-family: 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
}

:global(.admin-menu-popup .el-menu-item.is-active) {
  color: #409eff;
  background: #ecf5ff;
}

.sidebar-collapsed :deep(.el-menu-tooltip__trigger),
.sidebar-collapsed :deep(.el-sub-menu__title) {
  justify-content: center;
  padding: 0;
}

.sidebar-collapsed :deep(.el-menu-item .el-icon),
.sidebar-collapsed :deep(.el-sub-menu__title > .el-icon:first-child) {
  margin-right: 0;
}

.sidebar-footer {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: flex-end;
  height: 48px;
  padding: 0 12px;
  border-top: 1px solid var(--nav-divider);
}

.sidebar-collapsed .sidebar-footer {
  justify-content: center;
}

.sidebar-toggle {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 3px;
  font-size: 18px;
  color: inherit;
  background: transparent;
  cursor: pointer;
}

.sidebar-toggle:hover {
  background: #f3f3f3;
}
</style>
