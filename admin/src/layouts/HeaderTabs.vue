<template>
  <el-tabs
    :model-value="state.TabsActiveName"
    type="card"
    class="header-tabs"
    closable
    @tab-click="switchTab"
    @tab-remove="closeTab"
  >
    <el-tab-pane v-for="item in tabs" :key="item.path" :name="item.path">
      <template #label>
        <span class="tab-label">
          <el-icon v-if="menuIcons[item.path]">
            <component :is="menuIcons[item.path]" />
          </el-icon>
          {{ item.topic }}
        </span>
      </template>
    </el-tab-pane>
  </el-tabs>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { removeHeaderTabs, state, updateTabsActiveName } from '@/stores/state'
import { useUserStore } from '@/stores/user'
import { menuIcons } from './menuIcons'

const router = useRouter()
const userStore = useUserStore()
const tabs = computed(() => {
  const role = userStore.roleType
  return state.HeaderTabs.filter((tab) => {
    const roles = router.resolve(tab.path).meta.roles
    return !roles || roles.includes(role)
  })
})

function switchTab(tab) {
  const path = tab.props.name
  updateTabsActiveName(path)
  router.push(path)
}

function closeTab(path) {
  removeHeaderTabs(path)
  router.push(state.TabsActiveName)
}
</script>

<style scoped>
.header-tabs {
  --el-tabs-header-height: 40px;
  --el-color-primary: var(--nav-active);
  --el-border-color-light: var(--nav-divider);
  flex: none;
  min-width: 0;
  background: #f3f3f3;
  font-family: var(--nav-font);
}

.header-tabs :deep(.el-tabs__header) {
  margin: 0;
  border: 0;
}

.header-tabs :deep(.el-tabs__nav) {
  border: 0;
  border-right: 1px solid var(--nav-divider);
  border-radius: 0;
}

.header-tabs :deep(.el-tabs__item) {
  font-weight: 400;
}

.header-tabs :deep(.el-tabs__item.is-active) {
  background: var(--admin-surface);
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
</style>
