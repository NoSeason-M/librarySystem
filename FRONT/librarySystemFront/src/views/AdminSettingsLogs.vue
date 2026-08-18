<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { listLogs, listUsers } from '../api/system'
import AppSearchBox from '../components/AppSearchBox.vue'

const router = useRouter()
function goBack() { router.push('/admin/settings') }

const keyword = ref('')
const userSuggestions = ref<any[]>([])
const suggestLoading = ref(false)
let searchTimer: ReturnType<typeof setTimeout> | null = null

function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  const kw = keyword.value.trim()
  if (!kw) { userSuggestions.value = []; return }
  suggestLoading.value = true
  searchTimer = setTimeout(async () => {
    try {
      const r = await listUsers(kw, 1, 8)
      userSuggestions.value = r.records || []
    } catch { userSuggestions.value = [] } finally { suggestLoading.value = false }
  }, 300)
}

function selectUserSuggestion(u: any) {
  if (searchTimer) clearTimeout(searchTimer)
  userSuggestions.value = []
  keyword.value = u.username
  onSearch()
}

watch(keyword, () => onSearchInput())
const moduleFilter = ref('')
const logs = ref<any[]>([])
const total = ref(0)
const currentPage = ref(1)
const totalPages = ref(1)
const loading = ref(false)
const moduleLabels: Record<string, string> = {
  auth: '认证',
  book: '图书管理',
  borrow: '借还管理',
  reader: '读者管理',
  fine: '罚款管理',
  reservation: '预约管理',
  favorite: '收藏',
  notification: '通知',
  publisher: '出版社',
  location: '馆藏地',
  recommendation: '推荐管理',
  system: '系统管理',
}
const modules = ['', 'auth', 'book', 'borrow', 'reader', 'fine', 'reservation', 'favorite', 'notification', 'publisher', 'location', 'recommendation', 'system']

const visiblePages = computed(() => { const p: (number|string)[] = []; if (totalPages.value <= 5) { for(let i=1;i<=totalPages.value;i++) p.push(i) } else { p.push(1); const s=Math.max(2,currentPage.value-1);const e=Math.min(totalPages.value-1,currentPage.value+1); if(s>2) p.push('...'); for(let i=s;i<=e;i++) p.push(i); if(e<totalPages.value-1) p.push('...'); p.push(totalPages.value) } return p })

async function loadLogs() {
  loading.value = true
  try {
    const r = await listLogs(keyword.value || undefined, moduleFilter.value || undefined, currentPage.value, 15)
    logs.value = r.records; total.value = r.total; totalPages.value = r.pages || 1
  } catch { logs.value = [] } finally { loading.value = false }
}
function onSearch() { currentPage.value = 1; loadLogs() }

onMounted(() => { loadLogs() })

onUnmounted(() => { if (searchTimer) clearTimeout(searchTimer) })
</script>

