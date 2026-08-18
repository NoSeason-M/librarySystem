<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted, computed } from 'vue'
import { listReaders, getReaderTypes, createReader, updateReader, cardAction } from '../api/readers'
import type { ReaderItem, ReaderType } from '../api/readers'
import { getCurrentBorrowing } from '../api/borrow'

import http from '../api/index'
import AppSearchBox from '../components/AppSearchBox.vue'

// ===== Table =====
const keyword = ref('')
const readerSuggestions = ref<any[]>([])
const suggestLoading = ref(false)
let searchTimer: ReturnType<typeof setTimeout> | null = null

function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  const kw = keyword.value.trim()
  if (!kw) { readerSuggestions.value = []; return }
  suggestLoading.value = true
  searchTimer = setTimeout(async () => {
    try {
      const r = await listReaders(kw, undefined, undefined, 1, 8)
      readerSuggestions.value = r.records || []
    } catch { readerSuggestions.value = [] } finally { suggestLoading.value = false }
  }, 300)
}

function selectReaderSuggestion(r: any) {
  if (searchTimer) clearTimeout(searchTimer)
  readerSuggestions.value = []
  keyword.value = r.realName
  onSearch()
}

watch(keyword, () => onSearchInput())
const readers = ref<ReaderItem[]>([])
const total = ref(0)
const currentPage = ref(1)
const totalPages = ref(1)
const pageSize = 8
const loading = ref(false)
const errorMsg = ref('')

// ===== Filters =====
const defaultReaderTypes: ReaderType[] = [
  { id: 1, name: '学生', code: 'STUDENT', maxBorrow: 5, borrowDays: 30 },
  { id: 2, name: '教师', code: 'TEACHER', maxBorrow: 10, borrowDays: 60 },
  { id: 3, name: '教职工', code: 'STAFF', maxBorrow: 8, borrowDays: 45 },
  { id: 4, name: '校外读者', code: 'EXTERNAL', maxBorrow: 3, borrowDays: 14 },
]
const readerTypes = ref<ReaderType[]>(defaultReaderTypes)
const selectedTypeId = ref<number | undefined>(undefined)
const typeDropdownOpen = ref(false)
const selectedCardStatus = ref<number | undefined>(undefined)
const showAdvancedSearch = ref(false)
const advSearch = ref({ readerNo: "", email: "", registerDateStart: "", registerDateEnd: "" })
const statusDropdownOpen = ref(false)

// 高级搜索面板：搜索框处于被点击/焦点状态时弹出，点击其他地方时收起
const searchBarRef = ref<HTMLElement | null>(null)
const advPanelRef = ref<HTMLElement | null>(null)

function onDocClick(e: MouseEvent) {
  if (!showAdvancedSearch.value) return
  const target = e.target as Node
  if (searchBarRef.value?.contains(target) || advPanelRef.value?.contains(target)) return
  showAdvancedSearch.value = false
}

const statusFilterOptions = [
  { value: undefined, label: '卡状态' },
  { value: 1, label: '正常' },
  { value: 0, label: '挂失' },
  { value: 2, label: '冻结' },
]

// ===== Modal =====
const showCardModal = ref(false)
const cardReader = ref<ReaderItem | null>(null)
const cardActionLoading = ref(false)
const cardActionMsg = ref('')

const showAddModal = ref(false)
const addForm = ref({ realName: '', email: '', phone: '', readerTypeId: 1, remark: '' })
const saving = ref(false)
const submitError = ref('')

const showEditModal = ref(false)
const editForm = ref({ id: 0, realName: '', email: '', phone: '', readerTypeId: 1 })
const editLoading = ref(false)
const editError = ref('')

// ===== Computed =====
const filteredReaders = computed(() => {
  let result = readers.value
  if (selectedTypeId.value) {
    result = result.filter(r => r.readerTypeId === selectedTypeId.value)
  }
  if (selectedCardStatus.value !== undefined) {
    result = result.filter(r => r.cardStatus === selectedCardStatus.value)
  }
  return result
})

const visiblePages = computed(() => {
  const pages: (number | string)[] = []
  if (totalPages.value <= 5) {
    for (let i = 1; i <= totalPages.value; i++) pages.push(i)
  } else {
    pages.push(1)
    const start = Math.max(2, currentPage.value - 1)
    const end = Math.min(totalPages.value - 1, currentPage.value + 1)
    if (start > 2) pages.push('...')
    for (let i = start; i <= end; i++) pages.push(i)
    if (end < totalPages.value - 1) pages.push('...')
    pages.push(totalPages.value)
  }
  return pages
})

