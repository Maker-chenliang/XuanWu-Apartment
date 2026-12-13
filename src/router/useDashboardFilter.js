import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

export function isDateQuery(value) {
  return typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)
}

export function useDashboardFilter(resolveFilter, currentPage, reload) {
  const route = useRoute()
  const router = useRouter()
  const path = route.path
  const dashboardFilter = computed(() => route.path === path ? resolveFilter(route.query) : null)

  if (dashboardFilter.value) currentPage.value = 1

  watch(dashboardFilter, () => {
    if (route.path !== path) return
    if (currentPage.value !== 1) currentPage.value = 1
    else reload()
  })

  function clearDashboardFilter() {
    return router.replace({ path })
  }

  return { dashboardFilter, clearDashboardFilter }
}
