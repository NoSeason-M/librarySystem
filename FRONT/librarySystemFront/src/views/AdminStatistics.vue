<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick } from 'vue'

// ===== Tree-shaken ECharts =====
import { init, use, graphic } from 'echarts/core'
import { LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
use([LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
import type { ECharts } from 'echarts/core'

import { getBorrowStats, getHotBooks, getCollectionStats, getReaderStats } from '../api/statistics'

const loading = ref(true)
const granularity = ref('month')

const borrowChartRef = ref<HTMLDivElement>()
const categoryChartRef = ref<HTMLDivElement>()
const readerChartRef = ref<HTMLDivElement>()
let borrowChart: ECharts | null = null
let categoryChart: ECharts | null = null
let readerChart: ECharts | null = null

const CATEGORY_COLORS = ['#4A90E2', '#6366F1', '#FFC107', '#10B981', '#EF4444', '#80D467', '#F0A6C8', '#94A3B8']

const borrowSummary = ref({ totalBorrow: 0, totalReturn: 0, avgDailyBorrow: 0, peakDay: '' })
const borrowChartData = ref<{ date: string; borrowCount: number; returnCount: number }[]>([])
const hotBooks = ref<any[]>([])
const collectionStats = ref({ totalBooks: 0, totalCopies: 0 })
const categoryData = ref<{ name: string; count: number; percentage: number }[]>([])
const readerStats = ref({ totalReaders: 0, activeReaders: 0, activeRate: 0 })
const readerTypeDist = ref<{ name: string; count: number; percentage: number }[]>([])

function initBorrowChart() {
  if (!borrowChartRef.value || borrowChartData.value.length === 0) return
  borrowChart = init(borrowChartRef.value)
  const dates = borrowChartData.value.map(d => d.date)
  borrowChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['借出', '归还'], bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#8A93A6' } },
    grid: { left: 44, right: 16, top: 24, bottom: 36 },
    xAxis: { type: 'category', boundaryGap: false, data: dates, axisLabel: { fontSize: 10, color: '#8A93A6' }, axisLine: { show: false }, axisTick: { show: false } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ECEEF5' } }, axisLabel: { fontSize: 10, color: '#8A93A6' } },
    series: [
      {
        name: '借出', type: 'line', smooth: true, showSymbol: false,
        data: borrowChartData.value.map(d => d.borrowCount),
        lineStyle: { width: 2.5, color: '#4A90E2' }, itemStyle: { color: '#4A90E2' },
        areaStyle: { color: new graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(74,144,226,0.28)' },
          { offset: 1, color: 'rgba(74,144,226,0.02)' },
        ]) },
      },
      {
        name: '归还', type: 'line', smooth: true, showSymbol: false,
        data: borrowChartData.value.map(d => d.returnCount),
        lineStyle: { width: 2, color: '#FFC107' }, itemStyle: { color: '#FFC107' },
      },
    ],
  })
}

function initCategoryChart() {
  if (!categoryChartRef.value || categoryData.value.length === 0) return
  categoryChart = init(categoryChartRef.value)
  categoryChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [{
      type: 'pie', radius: ['40%', '68%'], avoidLabelOverlap: true, padAngle: 2,
      itemStyle: { borderRadius: 6 }, label: { show: false }, labelLine: { show: false },
      data: categoryData.value.map((d, i) => ({ name: d.name, value: d.count, itemStyle: { color: CATEGORY_COLORS[i % CATEGORY_COLORS.length] } })),
    }],
  })
}

function initReaderChart() {
  if (!readerChartRef.value || readerTypeDist.value.length === 0) return
  readerChart = init(readerChartRef.value)
  readerChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [{
      type: 'pie', radius: ['40%', '68%'], avoidLabelOverlap: true, padAngle: 2,
      itemStyle: { borderRadius: 6 }, label: { show: false }, labelLine: { show: false },
      data: readerTypeDist.value.map((d, i) => ({ name: d.name, value: d.count, itemStyle: { color: CATEGORY_COLORS[i % CATEGORY_COLORS.length] } })),
    }],
  })
}

function initAllCharts() { nextTick(() => { initBorrowChart(); initCategoryChart(); initReaderChart() }) }

function handleResize() { borrowChart?.resize(); categoryChart?.resize(); readerChart?.resize() }

function switchGranularity(type: string) { granularity.value = type; loadData() }

