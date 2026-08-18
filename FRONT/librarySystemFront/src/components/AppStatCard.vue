<script setup lang="ts">
defineOptions({ name: 'AppStatCard' })

withDefaults(defineProps<{
  label?: string
  value?: string
  trend?: string
  trendArrow?: 'up' | 'down' | 'flat'
  tag?: string
}>(), {
  label: 'Stat Label',
  value: '0',
  trend: '',
  trendArrow: 'up',
  tag: '',
})

const arrowMap: Record<string, string> = {
  up: '↑',
  down: '↓',
  flat: '→',
}

// 红涨绿跌：上升=红，下降=绿（仅数据趋势）
const colorMap: Record<string, string> = {
  up: 'danger',
  down: 'success',
  flat: 'muted',
}
</script>

<template>
  <div class="app-stat-card">
    <div class="app-stat-card__top">
      <p class="app-stat-card__label">{{ label }}</p>
      <span v-if="tag" class="app-stat-card__tag">{{ tag }}</span>
    </div>
    <p class="app-stat-card__value">{{ value }}</p>
    <div v-if="trend" :class="['app-stat-card__trend', `app-stat-card__trend--${colorMap[trendArrow]}`]">
      <span class="app-stat-card__arrow">{{ arrowMap[trendArrow] }}</span>
      <span class="app-stat-card__text">{{ trend }}</span>
    </div>
  </div>
</template>

<style scoped>
.app-stat-card {
  width: 220px;
  padding: 20px;
  background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%);
  border-radius: var(--card-radius, 16px);
  border: 1px solid var(--card-border, #F7FAFF); box-shadow: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.app-stat-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.app-stat-card__label {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 12px;
  color: var(--text-muted, #8A93A6);
  margin: 0;
}

.app-stat-card__tag {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: var(--accent, #6366F1);
  background: var(--accent-light, #E0E7FF);
  padding: 3px 10px;
  border-radius: 999px;
  white-space: nowrap;
}

.app-stat-card__value {
  font-family: var(--font-mono, 'Geist Mono', monospace);
  font-size: 30px;
  font-weight: 700;
  color: var(--text-primary, #1A1F36);
  margin: 0;
  line-height: 1.2;
}

.app-stat-card__trend {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-top: 2px;
}

.app-stat-card__arrow {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 12px;
}

.app-stat-card__text {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 12px;
}

.app-stat-card__trend--success { color: var(--success, #34D399); }
.app-stat-card__trend--danger  { color: var(--danger, #F87171); }
.app-stat-card__trend--muted   { color: var(--text-muted, #8A93A6); }
</style>