// ===== Methods =====
async function loadReaders() {
  loading.value = true
  try {
    const result = await listReaders(keyword.value || undefined, selectedTypeId.value, selectedCardStatus.value, currentPage.value, pageSize)
    readers.value = result.records
    total.value = result.total
    totalPages.value = result.pages || 1
  } catch {
    readers.value = []
    errorMsg.value = '加载读者失败'
  } finally {
    loading.value = false
  }
}

async function loadReaderTypes() {
  try {
    const types = await getReaderTypes()
    if (types && types.length > 0) {
      readerTypes.value = types
    }
  } catch { /* use defaults */ }
}

function onSearch() {
  currentPage.value = 1
  loadReaders()
}

function goToPage(page: number) {
  if (page < 1 || page > totalPages.value) return
  currentPage.value = page
  loadReaders()
}

function getCardStatusColor(status: number | undefined): string {
  if (status === undefined || status === 1) return 'var(--success, #34D399)'
  if (status === 0) return 'var(--danger, #F87171)'
  if (status === 2) return 'var(--text-muted, #8A93A6)'
  return 'var(--text-muted, #8A93A6)'
}

function getCardStatusLabel(status: number | undefined): string {
  if (status === undefined || status === 1) return '正常'
  if (status === 0) return '挂失'
  if (status === 2) return '冻结'
  return '未知'
}

function getInitials(name: string): string {
  return (name || '?').charAt(0).toUpperCase()
}

// ===== Detail Modal =====
const showDetailModal = ref(false)
const detailReader = ref<any>(null)
const detailReaderInfo = ref<any>(null)
const detailBorrowings = ref<any[]>([])
const detailLoading = ref(false)

async function openDetail(reader: ReaderItem) {
  detailLoading.value = true
  showDetailModal.value = true
  try {
    const [info, borrowings] = await Promise.all([
      http.get('/readers/' + reader.id),
      getCurrentBorrowing(reader.readerNo).catch(() => []),
    ])
    detailReader.value = reader
    detailReaderInfo.value = info
    detailBorrowings.value = borrowings
  } catch {
    detailReader.value = reader
    detailReaderInfo.value = null
    detailBorrowings.value = []
  } finally {
    detailLoading.value = false
  }
}

function closeDetail() {
  showDetailModal.value = false
  detailReader.value = null
  detailReaderInfo.value = null
  detailBorrowings.value = []
}

// ===== Card Action Modal =====
function openCardModal(reader: ReaderItem) {
  cardReader.value = reader
  cardActionMsg.value = ''
  showCardModal.value = true
}

async function handleCardAction(action: string) {
  if (!cardReader.value) return
  cardActionLoading.value = true
  cardActionMsg.value = ''
  try {
    await cardAction(cardReader.value.id, action)
    cardActionMsg.value = '读者证状态已更新！'
    loadReaders()
    const actionMap: Record<string, number> = { lost: 0, restore: 1, freeze: 2, unfreeze: 1 }
    cardReader.value.cardStatus = actionMap[action] ?? 1
    setTimeout(() => { showCardModal.value = false }, 800)
  } catch (err: any) {
    cardActionMsg.value = err.message || '操作失败'
  } finally {
    cardActionLoading.value = false
  }
}

// ===== Add Reader =====
function openAddModal() {
  addForm.value = { realName: '', email: '', phone: '', readerTypeId: 1, remark: '' }
  submitError.value = ''
  showAddModal.value = true
}

async function submitAdd() {
  if (!addForm.value.realName.trim()) {
    submitError.value = '请输入姓名'
    return
  }
  saving.value = true
  submitError.value = ''
  try {
    await createReader(addForm.value)
    showAddModal.value = false
    currentPage.value = 1
    loadReaders()
  } catch (err: any) {
    submitError.value = err.message || '创建读者失败'
  } finally {
    saving.value = false
  }
}

// ===== Edit Reader =====
function openEditModal(reader: ReaderItem) {
  editForm.value = {
    id: reader.id,
    realName: reader.realName || '',
    email: reader.email || '',
    phone: reader.phone || '',
    readerTypeId: reader.readerTypeId || 1,
  }
  editError.value = ''
  showEditModal.value = true
}

async function submitEdit() {
  if (!editForm.value.realName.trim()) {
    editError.value = '请输入姓名'
    return
  }
  editLoading.value = true
  editError.value = ''
  try {
    await updateReader(editForm.value.id, editForm.value)
    showEditModal.value = false
    loadReaders()
  } catch (err: any) {
    editError.value = err.message || '更新读者失败'
  } finally {
    editLoading.value = false
  }
}

