<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { getCirculationStats, getCollectionStats, getReaderStats, getRecentActivity } from '../api/statistics'

const router = useRouter()

const stats = reactive({
  totalBooks: { value: '—', change: '' },
  activeReaders: { value: '—', change: '' },
  borrowedToday: { value: '—', change: '' },
  overdue: { value: '—', change: '' },
})

const categoryData = ref<{ name: string; count: number; percentage: number }[]>([])
const activities = ref<{ user: string; action: string; time: string; color: string }[]>([])
const loading = ref(true)
const error = ref('')

const categoryNames = computed(() => [...categoryData.value].sort((a, b) => b.count - a.count))
const maxCategoryCount = computed(() => Math.max(...categoryNames.value.map(c => c.count), 1))

onMounted(async () => {
  try {
    const [circulation, collection, readerStat, activity] = await Promise.all([
      getCirculationStats().catch(() => null),
      getCollectionStats().catch(() => null),
      getReaderStats().catch(() => null),
      getRecentActivity().catch(() => []),
    ])
    if (circulation) {
      stats.borrowedToday.value = String(circulation.today?.borrowCount ?? '0')
      stats.borrowedToday.change = '今日新增'
      stats.overdue.value = String(circulation.overall?.overdueRate ?? '0') + '%'
      stats.overdue.change = '逾期率'
    }
    if (collection) {
      stats.totalBooks.value = String(collection.totalBooks ?? '0')
      stats.totalBooks.change = `${collection.totalCopies ?? 0} 本总副本`
      categoryData.value = collection.categoryDistribution ?? []
    }
    if (readerStat) {
      stats.activeReaders.value = String(readerStat.totalReaders ?? '0')
      stats.activeReaders.change = `${readerStat.activeReaders ?? 0} 活跃`
    }
    activities.value = activity
  } catch {
    error.value = '加载数据失败'
  } finally {
    loading.value = false
  }
})

function quickAction(label: string) {
  const routes: Record<string, string> = {
    '借书': '/admin/borrow-return?mode=borrow',
    '还书': '/admin/borrow-return?mode=return',
    '新增图书': '/admin/books',
    '注册读者': '/admin/readers',
  }
  const path = routes[label]
  if (path) router.push(path)
}
</script>

