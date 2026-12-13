<template>
  <div class="dashboard">
    <DashboardGreeting />

    <div v-if="loadFailed" class="dashboard-notice" role="alert">
      <span>工作台数据加载失败</span>
      <el-button size="small" @click="loadOverview">重试</el-button>
    </div>

    <section class="dashboard-metrics" aria-label="运营概览">
      <StatCard
        v-for="metric in metrics"
        :key="metric.title"
        :title="metric.title"
        :value="formatCount(metric.count)"
        :unit="metric.unit"
        :caption="metric.caption"
        :icon="metric.icon"
        :type="metric.type"
        :to="metric.to"
        :loading="loading"
      />
    </section>

    <div class="dashboard-grid dashboard-grid-wide">
      <section class="dashboard-panel">
        <AppointmentTrend :points="overview?.appointmentTrend ?? []" :loading="loading" />
      </section>

      <section class="dashboard-panel">
        <header class="panel-heading">
          <h2>租约待办</h2>
          <RouterLink :to="agreementPath" class="panel-link">全部租约</RouterLink>
        </header>
        <el-skeleton v-if="loading" :rows="3" animated />
        <ul v-else-if="overview" class="lease-tasks">
          <li v-for="task in leaseTasks" :key="task.title">
            <RouterLink :to="task.to" class="lease-task">
              <span class="task-icon">
                <img :src="task.icon" width="20" height="20" alt="" />
              </span>
              <span>{{ task.title }}</span>
              <strong>{{ formatCount(task.count) }}</strong>
              <el-icon class="task-arrow"><ArrowRight /></el-icon>
            </RouterLink>
          </li>
        </ul>
        <p v-else class="panel-empty">暂无可显示的数据</p>
      </section>
    </div>

    <div class="dashboard-grid">
      <section class="dashboard-panel">
        <header class="panel-heading">
          <h2>房源状态</h2>
          <RouterLink :to="roomPath" class="panel-link">房间管理</RouterLink>
        </header>
        <el-skeleton v-if="loading" :rows="3" animated />
        <div v-else-if="overview" class="room-breakdown">
          <div class="room-ring" :style="roomRingStyle">
            <div class="room-ring-center">
              <strong>{{ formatCount(overview.rooms.total) }}</strong>
              <span>房间总数</span>
            </div>
          </div>
          <ul class="room-legend">
            <li v-for="category in roomCategories" :key="category.label">
              <span class="legend-dot" :class="category.className" aria-hidden="true"></span>
              <span>{{ category.label }}</span>
              <strong>{{ formatCount(category.count) }}</strong>
            </li>
          </ul>
        </div>
        <p v-else class="panel-empty">暂无可显示的数据</p>
      </section>

      <section class="dashboard-panel">
        <header class="panel-heading">
          <h2>快捷操作</h2>
        </header>
        <ul class="quick-actions">
          <li v-for="action in quickActions" :key="action.title">
            <RouterLink :to="action.to" class="quick-action">
              <span class="task-icon"><el-icon><component :is="action.icon" /></el-icon></span>
              <span>{{ action.title }}</span>
              <el-icon class="task-arrow"><ArrowRight /></el-icon>
            </RouterLink>
          </li>
        </ul>
      </section>
    </div>

    <section class="dashboard-panel appointments-panel">
      <header class="panel-heading">
        <h2>待看房安排</h2>
        <RouterLink :to="appointmentPath" class="panel-link">全部预约</RouterLink>
      </header>
      <el-table
        v-loading="loading"
        :data="overview?.upcomingAppointments ?? []"
        :empty-text="loadFailed ? '预约数据加载失败' : '暂无待看房预约'"
        row-key="id"
        class="appointments-table"
      >
        <el-table-column label="预约时间" min-width="150">
          <template #default="{ row }">
            <time :datetime="row.appointmentTime">{{ formatAppointmentTime(row.appointmentTime) }}</time>
          </template>
        </el-table-column>
        <el-table-column label="公寓 / 房间" min-width="152" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.apartmentName || '—' }}</span>
            <span v-if="row.roomNumber" class="appointment-room"> {{ row.roomNumber }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="预约人" min-width="92" show-overflow-tooltip />
        <el-table-column label="状态" width="96">
          <template #default>
            <el-tag type="warning" effect="light" round>待看房</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <RouterLink
              class="panel-link"
              :to="{ path: appointmentPath, query: { appointmentId: row.id } }"
            >查看</RouterLink>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, shallowRef } from 'vue'
