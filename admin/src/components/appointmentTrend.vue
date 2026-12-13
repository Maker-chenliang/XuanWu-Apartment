<template>
  <header class="trend-heading">
    <div>
      <h2>看房预约趋势</h2>
      <p>按预约日期统计，已取消的预约不计入</p>
    </div>
    <div class="trend-period" role="group" aria-label="预约趋势日期范围">
      <button
        v-for="days in [7, 30]"
        :key="days"
        type="button"
        :aria-pressed="period === days"
        @click="period = days"
      >近 {{ days }} 天</button>
    </div>
  </header>

  <el-skeleton v-if="loading" :rows="5" animated />
  <p v-else-if="!points.length" class="trend-empty">暂无可显示的数据</p>
  <div v-else-if="total" class="trend-chart" role="group" aria-label="每日看房预约数">
    <div class="trend-ticks" aria-hidden="true">
      <span v-for="tick in ticks" :key="tick">{{ tick }}</span>
    </div>

    <div class="trend-plot" :style="{ '--days': visiblePoints.length }">
      <div class="trend-gridlines" aria-hidden="true">
        <span v-for="tick in ticks" :key="tick"></span>
      </div>

      <div v-for="(point, index) in visiblePoints" :key="point.date" class="trend-day">
        <el-tooltip :content="`${point.date} · ${point.count} 单`" :trigger="['hover', 'focus']" placement="top">
          <span class="trend-target" role="img" tabindex="0" :aria-label="`${point.date}，${point.count} 单预约`">
            <span v-if="point.count" class="trend-bar" aria-hidden="true"
              :style="{ height: `${(point.count / ticks[0]) * 100}%` }"></span>
          </span>
        </el-tooltip>
        <span v-if="showDateLabel(index)" class="trend-label" aria-hidden="true"
          :class="{ 'trend-label-interior': period === 7 && !isEdge(index) }">{{ shortDate(point.date) }}</span>
      </div>
    </div>
  </div>
  <p v-else class="trend-empty">近 {{ period }} 天暂无看房预约</p>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  points: { type: Array, required: true },
  loading: Boolean,
})

const period = ref(7)
const visiblePoints = computed(() => props.points.slice(-period.value))
const total = computed(() => visiblePoints.value.reduce((sum, point) => sum + point.count, 0))
const ticks = computed(() => {
  const step = Math.max(1, Math.ceil(Math.max(...visiblePoints.value.map(point => point.count)) / 4))
  return [4, 3, 2, 1, 0].map(tick => tick * step)
})

function shortDate(date) {
  return date.slice(5).replace('-', '/')
}

function isEdge(index) {
  return index === 0 || index === visiblePoints.value.length - 1
}

function showDateLabel(index) {
  return period.value === 7 || isEdge(index) || (index % 7 === 0 && visiblePoints.value.length - index > 5)
}
</script>

<style scoped>
.trend-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: start;
  justify-content: space-between;
  gap: 9px 12px;
  margin-bottom: 22px;
}

.trend-heading h2 {
  font-size: 16px;
  font-weight: 700;
}

.trend-heading p {
  margin-top: 5px;
  color: var(--admin-muted);
  font-size: 12px;
}

.trend-period {
  display: inline-flex;
  flex: none;
  gap: 2px;
  padding: 2px;
  background: #eff1f4;
  border-radius: 10px;
}

.trend-period button {
  min-width: 82px;
  padding: 8px 12px;
  color: var(--admin-muted);
  font: inherit;
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
  background: transparent;
  border: 1px solid transparent;
  border-radius: 8px;
  cursor: pointer;
}

.trend-period button[aria-pressed='true'] {
  color: var(--admin-ink);
  font-weight: 600;
  background: var(--admin-surface);
  border-color: #e6eaf0;
  box-shadow: 0 1px 2px rgb(24 38 60 / 7%);
}

.trend-period button:focus-visible {
  outline: 2px solid var(--admin-accent);
  outline-offset: 1px;
}

.trend-chart {
  --plot-height: 164px;
  display: grid;
  grid-template-columns: max-content minmax(0, 1fr);
  gap: 9px;
  padding-top: 5px;
  font-variant-numeric: tabular-nums;
}

.trend-ticks,
.trend-gridlines {
  display: flex;
  height: var(--plot-height);
  flex-direction: column;
  justify-content: space-between;
}

.trend-ticks {
  color: var(--admin-muted);
  font-size: 11px;
  text-align: right;
}

.trend-ticks span {
  height: 0;
  line-height: 0;
}

.trend-plot {
  position: relative;
  display: grid;
  min-width: 0;
  grid-template-columns: repeat(var(--days), minmax(0, 1fr));
}

.trend-gridlines {
  position: absolute;
  inset: 0 0 auto;
  pointer-events: none;
}

.trend-gridlines span {
  border-bottom: 1px solid var(--admin-border);
}

.trend-day {
  position: relative;
  display: grid;
  min-width: 0;
  grid-template-rows: var(--plot-height) 18px;
  justify-items: center;
}

.trend-target {
  display: flex;
  width: 100%;
  height: 100%;
  align-items: end;
  justify-content: center;
}

.trend-target:focus-visible {
  outline: 2px solid var(--admin-accent);
  outline-offset: -2px;
  border-radius: 4px;
}

.trend-bar {
  width: min(58%, 26px);
  min-width: 2px;
  background: linear-gradient(180deg, #5b89e2, #3b6bc6);
  border-radius: 5px 5px 0 0;
}

.trend-label {
  padding-top: 6px;
  color: var(--admin-muted);
  font-size: 10px;
  white-space: nowrap;
}

.trend-empty {
  display: grid;
  min-height: 187px;
  place-items: center;
  color: var(--admin-muted);
  font-size: 13px;
}

@container dashboard (max-width: 320px) {
  .trend-label-interior {
    display: none;
  }
}
</style>