<template>
  <div class="admin-layout">

    <main class="main">
      <div v-if="error" class="error-msg">{{ error }}</div>
      <div v-if="loading" class="loading-msg">加载中...</div>

      <div v-if="!loading" class="quick-actions">
        <div v-for="btn in [
          { i:'📕', l:'借书' }, { i:'📗', l:'还书' },
          { i:'➕', l:'新增图书' }, { i:'👤', l:'注册读者' }
        ]" :key="btn.l" class="action-btn" @click="quickAction(btn.l)">
          <span class="action-btn__icon">{{ btn.i }}</span>
          <span class="action-btn__label">{{ btn.l }}</span>
        </div>
      </div>

      <div v-if="!loading" class="stats-row">
        <div class="stat-card">
          <div class="stat-card__top">
            <span class="stat-label">总藏书量</span>
            <span class="stat-tag">TODAY</span>
          </div>
          <span class="stat-value">{{ stats.totalBooks.value }}</span>
          <span class="stat-trend stat-trend--muted">{{ stats.totalBooks.change }}</span>
        </div>
        <div class="stat-card">
          <div class="stat-card__top">
            <span class="stat-label">活跃读者</span>
            <span class="stat-tag">TODAY</span>
          </div>
          <span class="stat-value">{{ stats.activeReaders.value }}</span>
          <span class="stat-trend stat-trend--accent">{{ stats.activeReaders.change }}</span>
        </div>
        <div class="stat-card">
          <div class="stat-card__top">
            <span class="stat-label">今日借出</span>
            <span class="stat-tag">TODAY</span>
          </div>
          <span class="stat-value">{{ stats.borrowedToday.value }}</span>
          <span class="stat-trend stat-trend--accent">{{ stats.borrowedToday.change }}</span>
        </div>
        <div class="stat-card">
          <div class="stat-card__top">
            <span class="stat-label">逾期率</span>
            <span class="stat-tag">TODAY</span>
          </div>
          <span class="stat-value">{{ stats.overdue.value }}</span>
          <span class="stat-trend stat-trend--danger">{{ stats.overdue.change }}</span>
        </div>
      </div>

      <div v-if="!loading" class="two-col">
        <div class="col-left">
          <div class="activity-list">
            <h2 class="section-title">📋 最近活动</h2>
            <div v-if="activities.length === 0" class="empty-state">暂无最近活动</div>
            <div v-for="(act, i) in activities" :key="i" class="activity-item">
              <span class="activity-dot" :style="{ background: act.color }"></span>
              <div class="activity-info">
                <p class="activity-desc">{{ act.user }} {{ act.action }}</p>
                <p class="activity-time">{{ act.time }}</p>
              </div>
            </div>
          </div>
        </div>
        <div class="col-right">
          <div class="category-chart">
            <h2 class="section-title">📊 馆藏分类</h2>
            <div v-if="categoryData.length === 0" class="empty-state">暂无分类数据</div>
            <div v-for="cat in categoryNames" :key="cat.name" class="cat-row">
              <span class="cat-name" :title="cat.name">{{ cat.name }}</span>
              <div class="cat-bar-bg">
                <div class="cat-bar-fill" :style="{ width: Math.max(cat.count / maxCategoryCount * 100, 4) + '%' }"></div>
              </div>
              <span class="cat-pct">{{ cat.count }} 册 · {{ cat.percentage }}%</span>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.admin-layout { display: flex; min-height: 100vh; flex: 1; width: 100%; background: var(--bg-page, #F3F5FA); }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header__title { font-family: var(--font-sans,Inter); font-size: 24px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; }
.header__date { padding: 8px 14px; border-radius: 999px; background: var(--bg-primary,#FFF); border: 1px solid var(--border,#E0E4EE); font-size: 12px; color: var(--text-secondary,#5A6478); }
.error-msg { padding: 12px; border-radius: 10px; background: rgba(248,113,113,0.1); color: var(--danger,#F87171); font-size: 13px; }
.loading-msg { padding: 20px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 14px; }
.stats-row { display: flex; gap: 16px; }
.stat-card { flex: 1; padding: 20px; background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 8px; }
.stat-card__top { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.stat-label { font-size: 12px; color: var(--text-muted,#8A93A6); }
.stat-tag { font-family: var(--font-sans,Inter); font-size: 10px; font-weight: 600; letter-spacing: 0.06em; color: var(--accent,#6366F1); background: var(--accent-light,#E0E7FF); padding: 3px 10px; border-radius: 999px; white-space: nowrap; }
.stat-value { font-family: var(--font-mono,'Geist Mono',monospace); font-size: 28px; font-weight: 700; color: var(--text-primary,#1A1F36); line-height: 1.2; }
.stat-trend { font-size: 12px; }
.stat-trend--muted { color: var(--text-muted,#8A93A6); }
.stat-trend--accent { color: var(--accent,#6366F1); }
.stat-trend--danger { color: var(--danger,#F87171); }
.two-col { display: flex; gap: 20px; flex: 1; }
.col-left { flex: 1; display: flex; flex-direction: column; gap: 16px; }
.col-right { width: 360px; display: flex; flex-direction: column; gap: 16px; flex-shrink: 0; }
.section-title { font-family: var(--font-sans,Inter); font-size: 16px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.activity-list { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; padding: 8px; display: flex; flex-direction: column; gap: 2px; }
.activity-list .section-title { margin: 4px 4px 8px; padding: 0 12px; font-size: 15px; }
.category-chart .section-title { margin: 0 0 8px 0; font-size: 15px; }
.activity-item { display: flex; gap: 12px; align-items: center; padding: 10px 12px; }
.activity-dot { width: 8px; height: 8px; border-radius: 999px; flex-shrink: 0; }
.activity-info { flex: 1; }
.activity-desc { font-size: 13px; color: var(--text-primary,#1A1F36); margin: 0; }
.activity-time { font-size: 11px; color: var(--text-muted,#8A93A6); margin: 0; margin-top: 2px; }
.quick-actions { display: flex; gap: 16px; }
.action-btn { flex: 1; display: flex; align-items: center; justify-content: center; gap: 12px; padding: 18px 16px; border-radius: var(--card-radius,16px); background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; cursor: pointer; transition: box-shadow 0.15s, transform 0.15s; }
.action-btn:hover { box-shadow: 0 4px 12px rgba(0,0,0,0.06); transform: translateY(-1px); }
.action-btn__icon { font-size: 20px; }
.action-btn__label { font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.category-chart { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; padding: 16px; display: flex; flex-direction: column; gap: 12px; }
.cat-row { display: flex; gap: 8px; align-items: center; }
.cat-name { font-size: 12px; color: var(--text-secondary,#5A6478); width: 100px; flex-shrink: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.cat-bar-bg { width: 120px; height: 8px; border-radius: 999px; background: var(--bg-secondary,#F3F5FA); flex-shrink: 0; }
.cat-bar-fill { height: 8px; border-radius: 999px; background: var(--accent,#6366F1); transition: width 0.5s ease; }
.cat-pct { font-family: var(--font-mono,'Geist Mono',monospace); font-size: 11px; color: var(--text-muted,#8A93A6); white-space: nowrap; }
.empty-state { font-size: 13px; color: var(--text-muted,#8A93A6); padding: 20px; text-align: center; }</style>