import {
  ArrowRight, Calendar, Clock, Document, House, Key, OfficeBuilding,
} from '@element-plus/icons-vue'
import renewalIcon from '@/assets/icons/lease-renewal-pending.png'
import withdrawalIcon from '@/assets/icons/lease-withdrawal-pending.png'
import expiringIcon from '@/assets/icons/lease-expiring.png'
import AppointmentTrend from '@/components/appointmentTrend.vue'
import DashboardGreeting from '@/components/dashboardGreeting.vue'
import StatCard from '@/components/statCard.vue'
import { getDashboardOverview } from '@/api/dashboard'

defineOptions({ name: 'AdminDashboard' })

const roomPath = '/apartmentManagement/roomManagement'
const agreementPath = '/leaseManagement/agreementManagement'
const appointmentPath = '/leaseManagement/appointManagement'
const overview = shallowRef(null)
const loading = ref(false)
const loadFailed = ref(false)

const quickActions = [
  { title: '新增公寓', icon: OfficeBuilding, to: { name: 'addOrEditApartment' } },
  { title: '新增房间', icon: Key, to: { name: 'addOrEditRoom' } },
  { title: '新增租约', icon: Document, to: { name: 'addOrEditAgreement' } },
]

const expiringLink = computed(() => {
  const data = overview.value
  return data ? {
    path: agreementPath,
    query: { status: '2', expiringFrom: data.today, expiringThrough: data.dueThrough },
  } : undefined
})

const metrics = computed(() => {
  const data = overview.value
  return [
    {
      title: '今日待看房',
      count: data?.todayWaitingCount,
      unit: '单',
      caption: '今日预约且仍待看房',
      icon: Calendar,
      type: 'primary',
      to: data ? { path: appointmentPath, query: { appointmentDate: data.today } } : undefined,
    },
    {
      title: '可出租房间',
      count: data?.rooms.rentable,
      unit: '间',
      caption: '已发布且无占用租约',
      icon: House,
      type: 'success',
      to: data ? { path: roomPath, query: { rentable: 'true' } } : undefined,
    },
    {
      title: '30 天内到期',
      count: data?.agreements.expiring,
      unit: '份',
      caption: '已生效且即将到期的租约',
      icon: Clock,
      type: 'warning',
      to: expiringLink.value,
    },
  ]
})

const leaseTasks = computed(() => {
  const agreements = overview.value?.agreements
  if (!agreements) return []
  return [
    {
      title: '待确认续约',
      count: agreements.renewing,
      icon: renewalIcon,
      to: { path: agreementPath, query: { status: '7' } },
    },
    {
      title: '待确认退租',
      count: agreements.withdrawing,
      icon: withdrawalIcon,
      to: { path: agreementPath, query: { status: '5' } },
    },
    {
      title: '即将到期',
      count: agreements.expiring,
      icon: expiringIcon,
      to: expiringLink.value,
    },
  ]
})

const roomCategories = computed(() => {
  const { total, published, rentable } = overview.value.rooms
  return [
    { label: '可出租', count: rentable, className: 'legend-rentable' },
    { label: '已发布 · 有租约', count: published - rentable, className: 'legend-occupied' },
    { label: '未发布', count: total - published, className: 'legend-unlisted' },
  ]
})

const roomRingStyle = computed(() => {
  const { total, published, rentable } = overview.value.rooms
  return {
    '--rentable-end': `${total ? (rentable / total) * 100 : 0}%`,
    '--published-end': `${total ? (published / total) * 100 : 0}%`,
  }
})

const countFormat = new Intl.NumberFormat('zh-CN')
function formatCount(value) {
  return value == null ? '—' : countFormat.format(value)
}

