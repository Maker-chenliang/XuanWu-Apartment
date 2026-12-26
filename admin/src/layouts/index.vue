<template>
  <div class="common-layout" :class="{ 'nav-expanded': !isCollapse }" @keydown.esc="closeMobileNav">
    <el-header class="layout-header" height="56px">
      <Header @navigate="handleSelect" />
    </el-header>
    <el-container class="layout-shell">
      <el-aside id="admin-sidebar" class="layout-aside" :width="isCollapse ? '64px' : '232px'">
        <Aside :is-collapse="isCollapse" @navigate="handleSelect" @toggle="isCollapse = !isCollapse" />
      </el-aside>
      <button v-if="!isCollapse" class="nav-backdrop" type="button" aria-label="收起导航" @click="closeMobileNav"></button>

      <el-container class="layout-body" direction="vertical">
        <HeaderTabs />
        <el-main class="layout-main">
          <div class="layout-content">
            <RouterView />
          </div>
          <el-footer class="layout-footer">
            <a class="footer-github" href="https://github.com/Maker-chenliang/XuanWu-Apartment" target="_blank" rel="noopener noreferrer"
              title="GitHub">
              <span>Copyright©2026Maker-chenliang</span>
              <el-image :src="github" alt="" style="width: 18px; height: 18px;">
                <template #error>
                  <el-icon>
                    <Picture />
                  </el-icon>
                </template>
              </el-image>
            </a>
          </el-footer>
        </el-main>
      </el-container>

      <el-backtop target=".layout-main" :right="32" :bottom="28" :visibility-height="170" />
    </el-container>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Picture } from '@element-plus/icons-vue'
import Aside from './aside.vue'
import Header from './header.vue'
import HeaderTabs from './HeaderTabs.vue'
import github from '@/assets/fronts/github.png'
import { resetScrollPosition } from '@/router'
import { resetListState } from '@/stores/listState'
import { addHeaderTabs } from '@/stores/state'

defineOptions({ name: 'AdminLayout' })

const route = useRoute()
const router = useRouter()
const compactViewport = window.matchMedia('(max-width: 1050px)')
const mobileViewport = window.matchMedia('(max-width: 720px)')
const isCollapse = ref(compactViewport.matches)

function syncViewport(event) {
  isCollapse.value = event.matches
}

function closeMobileNav() {
  if (mobileViewport.matches) isCollapse.value = true
}

function handleSelect(path) {
  resetScrollPosition(path)
  resetListState(path)
  if (path === route.fullPath) {
    document.querySelector('.layout-main')?.scrollTo({ top: 0, behavior: 'smooth' })
  }
  closeMobileNav()
}

onMounted(() => compactViewport.addEventListener('change', syncViewport))
onUnmounted(() => compactViewport.removeEventListener('change', syncViewport))

watch(() => route.meta.activeMenu ?? route.path, (path) => {
  const title = router.resolve(path).meta.title
  if (title) addHeaderTabs({ topic: title, path })
}, { immediate: true })
</script>

<style scoped>
.common-layout {
  --admin-canvas: #f5f7fb;
  --admin-surface: #fff;
  --admin-border: #e1e7f0;
  --admin-ink: #18263c;
  --admin-muted: #5d6c82;
  --admin-accent: #315fba;
  --admin-accent-soft: #ebf2ff;
  --nav-font: 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif;
  --nav-active: #409eff;
  --nav-selected: #ecf5ff;
  --nav-divider: #e7e7e7;
  display: flex;
  flex-direction: column;
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
  color: var(--admin-ink);
}

.layout-shell {
  position: relative;
  min-height: 0;
}

.layout-aside {
  height: 100%;
  overflow: hidden;
  background: var(--admin-surface);
  border-right: 1px solid var(--nav-divider);
  transition: width 0.2s ease;
}

.layout-body {
  min-width: 0;
}

.layout-header {
  padding: 0 24px;
  background: var(--admin-surface);
  border-bottom: 1px solid var(--nav-divider);
}

.layout-main {
  display: flex;
  min-width: 0;
  flex-direction: column;
  padding: clamp(16px, 2.5vw, 32px);
  scrollbar-gutter: stable;
  background: var(--admin-canvas);
}

.layout-content {
  flex: 1;
}

.layout-footer {
  display: flex;
  height: auto;
  flex: none;
  align-items: center;
  justify-content: center;
  padding: 18px 0 0;
  color: var(--admin-muted);
  font-size: 12px;
}

.footer-github {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: inherit;
  text-decoration: none;
}

.nav-backdrop {
  display: none;
}

@media (max-width: 720px) {
  .layout-shell {
    padding-left: 64px;
  }

  .layout-aside {
    position: absolute;
    z-index: 30;
    top: 0;
    left: 0;
    max-width: calc(100% - 36px);
  }

  .nav-expanded .nav-backdrop {
    position: absolute;
    z-index: 29;
    inset: 0 0 0 64px;
    display: block;
    border: 0;
    background: rgb(20 32 53 / 32%);
  }

  .layout-main,
  .layout-header {
    padding-inline: 12px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .layout-aside {
    transition: none;
  }
}
</style>