<template>
  <div class="settings-page">
    <main class="main">
      <header class="header"><div class="header-left"><button class="btn-back" @click="goBack">←</button></div></header>
      <div class="toolbar">
        <div class="logs-search-wrap">
          <AppSearchBox
            v-model="keyword"
            :suggestions="userSuggestions"
            :loading="suggestLoading"
            placeholder="搜索用户名..."
            empty-text="未找到相关用户"
            :suggest-label="(u: any) => u.username"
            :suggest-sub="(u: any) => u.realName || ''"
            @select="selectUserSuggestion"
            @search="onSearch"
          />
        </div>
        <select v-model="moduleFilter" class="filter-select" @change="onSearch">
          <option value="">所有模块</option>
          <option v-for="m in modules.filter(Boolean)" :key="m" :value="m">{{ moduleLabels[m] || m }}</option>
        </select>
      </div>
      <div class="table">
        <div class="table-head"><span class="th" style="flex:1">用户名</span><span class="th" style="flex:1">操作</span><span class="th" style="flex:1">模块</span><span class="th" style="flex:1">IP</span><span class="th" style="flex:1">结果</span><span class="th" style="flex:1">耗时</span><span class="th" style="flex:1">时间</span></div>
        <div v-if="loading" class="table-empty">加载中...</div>
        <div v-if="!loading && logs.length === 0" class="table-empty">暂无日志</div>
        <div v-for="log in logs" :key="log.id" class="table-row">
          <span class="td td--title" style="flex:1">{{ log.username }}</span>
          <span class="td td--secondary" style="flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;min-width:0">{{ log.operation }}</span>
          <span class="td td--mono td--muted" style="flex:1">{{ moduleLabels[log.module] || log.module }}</span>
          <span class="td td--mono td--muted" style="flex:1">{{ log.requestIp || '—' }}</span>
          <div class="td" style="flex:1"><span class="status-badge" :style="{background:log.result==='success'?'var(--success,#34D399)':'var(--danger,#F87171)'}">{{ log.result }}</span></div>
          <span class="td td--mono td--muted" style="flex:1;text-align:right">{{ log.duration || '—' }}</span>
          <span class="td td--muted" style="flex:1;font-size:12px">{{ log.createTime ? log.createTime.slice(0,19) : '—' }}</span>
        </div>
      </div>
      <div class="pagination">
        <span class="page-info">共 {{ total }} 条，显示 {{ logs.length }} 条</span>
        <div class="page-buttons">
          <span :class="['page-prev',{'page--disabled':currentPage<=1}]" @click="currentPage>1&&(currentPage--,loadLogs())">←</span>
          <template v-for="p in visiblePages" :key="p"><div v-if="typeof p==='number'" :class="['page-num',{'page-num--active':p===currentPage}]" @click="currentPage=p;loadLogs()">{{ p }}</div><span v-else class="page-ellipsis">...</span></template>
          <span :class="['page-next',{'page--disabled':currentPage>=totalPages}]" @click="currentPage<totalPages&&(currentPage++,loadLogs())">→</span>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.settings-page { display: flex; min-height: 100vh; background: var(--bg-page,#F3F5FA); }
.main { flex: 1; padding: 24px 28px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; min-width: 0; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 12px; }
.btn-back { width: 36px; height: 36px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); border: 1px solid var(--border,#E0E4EE); cursor: pointer; font-size: 16px; display: flex; align-items: center; justify-content: center; color: var(--text-secondary,#5A6478); }
.header__title { font-family: var(--font-sans,Inter); font-size: 24px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; }
.toolbar { display: flex; gap: 12px; align-items: center; }
.logs-search-wrap { width: 300px; max-width: 100%; }
.filter-select { padding: 10px 14px; border-radius: 10px; background: var(--bg-primary,#FFF); border: 1.5px solid var(--border,#E0E4EE); font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-secondary,#5A6478); outline: none; cursor: pointer; }
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 1px; overflow: hidden; }
.table-head { display: flex; align-items: center; gap: 12px; padding: 14px 16px; background: var(--bg-secondary,#F3F5FA); }
.th { font-family: var(--font-sans,Inter); font-size: 12px; font-weight: 600; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.table-row { display: flex; align-items: center; gap: 12px; padding: 12px 16px; min-height: 56px; border-top: 0.5px solid var(--border,#E0E4EE); }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.td { flex-shrink: 0; font-family: var(--font-sans,Inter); font-size: 12px; display: flex; align-items: center; }
.td--title { font-weight: 500; color: var(--text-primary,#1A1F36); }
.td--secondary { color: var(--text-secondary,#5A6478); }
.td--mono { font-family: var(--font-mono,'Geist Mono',monospace); }
.td--muted { color: var(--text-muted,#8A93A6); }
.status-badge { padding: 2px 8px; border-radius: 999px; font-size: 10px; font-weight: 500; color: #FFF; }
.pagination { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; }
.page-info { font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-muted,#8A93A6); }
.page-buttons { display: flex; gap: 4px; align-items: center; }
.page-prev, .page-next { font-family: var(--font-sans,Inter); font-size: 12px; color: var(--accent,#6366F1); cursor: pointer; padding: 0 4px; }
.page--disabled { color: var(--text-muted,#8A93A6); cursor: default; pointer-events: none; }
.page-num { width: 30px; height: 30px; border-radius: var(--button-radius,999px); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-secondary,#5A6478); cursor: pointer; background: var(--bg-primary,#FFF); border: 1px solid var(--border,#E0E4EE); }
.page-num--active { background: var(--accent,#6366F1); color: #FFF; font-weight: 600; border-color: var(--accent,#6366F1); }
.page-ellipsis { font-size: 12px; color: var(--text-muted,#8A93A6); }</style>