onMounted(() => {
  loadReaders()
  loadReaderTypes()
  document.addEventListener('click', onDocClick, true)
})
onUnmounted(() => {
  document.removeEventListener('click', onDocClick, true)
  if (searchTimer) clearTimeout(searchTimer)
})
</script>

<template>
  <div class="admin-readers">

    <main class="main">
      <!-- Toolbar -->
      <div class="toolbar">
        <div ref="searchBarRef" class="readers-search-wrap" @click="showAdvancedSearch = true">
          <AppSearchBox
            v-model="keyword"
            :suggestions="readerSuggestions"
            :loading="suggestLoading"
            placeholder="按姓名、读者证号或电话搜索..."
            empty-text="未找到相关读者"
            :suggest-label="(r: any) => r.realName"
            :suggest-sub="(r: any) => r.readerNo + (r.phone ? ' · ' + r.phone : '')"
            @focus="showAdvancedSearch = true"
            @select="selectReaderSuggestion"
            @search="onSearch"
          />
        </div>
        <div class="filter-dropdown" @click="typeDropdownOpen = !typeDropdownOpen; statusDropdownOpen = false">
          <span>{{ selectedTypeId ? (readerTypes.find(t => t.id === selectedTypeId)?.name || '全部类型') : '全部类型' }}</span>
          <span class="filter-arrow">▼</span>
          <div v-if="typeDropdownOpen" class="dropdown-menu">
            <div class="dropdown-item" :class="{ 'dropdown-item--active': !selectedTypeId }" @click.stop="selectedTypeId = undefined; typeDropdownOpen = false; onSearch()">全部类型</div>
            <div v-for="t in readerTypes" :key="t.id"
              class="dropdown-item"
              :class="{ 'dropdown-item--active': selectedTypeId === t.id }"
              @click.stop="selectedTypeId = t.id; typeDropdownOpen = false; onSearch()">{{ t.name }}</div>
          </div>
        </div>
        <div class="filter-dropdown" @click="statusDropdownOpen = !statusDropdownOpen; typeDropdownOpen = false">
          <span>{{ statusFilterOptions.find(o => o.value === selectedCardStatus)?.label || '卡状态' }}</span>
          <span class="filter-arrow">▼</span>
          <div v-if="statusDropdownOpen" class="dropdown-menu">
            <div v-for="opt in statusFilterOptions" :key="String(opt.value)"
              class="dropdown-item"
              :class="{ 'dropdown-item--active': selectedCardStatus === opt.value }"
              @click.stop="selectedCardStatus = opt.value; statusDropdownOpen = false; onSearch()">{{ opt.label }}</div>
          </div>
        </div>
        <button v-perm="'reader:create'" class="btn-add" @click="openAddModal">
          <span class="btn-add__icon">+</span><span>新增读者</span>
        </button>
      </div>

      <div ref="advPanelRef" v-if="showAdvancedSearch" class="advanced-search">
        <div class="adv-row">
          <div class="adv-field"><label>读者证号</label><input v-model="advSearch.readerNo" placeholder="读者证号" @keyup.enter="onSearch" /></div>
          <div class="adv-field"><label>邮箱</label><input v-model="advSearch.email" placeholder="邮箱" @keyup.enter="onSearch" /></div>
          <div class="adv-field"><label>注册日期</label></div>
        </div>
        <div class="adv-row">
          <div class="adv-field"><label>起始</label><input v-model="advSearch.registerDateStart" type="date" /></div>
          <div class="adv-field"><label>截止</label><input v-model="advSearch.registerDateEnd" type="date" /></div>
          <div class="adv-field"></div>
        </div>
      </div>

      <div class="table">
        <div class="table-head">
          <span class="th" style="width:50px">头像</span>
          <span class="th" style="width:150px">姓名</span>
          <span class="th" style="width:130px">读者证号</span>
          <span class="th" style="width:90px">类型</span>
          <span class="th" style="width:110px">卡状态</span>
          <span class="th" style="width:70px">在借</span>
          <span class="th" style="width:130px">电话</span>
          <span class="th" style="width:150px">邮箱</span>
          <span class="th-spacer"></span>
          <span class="th th--right" style="width:150px">操作</span>
        </div>

        <div v-if="loading" class="table-empty">加载中...</div>
        <div v-if="!loading && filteredReaders.length === 0" class="table-empty">未找到读者</div>
        <div v-for="reader in filteredReaders" :key="reader.id" class="table-row">
          <div class="td" style="width:50px"><div class="avatar-circle">{{ getInitials(reader.realName) }}</div></div>
          <span class="td td--name" style="width:150px">{{ reader.realName }}</span>
          <span class="td td--mono" style="width:130px">{{ reader.readerNo }}</span>
          <span class="td td--secondary" style="width:90px">{{ reader.readerTypeName || '-' }}</span>
          <div class="td" style="width:110px">
            <span class="status-badge" :style="{ background: getCardStatusColor(reader.cardStatus) }">{{ getCardStatusLabel(reader.cardStatus) }}</span>
          </div>
          <span class="td td--secondary" style="width:70px">{{ reader.currentBorrowed }}</span>
          <span class="td td--secondary" style="width:130px">{{ reader.phone || '-' }}</span>
          <span class="td td--secondary" style="width:150px">{{ reader.email || '-' }}</span>
          <div class="td-spacer"></div>
          <div class="td td--actions" style="width:150px">
            <button class="btn-action btn-action--view" @click="openDetail(reader)">查看</button>
            <button v-perm="'reader:edit'" class="btn-action btn-action--edit" @click="openEditModal(reader)">编辑</button>
            <button v-perm="'reader:card'" class="btn-action btn-action--card" @click="openCardModal(reader)">挂失</button>
          </div>
        </div>
      </div>

      <!-- Pagination -->
      <div class="pagination">
        <span class="page-info">显示 {{ filteredReaders.length }} 条，共 {{ total }} 条</span>
        <div class="page-buttons">
          <span class="page-prev" :class="{ 'page--disabled': currentPage <= 1 }" @click="goToPage(currentPage - 1)">←</span>
          <template v-for="p in visiblePages" :key="p">
            <div v-if="typeof p === 'number'" :class="['page-num', { 'page-num--active': p === currentPage }]" @click="goToPage(p)">{{ p }}</div>
            <span v-else class="page-ellipsis">...</span>
          </template>
          <span class="page-next" :class="{ 'page--disabled': currentPage >= totalPages }" @click="goToPage(currentPage + 1)">→</span>
        </div>
      </div>
    </main>

    <!-- ===== Card Action Modal ===== -->
    <div v-if="showCardModal" class="modal-overlay" @click.self="showCardModal = false">
      <div class="modal modal--sm">
        <div class="modal__header">
          <h2 class="modal__title">读者证管理</h2>
          <button class="modal__close" @click="showCardModal = false">✕</button>
        </div>
        <div class="modal__body">
          <div v-if="cardReader" class="reader-info-card">
            <p class="reader-info-name">{{ cardReader.realName }}</p>
            <p class="reader-info-detail">{{ cardReader.readerNo }} · {{ cardReader.readerTypeName }} · 当前借阅: {{ cardReader.currentBorrowed }} 本</p>
            <span class="reader-info-badge" :style="{ background: getCardStatusColor(cardReader.cardStatus) }">{{ getCardStatusLabel(cardReader.cardStatus) }}</span>
          </div>
          <div v-if="cardActionMsg" class="msg" :class="cardActionMsg.includes('更新') ? 'msg--success' : 'msg--error'">{{ cardActionMsg }}</div>
          <div class="card-actions">
            <button v-perm="'reader:card'" class="card-action-btn" :disabled="cardActionLoading" @click="handleCardAction('lost')">
              <span class="card-action-icon" style="color:var(--danger,#F87171)">🔴</span>
              <span>挂失</span>
            </button>
            <button v-perm="'reader:card'" class="card-action-btn" :disabled="cardActionLoading" @click="handleCardAction('restore')">
              <span class="card-action-icon" style="color:var(--success,#34D399)">🟢</span>
              <span>解挂</span>
            </button>
            <button v-perm="'reader:card'" class="card-action-btn" :disabled="cardActionLoading" @click="handleCardAction('freeze')">
              <span class="card-action-icon" style="color:var(--text-muted,#8A93A6)">⏸️</span>
              <span>冻结</span>
            </button>
            <button v-perm="'reader:card'" class="card-action-btn" :disabled="cardActionLoading" @click="handleCardAction('unfreeze')">
              <span class="card-action-icon" style="color:var(--accent,#6366F1)">▶️</span>
              <span>解冻</span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Add Reader Modal ===== -->
    <div v-if="showAddModal" class="modal-overlay" @click.self="showAddModal = false">
      <div class="modal">
        <div class="modal__header">
          <h2 class="modal__title">新增读者</h2>
          <button class="modal__close" @click="showAddModal = false">✕</button>
        </div>
        <div v-if="submitError" class="modal__error">{{ submitError }}</div>
        <div class="modal__body">
          <div class="form-row-2">
            <div class="field">
              <label class="field-label">姓名 *</label>
              <div class="input-box"><input v-model="addForm.realName" type="text" placeholder="真实姓名" /></div>
            </div>
            <div class="field">
              <label class="field-label">读者类型</label>
              <div class="input-box select-box">
                <select v-model="addForm.readerTypeId">
                  <option v-for="t in readerTypes" :key="t.id" :value="t.id">{{ t.name }}</option>
                </select>
                <span class="select-arrow">▼</span>
              </div>
            </div>
          </div>
          <div class="form-row-2">
            <div class="field">
              <label class="field-label">邮箱</label>
              <div class="input-box"><input v-model="addForm.email" type="email" placeholder="电子邮箱" /></div>
            </div>
            <div class="field">
              <label class="field-label">电话</label>
              <div class="input-box"><input v-model="addForm.phone" type="tel" placeholder="手机号" /></div>
            </div>
          </div>
        </div>
        <div class="modal__footer">
          <button class="btn-cancel" @click="showAddModal = false">取消</button>
          <button v-perm="'reader:create'" class="btn-primary" :disabled="saving" @click="submitAdd">
            <span v-if="saving" class="spinner"></span><span v-else>创建读者</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ===== Edit Reader Modal ===== -->
    <div v-if="showEditModal" class="modal-overlay" @click.self="showEditModal = false">
      <div class="modal">
        <div class="modal__header">
          <h2 class="modal__title">编辑读者</h2>
          <button class="modal__close" @click="showEditModal = false">✕</button>
        </div>
        <div v-if="editError" class="modal__error">{{ editError }}</div>
        <div class="modal__body">
          <div class="form-row-2">
            <div class="field">
              <label class="field-label">姓名</label>
              <div class="input-box"><input v-model="editForm.realName" type="text" placeholder="真实姓名" /></div>
            </div>
            <div class="field">
              <label class="field-label">读者类型</label>
              <div class="input-box select-box">
                <select v-model="editForm.readerTypeId">
                  <option v-for="t in readerTypes" :key="t.id" :value="t.id">{{ t.name }}</option>
                </select>
                <span class="select-arrow">▼</span>
              </div>
            </div>
          </div>
          <div class="form-row-2">
            <div class="field">
              <label class="field-label">邮箱</label>
              <div class="input-box"><input v-model="editForm.email" type="email" placeholder="电子邮箱" /></div>
            </div>
            <div class="field">
              <label class="field-label">电话</label>
              <div class="input-box"><input v-model="editForm.phone" type="tel" placeholder="手机号" /></div>
            </div>
          </div>
        </div>
        <div class="modal__footer">
          <button class="btn-cancel" @click="showEditModal = false">取消</button>
          <button v-perm="'reader:edit'" class="btn-primary" :disabled="editLoading" @click="submitEdit">
            <span v-if="editLoading" class="spinner"></span><span v-else>保存修改</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ===== Detail Modal ===== -->
    <div v-if="showDetailModal" class="modal-overlay" @click.self="closeDetail">
      <div class="modal modal--lg">
        <div class="modal__header">
          <h2 class="modal__title">{{ detailReader?.realName || '读者详情' }}</h2>
          <button class="modal__close" @click="closeDetail">✕</button>
        </div>
        <div class="modal__body">
          <div v-if="detailLoading" class="table-empty">加载中...</div>
          <template v-if="!detailLoading && detailReader">
            <!-- Reader Profile -->
            <div class="detail-profile">
              <div class="detail-avatar">{{ getInitials(detailReader.realName) }}</div>
              <div class="detail-profile-fields">
                <div class="detail-field"><span class="detail-key">姓名</span><span class="detail-val">{{ detailReader.realName }}</span></div>
                <div class="detail-field"><span class="detail-key">读者证号</span><span class="detail-val">{{ detailReader.readerNo }}</span></div>
                <div class="detail-field"><span class="detail-key">读者类型</span><span class="detail-val">{{ detailReader.readerTypeName || '-' }}</span></div>
                <div class="detail-field"><span class="detail-key">卡状态</span><span class="detail-val"><span class="status-badge" :style="{ background: getCardStatusColor(detailReader.cardStatus) }">{{ getCardStatusLabel(detailReader.cardStatus) }}</span></span></div>
                <div class="detail-field"><span class="detail-key">电话</span><span class="detail-val">{{ detailReader.phone || '-' }}</span></div>
                <div class="detail-field"><span class="detail-key">邮箱</span><span class="detail-val">{{ detailReader.email || '-' }}</span></div>
                <div class="detail-field"><span class="detail-key">注册日期</span><span class="detail-val">{{ detailReader.registerDate || '-' }}</span></div>
                <div class="detail-field"><span class="detail-key">有效期至</span><span class="detail-val">{{ detailReader.expireDate || '-' }}</span></div>
              </div>
            </div>

            <!-- Stats -->
            <div class="detail-stats">
              <div class="detail-stat-card"><span class="detail-stat-label">累计借阅</span><span class="detail-stat-value">{{ detailReader.totalBorrowed ?? 0 }} 次</span></div>
              <div class="detail-stat-card"><span class="detail-stat-label">当前在借</span><span class="detail-stat-value">{{ detailReader.currentBorrowed ?? 0 }} 本</span></div>
              <div class="detail-stat-card"><span class="detail-stat-label">累计罚款</span><span class="detail-stat-value" style="color:var(--danger,#F87171)">{{ detailReader.totalFines ? '¥' + detailReader.totalFines : '¥0.00' }}</span></div>
            </div>

            <!-- Current Borrowings -->
            <div class="detail-section">
              <h3 class="detail-section-title">当前借阅</h3>
              <div v-if="detailBorrowings.length === 0" class="table-empty">暂无借阅记录</div>
              <div v-for="b in detailBorrowings" :key="b.id" class="detail-borrow-row">
                <span class="detail-borrow-icon">📖</span>
                <div class="detail-borrow-info">
                  <span class="detail-borrow-title">{{ b.bookTitle }}</span>
                  <span class="detail-borrow-due">应还：{{ b.dueDate }} {{ b.overdue ? '(逾期' + b.overdueDays + '天)' : '(剩余' + b.remainingDays + '天)' }}</span>
                </div>
                <span :class="['detail-borrow-status', { 'detail-borrow-status--overdue': b.overdue }]">
                  {{ b.overdue ? '逾期' : '在借' }}
                </span>
              </div>
            </div>
          </template>
        </div>
        <div class="modal__footer"><button class="btn-primary" @click="closeDetail">关闭</button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin-readers { display: flex; min-height: 100vh; flex: 1; width: 100%; background: var(--bg-page, #F3F5FA); }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header__title { font-family: var(--font-sans, Inter); font-size: 24px; font-weight: 700; color: var(--text-primary, #1A1F36); margin: 0; }
.btn-add { display: flex; align-items: center; gap: 8px; padding: 10px 20px; border-radius: var(--button-radius,999px); background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; border: none; cursor: pointer; transition: opacity 0.15s; }
.btn-add:hover { opacity: 0.9; }
.btn-add__icon { font-size: 16px; line-height: 1; }

/* Toolbar */
.toolbar { display: flex; gap: 12px; align-items: center; position: relative; }
.readers-search-wrap { width: 480px; max-width: 100%; }

.filter-dropdown { position: relative; display: flex; align-items: center; justify-content: space-between; width: 140px; padding: 10px 14px; border-radius: 10px; background: var(--bg-primary, #FFF); border: 1.5px solid var(--border, #E0E4EE); font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-secondary, #5A6478); cursor: pointer; user-select: none; }
.filter-arrow { font-size: 10px; color: var(--text-muted, #8A93A6); }
.dropdown-menu { position: absolute; top: calc(100% + 4px); left: 0; width: 200px; max-height: 280px; overflow-y: auto; background: var(--bg-primary, #FFF); border-radius: 12px; border: 1px solid var(--border, #E0E4EE); box-shadow: 0 4px 16px rgba(0,0,0,0.08); z-index: 100; padding: 4px; }
.dropdown-item { padding: 8px 14px; border-radius: 8px; font-size: 13px; color: var(--text-secondary, #5A6478); cursor: pointer; transition: background 0.1s; }
.dropdown-item:hover { background: var(--bg-secondary, #F3F5FA); }
.dropdown-item--active { background: var(--accent-light, #E0E7FF); color: var(--accent, #6366F1); font-weight: 500; }

/* Table */
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius, 16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 2px; overflow: hidden; }
.table-head { display: flex; align-items: center; padding: 14px 20px; background: var(--bg-secondary, #F3F5FA); }
.th { font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 600; color: var(--text-muted, #8A93A6); flex-shrink: 0; }
.th--right { text-align: right; }
.th-spacer { flex: 1; }
.table-row { display: flex; align-items: center; padding: 12px 20px; min-height: 72px; border-top: 0.5px solid var(--border, #E0E4EE); }
.table-empty { padding: 40px 20px; text-align: center; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-muted, #8A93A6); }
.td { flex-shrink: 0; display: flex; align-items: center; }
.td--name { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--text-primary, #1A1F36); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.td--secondary { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-secondary, #5A6478); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.td--mono { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 12px; color: var(--text-secondary, #5A6478); }
.td-spacer { flex: 1; }
.td--actions { display: flex; gap: 4px; justify-content: flex-end; }

.avatar-circle { width: 36px; height: 36px; border-radius: 999px; background: var(--accent-light, #E0E7FF); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 600; color: var(--accent, #6366F1); }
.status-badge { padding: 4px 10px; border-radius: 999px; font-family: var(--font-sans, Inter); font-size: 11px; font-weight: 500; color: var(--text-inverse, #FFF); white-space: nowrap; }

.btn-action { padding: 5px 8px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans, Inter); font-size: 10px; font-weight: 500; transition: opacity 0.15s; }
.btn-action:hover { opacity: 0.8; }
.btn-action--view { background: rgba(99,102,241,0.06); color: var(--accent, #6366F1); }
.btn-action--edit { background: var(--accent-light, #E0E7FF); color: var(--accent, #6366F1); }
.btn-action--card { background: rgba(99,102,241, 0.08); color: var(--accent, #6366F1); }

/* Pagination */
.pagination { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; }
.page-info { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-muted, #8A93A6); }
.page-buttons { display: flex; gap: 4px; align-items: center; }
.page-prev, .page-next { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--accent, #6366F1); cursor: pointer; padding: 0 4px; }
.page--disabled { color: var(--text-muted, #8A93A6); cursor: default; pointer-events: none; }
.page-num { width: 32px; height: 32px; border-radius: var(--button-radius,999px); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-secondary, #5A6478); cursor: pointer; background: var(--bg-primary, #FFF); border: 1px solid var(--border, #E0E4EE); }
.page-num--active { background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); font-weight: 600; border-color: var(--accent, #6366F1); }
.page-ellipsis { font-size: 12px; color: var(--text-muted, #8A93A6); padding: 0 4px; }

/* Modal */
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 520px; background: var(--bg-primary, #FFF); border-radius: var(--card-radius, 16px); display: flex; flex-direction: column; max-height: 90vh; overflow-y: auto; }
.modal--sm { max-width: 380px; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-family: var(--font-sans, Inter); font-size: 20px; font-weight: 600; color: var(--text-primary, #1A1F36); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary, #F3F5FA); border: none; font-size: 14px; color: var(--text-muted, #8A93A6); cursor: pointer; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.modal__close:hover { background: var(--border, #E0E4EE); }
.modal__error { margin: 12px 28px 0; padding: 10px 14px; border-radius: 10px; background: rgba(248,113,113,0.1); color: var(--danger, #F87171); font-size: 13px; }
.modal__body { padding: 24px 28px; display: flex; flex-direction: column; gap: 16px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }

.msg { padding: 10px 14px; border-radius: 10px; font-size: 13px; }
.msg--success { background: rgba(52,211,153,0.1); color: var(--success, #34D399); border: 1px solid var(--success, #34D399); }
.msg--error { background: rgba(248,113,113,0.1); color: var(--danger, #F87171); border: 1px solid var(--danger, #F87171); }
.reader-info-card { display: flex; flex-direction: column; gap: 6px; padding: 14px; background: var(--bg-secondary, #F3F5FA); border-radius: 10px; }
.reader-info-name { font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; color: var(--text-primary, #1A1F36); margin: 0; }
.reader-info-detail { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-muted, #8A93A6); margin: 0; }
.reader-info-badge { display: inline-flex; align-items: center; padding: 4px 10px; border-radius: 999px; font-family: var(--font-sans, Inter); font-size: 11px; font-weight: 500; color: var(--text-inverse, #FFF); width: fit-content; }
.card-actions { display: flex; flex-direction: column; gap: 8px; }
.card-action-btn { display: flex; align-items: center; gap: 12px; padding: 14px 16px; border-radius: var(--button-radius,999px); background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; cursor: pointer; font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 500; color: var(--text-primary, #1A1F36); transition: box-shadow 0.15s; text-align: left; width: 100%; }
.card-action-btn:hover:not(:disabled) { box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.card-action-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.card-action-icon { font-size: 18px; line-height: 1; }

.field { display: flex; flex-direction: column; gap: 6px; flex: 1; min-width: 0; }
.field-label { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--text-primary, #1A1F36); }
.input-box { width: 100%; padding: 10px 14px; border-radius: var(--input-radius, 12px); background: var(--bg-secondary, #F3F5FA); border: 1.5px solid var(--border, #E0E4EE); transition: border-color 0.2s; }
.input-box:focus-within { border-color: var(--accent, #6366F1); border-width: 2px; }
.input-box input, .input-box select { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-primary, #1A1F36); }
.input-box input::placeholder { color: var(--text-muted, #8A93A6); }
.select-box { position: relative; padding: 0; }
.select-box select { width: 100%; padding: 10px 14px; cursor: pointer; appearance: none; -webkit-appearance: none; }
.select-arrow { position: absolute; right: 14px; top: 50%; transform: translateY(-50%); font-size: 10px; color: var(--text-muted, #8A93A6); pointer-events: none; }
.form-row-2 { display: flex; gap: 12px; }

.btn-primary { display: flex; align-items: center; justify-content: center; padding: 10px 24px; border-radius: var(--button-radius, 10px); background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; border: none; cursor: pointer; transition: opacity 0.15s; min-width: 120px; }
.btn-primary:hover:not(:disabled) { opacity: 0.9; }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-cancel { display: flex; align-items: center; justify-content: center; padding: 10px 24px; border-radius: var(--button-radius, 10px); background: var(--bg-primary, #FFF); color: var(--text-secondary, #5A6478); font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 500; border: 1.5px solid var(--border, #E0E4EE); cursor: pointer; transition: background 0.15s; }
.btn-cancel:hover { background: var(--bg-secondary, #F3F5FA); }
.spinner { width: 16px; height: 16px; border: 2px solid var(--text-inverse, #FFF); border-top-color: transparent; border-radius: 50%; animation: spin 0.6s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.advanced-search { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; padding: 16px; display: flex; flex-direction: column; gap: 12px; }
.adv-row { display: flex; gap: 16px; }
.adv-field { flex: 1; display: flex; flex-direction: column; gap: 4px; }
.adv-field label { font-size: 11px; color: var(--text-muted,#8A93A6); font-weight: 500; }
.adv-field input, .adv-field select { padding: 8px 10px; border-radius: 8px; border: 1.5px solid var(--border,#E0E4EE); background: var(--bg-secondary,#F3F5FA); font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-primary,#1A1F36); outline: none; }
.adv-field input:focus, .adv-field select:focus { border-color: var(--accent,#6366F1); }

/* Detail Modal */
.modal--lg { max-width: 640px; }
.detail-profile { display: flex; gap: 24px; align-items: center; }
.detail-avatar { width: 72px; height: 72px; border-radius: 999px; background: var(--accent-light,#E0E7FF); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans,Inter); font-size: 28px; font-weight: 600; color: var(--accent,#6366F1); flex-shrink: 0; }
.detail-profile-fields { flex: 1; display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
.detail-field { display: flex; flex-direction: column; gap: 2px; }
.detail-key { font-family: var(--font-sans,Inter); font-size: 11px; color: var(--text-muted,#8A93A6); }
.detail-val { font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); display: flex; align-items: center; gap: 6px; }
.detail-stats { display: flex; gap: 12px; }
.detail-stat-card { flex: 1; padding: 14px; background: var(--bg-secondary,#F3F5FA); border-radius: 10px; display: flex; flex-direction: column; align-items: center; gap: 4px; }
.detail-stat-label { font-family: var(--font-sans,Inter); font-size: 11px; color: var(--text-muted,#8A93A6); }
.detail-stat-value { font-family: var(--font-mono,'Geist Mono',monospace); font-size: 18px; font-weight: 700; color: var(--text-primary,#1A1F36); }
.detail-section { display: flex; flex-direction: column; gap: 8px; }
.detail-section-title { font-family: var(--font-sans,Inter); font-size: 15px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.detail-borrow-row { display: flex; align-items: center; gap: 12px; padding: 10px 14px; background: var(--bg-secondary,#F3F5FA); border-radius: 10px; }
.detail-borrow-icon { font-size: 20px; }
.detail-borrow-info { flex: 1; display: flex; flex-direction: column; gap: 2px; }
.detail-borrow-title { font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.detail-borrow-due { font-family: var(--font-sans,Inter); font-size: 11px; color: var(--text-muted,#8A93A6); }
.detail-borrow-status { font-family: var(--font-sans,Inter); font-size: 12px; font-weight: 500; color: var(--success,#34D399); padding: 4px 10px; border-radius: 999px; background: rgba(52,211,153,0.12); }
.detail-borrow-status--overdue { color: var(--danger,#F87171); background: rgba(248,113,113,0.12); }</style>