async function loadData() {
  loading.value = true
  try {
    const [borrow, hot, collection, readers] = await Promise.all([
      getBorrowStats(undefined, undefined, granularity.value).catch(() => ({ chartData: [], summary: {} })),
      getHotBooks('month', 5).catch(() => []),
      getCollectionStats().catch(() => ({ totalBooks: 0, totalCopies: 0, categoryDistribution: [] })),
      getReaderStats().catch(() => ({ totalReaders: 0, activeReaders: 0, activeRate: 0, typeDistribution: [] })),
    ])
    borrowChartData.value = borrow.chartData || []
    borrowSummary.value = borrow.summary as any || { totalBorrow: 0, totalReturn: 0, avgDailyBorrow: 0, peakDay: '' }
    hotBooks.value = hot || []
    collectionStats.value = { totalBooks: collection.totalBooks || 0, totalCopies: collection.totalCopies || 0 }
    categoryData.value = collection.categoryDistribution || []
    readerStats.value = { totalReaders: readers.totalReaders || 0, activeReaders: readers.activeReaders || 0, activeRate: readers.activeRate || 0 }
    readerTypeDist.value = readers.typeDistribution || []
    nextTick(() => { borrowChart?.dispose(); categoryChart?.dispose(); readerChart?.dispose(); borrowChart = null; categoryChart = null; readerChart = null; initAllCharts() })
  } catch {} finally { loading.value = false }
}

onMounted(() => { loadData(); window.addEventListener('resize', handleResize) })
onUnmounted(() => { borrowChart?.dispose(); categoryChart?.dispose(); readerChart?.dispose(); window.removeEventListener('resize', handleResize) })
</script>

<template>
  <div class="admin-stats">

    <main class="main">
      <div v-if="loading" class="loading-msg">加载统计数据中...</div>
      <template v-if="!loading">
        <div class="row">
          <div class="card card--lg"><div class="card__header"><h2 class="card__title">📊 借阅统计</h2><div class="header__tabs"><button :class="['tab-btn', { 'tab-btn--active': granularity === 'month' }]" @click="switchGranularity('month')">按月</button><button :class="['tab-btn', { 'tab-btn--active': granularity === 'week' }]" @click="switchGranularity('week')">按周</button><button :class="['tab-btn', { 'tab-btn--active': granularity === 'day' }]" @click="switchGranularity('day')">按天</button></div></div><div class="summary-row"><div class="summary-item"><span class="summary-label">总借出</span><span class="summary-value">{{ borrowSummary.totalBorrow }}</span></div><div class="summary-item"><span class="summary-label">总归还</span><span class="summary-value">{{ borrowSummary.totalReturn }}</span></div><div class="summary-item"><span class="summary-label">日均</span><span class="summary-value">{{ borrowSummary.avgDailyBorrow }}</span></div><div class="summary-item"><span class="summary-label">峰值日</span><span class="summary-value" style="color:var(--accent,#6366F1)">{{ borrowSummary.peakDay }}</span></div></div><div ref="borrowChartRef" class="chart-borrow"></div></div>
          <div class="card card--sm"><div class="card__header"><h2 class="card__title">🔥 热门排行</h2></div><div class="hot-list"><div v-for="(book, i) in hotBooks" :key="book.id" class="hot-item"><div :class="['hot-rank', { 'hot-rank--top': i < 3 }]">{{ book.rank || (i + 1) }}</div><div class="hot-info"><span class="hot-title">{{ book.title }}</span><span class="hot-author">{{ book.author }}</span></div><span class="hot-count">{{ book.borrowCount }}</span></div><div v-if="hotBooks.length === 0" class="empty-msg">暂无数据</div></div></div>
        </div>
        <div class="row">
          <div class="card card--lg"><div class="card__header"><h2 class="card__title">📚 馆藏统计</h2></div><div class="summary-row"><div class="summary-item"><span class="summary-label">图书种类</span><span class="summary-value">{{ collectionStats.totalBooks }}</span></div><div class="summary-item"><span class="summary-label">总副本数</span><span class="summary-value">{{ collectionStats.totalCopies }}</span></div></div><div class="chart-row"><div class="donut-wrapper"><div ref="categoryChartRef" class="chart-donut"></div></div><div class="chart-legend-col"><div v-for="(d, i) in categoryData" :key="d.name" class="legend-item"><span class="legend-dot" :style="{ background: CATEGORY_COLORS[i % CATEGORY_COLORS.length] }"></span><span class="legend-label">{{ d.name }}</span><span class="legend-value">{{ d.percentage }}%</span></div></div></div></div>
          <div class="card card--sm"><div class="card__header"><h2 class="card__title">👥 读者统计</h2></div><div class="reader-metrics"><div class="reader-metric"><span class="metric-label">总注册</span><span class="metric-value">{{ readerStats.totalReaders }}</span></div><div class="reader-metric"><span class="metric-label">活跃 (30天)</span><span class="metric-value" style="color:var(--success,#34D399)">{{ readerStats.activeReaders }}</span></div><div class="reader-metric"><span class="metric-label">活跃率</span><span class="metric-value" style="color:var(--accent,#6366F1)">{{ readerStats.activeRate }}%</span></div></div><div class="chart-row chart-row--compact"><div class="donut-wrapper donut-wrapper--sm"><div ref="readerChartRef" class="chart-donut reader-chart"></div></div><div class="chart-legend-col"><div v-for="(d, i) in readerTypeDist" :key="d.name" class="legend-item"><span class="legend-dot" :style="{ background: CATEGORY_COLORS[i % CATEGORY_COLORS.length] }"></span><span class="legend-label">{{ d.name }}</span><span class="legend-value">{{ d.percentage }}%</span></div></div></div></div>
        </div>
      </template>
    </main>
  </div>