function formatAppointmentTime(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

async function loadOverview() {
  if (loading.value) return
  loading.value = true
  loadFailed.value = false
  try {
    const response = await getDashboardOverview()
    if (!response.data?.rooms || !response.data?.agreements) {
      throw new Error('Invalid dashboard overview')
    }
    overview.value = response.data
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)
</script>

<style scoped>
.dashboard {
  --dashboard-gap: 18px;
  --dashboard-radius: 15px;
  --room-rentable: #386cce;
  --room-occupied: #85a6eb;
  --room-unlisted: #e3ebf7;
  container: dashboard / inline-size;
  display: grid;
  width: 100%;
  gap: var(--dashboard-gap);
}

.panel-heading {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: space-between;
  gap: 8px 12px;
}

.dashboard-notice {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 14px;
  color: #8c401b;
  font-size: 14px;
  background: #fff5eb;
  border: 1px solid #f8dfc9;
  border-radius: 10px;
}

.dashboard-metrics,
.dashboard-grid {
  display: grid;
  gap: var(--dashboard-gap);
}

.dashboard-metrics {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.dashboard-metrics :deep(.stat-card) {
  width: 100%;
  max-width: none;
  padding: clamp(15px, 1.7vw, 21px);
  border-color: var(--admin-border);
  border-radius: var(--dashboard-radius);
  box-shadow: none;
}

.dashboard-metrics :deep(.stat-card--link:hover) {
  border-color: var(--admin-accent);
  box-shadow: 0 5px 16px rgb(31 76 153 / 8%);
}

.dashboard-metrics :deep(.stat-card__label),
.dashboard-metrics :deep(.stat-card__caption) {
  color: var(--admin-muted);
}

.dashboard-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.dashboard-grid-wide {
  grid-template-columns: minmax(0, 1.85fr) minmax(224px, 1fr);
}

.dashboard-panel {
  min-width: 0;
  padding: clamp(15px, 1.8vw, 22px);
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
  border-radius: var(--dashboard-radius);
}

.panel-heading {
  margin-bottom: 14px;
}

.panel-heading h2 {
  font-size: 16px;
  font-weight: 700;
}

.panel-link {
  flex: none;
  color: var(--admin-accent);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
}

.panel-heading .panel-link {
  color: #6b7788;
  font-weight: 500;
}

.panel-link:hover {
  text-decoration: underline;
}

.lease-tasks,
.quick-actions,
.room-legend {
  padding: 0;
  list-style: none;
}

.lease-task,
.quick-action {
  display: flex;
  min-height: 56px;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  color: var(--admin-ink);
  font-size: 14px;
  text-decoration: none;
}

.lease-task:hover,
.quick-action:hover {
  background: var(--admin-canvas);
  border-radius: 8px;
}

.lease-tasks li + li,
.quick-actions li + li {
  border-top: 1px solid var(--admin-border);
}

.task-icon {
  display: grid;
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  place-items: center;
  color: var(--admin-muted);
}

.lease-task strong,
.quick-action .task-arrow {
  margin-left: auto;
}

.task-arrow {
  flex: none;
  color: var(--admin-muted);
}

.panel-empty {
  display: grid;
  min-height: 130px;
  place-items: center;
  color: var(--admin-muted);
  font-size: 13px;
}

.room-breakdown {
  display: flex;
  min-height: 148px;
  align-items: center;
  justify-content: center;
  gap: 16px clamp(20px, 4vw, 56px);
}

.room-ring {
  display: grid;
  width: clamp(100px, 11vw, 144px);
  flex: none;
  aspect-ratio: 1;
  place-items: center;
  background: conic-gradient(
    var(--room-rentable) 0 var(--rentable-end),
    var(--room-occupied) var(--rentable-end) var(--published-end),
    var(--room-unlisted) var(--published-end) 100%
  );
  border-radius: 50%;
}

.room-ring-center {
  display: grid;
  width: 74%;
  height: 74%;
  align-content: center;
  text-align: center;
  background: var(--admin-surface);
  border-radius: 50%;
}

.room-ring-center strong {
  font-size: 22px;
  font-variant-numeric: tabular-nums;
}

.room-ring-center span {
  color: var(--admin-muted);
  font-size: 12px;
}

.room-legend {
  display: grid;
  width: min(100%, 177px);
  gap: 12px;
  color: var(--admin-muted);
  font-size: 13px;
}

.room-legend li {
  display: grid;
  grid-template-columns: 8px 1fr auto;
  align-items: center;
  gap: 8px;
}

.room-legend strong {
  color: var(--admin-ink);
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.legend-rentable { background: var(--room-rentable); }
.legend-occupied { background: var(--room-occupied); }
.legend-unlisted { background: var(--room-unlisted); }

.appointments-panel {
  padding: 0;
  overflow: hidden;
}

.appointments-panel .panel-heading {
  margin: 0;
  padding: 16px clamp(15px, 1.8vw, 22px);
}

.appointments-table {
  width: 100%;
  --el-table-border-color: var(--admin-border);
  --el-table-header-bg-color: #f7f9fc;
  --el-table-header-text-color: var(--admin-muted);
  --el-table-text-color: var(--admin-ink);
}

.appointments-table .panel-link {
  color: #000;
  font-weight: 700;
}

.appointments-table :deep(td),
.appointments-table :deep(th) {
  padding-block: 12px;
}

.appointments-table :deep(.cell) {
  padding-inline: clamp(10px, 1.7vw, 20px);
}

.appointment-room {
  margin-left: 5px;
  color: var(--admin-muted);
  font-size: 12px;
}

@container dashboard (max-width: 690px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@container dashboard (max-width: 490px) {
  .dashboard-metrics {
    grid-template-columns: minmax(0, 1fr);
    gap: 12px;
  }

  .dashboard-metrics :deep(.stat-card) {
    gap: 8px;
  }

  .dashboard-metrics :deep(.stat-card__icon) {
    width: 32px;
    height: 32px;
  }

  .dashboard-metrics :deep(.stat-card__value) {
    font-size: 28px;
  }

  .room-breakdown {
    justify-content: start;
    flex-wrap: wrap;
  }
}
</style>
