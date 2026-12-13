<template>
  <component :is="to ? RouterLink : 'div'" :to="to" class="stat-card"
    :class="{ 'stat-card--link': to }" :style="typeStyle">
    <div class="stat-card__head">
      <span class="stat-card__label">{{ title }}</span>
      <span class="stat-card__icon" aria-hidden="true">
        <el-icon :size="20">
          <component :is="icon" />
        </el-icon>
      </span>
    </div>

    <!-- 加载期间用骨架占位，高度和真实内容一致，数字出来时卡片不会跳动 -->
    <el-skeleton v-if="loading" animated>
      <template #template>
        <el-skeleton-item variant="h1" style="width: 45%; height: 32px" />
        <el-skeleton-item variant="text" style="width: 40%; height: 16px; margin-top: 14px" />
      </template>
    </el-skeleton>

    <template v-else>
      <div class="stat-card__value">
        {{ value }}<span v-if="unit" class="stat-card__unit">{{ unit }}</span>
      </div>

      <span v-if="caption" class="stat-card__caption">{{ caption }}</span>
    </template>
  </component>
</template>

<script setup>
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

const props = defineProps({
  title: {
    type: String,
    required: true
  },
  // 卡片展示的数字
  value: {
    type: [String, Number],
    default: 0
  },
  // 数字后面的单位，如「间」「份」
  unit: {
    type: String,
    default: ''
  },
  // 标题右侧的图标，传 @element-plus/icons-vue 里的图标组件
  icon: {
    type: [Object, Function],
    default: null
  },
  // 决定图标底色和悬停边框的颜色
  type: {
    type: String,
    default: 'primary',
    validator: (val) => ['primary', 'success', 'warning', 'danger', 'info'].includes(val)
  },
  // 统计数字下方的说明文字
  caption: {
    type: String,
    default: ''
  },
  // 为 true 时显示骨架屏
  loading: {
    type: Boolean,
    default: false
  },
  // 传了路径后整张卡片可以点击，跳到对应页面
  to: {
    type: [String, Object],
    default: ''
  },
})

// 每种 type 对应的 Element Plus 主题色变量
const TYPE_VAR = {
  primary: '--el-color-primary',
  success: '--el-color-success',
  warning: '--el-color-warning',
  danger: '--el-color-danger',
  info: '--el-color-info',
}

const typeStyle = computed(() => {
  const base = TYPE_VAR[props.type]
  return {
    '--stat-card-color': `var(${base})`,
    '--stat-card-color-light': `var(${base}-light-9)`,
  }
})
</script>

<style scoped>
.stat-card {
  --stat-card-color: var(--el-color-primary);
  --stat-card-color-light: var(--el-color-primary-light-9);

  display: flex;
  flex: 1 1 220px;
  flex-direction: column;
  max-width: 360px;
  min-width: 0;
  padding: 20px;
  font-size: 14px;
  color: var(--el-text-color-primary);
  text-decoration: none;
  background-color: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  box-sizing: border-box;
  transition: transform 0.2s ease-out, box-shadow 0.2s ease-out, border-color 0.2s ease-out;
}

/* 可点击的卡片：悬停时轻微上浮，键盘聚焦时有明显外框 */
.stat-card--link:hover {
  border-color: var(--stat-card-color);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.stat-card--link:focus-visible {
  outline: 2px solid var(--stat-card-color);
  outline-offset: 2px;
}

/* 系统设置了减少动效时，去掉上浮动画 */
@media (prefers-reduced-motion: reduce) {
  .stat-card {
    transition: none;
  }

  .stat-card--link:hover {
    transform: none;
  }
}

.stat-card__head {
  display: flex;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
}

.stat-card__label {
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.stat-card__icon {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  color: var(--stat-card-color);
  background-color: var(--stat-card-color-light);
  border-radius: 10px;
}

/* 数字用等宽数字，每秒变化或翻页时宽度不会抖动 */
.stat-card__value {
  margin-top: 16px;
  font-size: 32px;
  font-weight: 700;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
  color: var(--el-text-color-primary);
}

.stat-card__unit {
  margin-left: 4px;
  font-size: 14px;
  font-weight: 400;
  color: var(--el-text-color-secondary);
}

.stat-card__caption {
  margin-top: 12px;
  font-size: 14px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}

/* 骨架屏自带 16px 下边距，去掉后占位高度才和真实内容一致 */
.stat-card :deep(.el-skeleton) {
  margin-top: 16px;
  margin-bottom: 12px;
}
</style>