</template>

<style scoped>
.admin-stats { display: flex; min-height: 100vh; flex: 1; width: 100%; background: var(--bg-page, #F3F5FA); }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }
.header__title { font-family: var(--font-sans, Inter); font-size: 24px; font-weight: 700; color: var(--text-primary, #1A1F36); margin: 0; }
.header__tabs { display: flex; gap: 4px; background: var(--bg-primary, #FFF); border-radius: 10px; border: 1px solid var(--border, #E0E4EE); padding: 3px; }
.tab-btn { padding: 6px 16px; border-radius: var(--button-radius,999px); border: none; background: transparent; font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 500; color: var(--text-secondary, #5A6478); cursor: pointer; transition: all 0.15s; }
.tab-btn--active { background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); }
.loading-msg { padding: 40px; text-align: center; color: var(--text-muted, #8A93A6); font-size: 14px; }
.empty-msg { padding: 20px; text-align: center; color: var(--text-muted, #8A93A6); font-size: 12px; }
.row { display: flex; gap: 20px; }
.card { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius, 16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; padding: 20px; display: flex; flex-direction: column; gap: 16px; }
.card--lg { flex: 1; }
.card--sm { width: 340px; flex-shrink: 0; }
.card__header { display: flex; justify-content: space-between; align-items: center; }
.card__title { font-family: var(--font-sans, Inter); font-size: 16px; font-weight: 600; color: var(--text-primary, #1A1F36); margin: 0; }
.summary-row { display: flex; gap: 12px; }
.summary-item { flex: 1; padding: 12px; background: var(--bg-secondary, #F3F5FA); border-radius: 10px; display: flex; flex-direction: column; align-items: center; gap: 4px; }
.summary-label { font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted, #8A93A6); }
.summary-value { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 22px; font-weight: 700; color: var(--text-primary, #1A1F36); }
.chart-borrow { width: 100%; height: 260px; }
.chart-row { display: flex; align-items: center; gap: 20px; justify-content: center; }
.chart-row--compact { gap: 12px; }
.donut-wrapper { display: flex; align-items: center; justify-content: center; width: 220px; height: 220px; }
.donut-wrapper--sm { width: 180px; height: 180px; }
.chart-donut { width: 100%; height: 100%; }
.chart-legend-col { display: flex; flex-direction: column; gap: 8px; flex: 1; max-width: 200px; }
.legend-item { display: flex; align-items: center; gap: 8px; }
.legend-dot { width: 10px; height: 10px; border-radius: 999px; flex-shrink: 0; }
.legend-label { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-secondary, #5A6478); flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.legend-value { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 12px; font-weight: 600; color: var(--text-primary, #1A1F36); }
.hot-list { display: flex; flex-direction: column; gap: 8px; }
.hot-item { display: flex; align-items: center; gap: 10px; }
.hot-rank { width: 24px; height: 24px; border-radius: 999px; display: flex; align-items: center; justify-content: center; font-family: var(--font-sans, Inter); font-size: 11px; font-weight: 500; color: var(--text-secondary, #5A6478); background: var(--bg-secondary, #F3F5FA); flex-shrink: 0; }
.hot-rank--top { background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); font-weight: 600; }
.hot-info { flex: 1; display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.hot-title { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--text-primary, #1A1F36); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hot-author { font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted, #8A93A6); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hot-count { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 13px; font-weight: 600; color: var(--accent, #6366F1); white-space: nowrap; }
.reader-metrics { display: flex; flex-direction: column; gap: 8px; }
.reader-metric { padding: 14px; background: var(--bg-secondary, #F3F5FA); border-radius: 10px; display: flex; flex-direction: column; align-items: center; gap: 4px; }
.metric-label { font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted, #8A93A6); }
.metric-value { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 24px; font-weight: 700; color: var(--text-primary, #1A1F36); }</style>
