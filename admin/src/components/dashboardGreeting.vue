<template>
  <header class="welcome-card">
    <el-avatar :size="45" :src="user.avatarUrl" class="welcome-avatar">
      <el-icon><UserFilled /></el-icon>
    </el-avatar>
    <div>
      <h1>{{ greeting }}，{{ user.name ? `${user.name}，` : '' }}今天你也要开心哦</h1>
      <time :datetime="now.toISOString()">{{ clockText }}</time>
    </div>
  </header>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const user = computed(() => userStore.userInfo ?? {})
const now = ref(new Date())
let timer

const greeting = computed(() => {
  const hour = now.value.getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const pad = (value) => String(value).padStart(2, '0')
const clockText = computed(() => {
  const time = now.value
  const date = [time.getFullYear(), pad(time.getMonth() + 1), pad(time.getDate())].join('-')
  const clock = [time.getHours(), time.getMinutes(), time.getSeconds()].map(pad).join(':')
  return `${date} ${clock}`
})

onMounted(() => {
  timer = window.setInterval(() => { now.value = new Date() }, 1000)
})

onUnmounted(() => window.clearInterval(timer))
</script>

<style scoped>
.welcome-card {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 16px;
  padding: clamp(15px, 1.7vw, 22px);
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
  border-radius: var(--dashboard-radius);
}

.welcome-avatar {
  flex: none;
}

.welcome-card h1 {
  color: var(--admin-ink);
  font-size: clamp(16px, 1.6vw, 20px);
  font-weight: 700;
  overflow-wrap: anywhere;
}

.welcome-card time {
  display: block;
  margin-top: 5px;
  color: var(--admin-muted);
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}
</style>
