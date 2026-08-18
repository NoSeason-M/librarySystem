<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { listAdminRecommendations, createRecommendation, updateRecommendation, deleteRecommendation } from '../api/recommendations'
import { searchBooks } from '../api/books'

const recs = ref<any[]>([])
const loading = ref(false)

const showModal = ref(false)
const modalMode = ref<'create' | 'edit'>('create')
const editId = ref(0)
const form = ref({ bookInfoId: 0, bookTitle: '', remark: '', sort: 0 })
const saving = ref(false)
const formError = ref('')

// 图书搜索（联想搜索：输入即搜索，可点击候选直接选中）
const searchKeyword = ref('')
const searchResults = ref<any[]>([])
const searching = ref(false)
const showSuggest = ref(false)
const selectedBookId = ref<number | null>(null)
const selectedBookTitle = ref('')
let searchTimer: ReturnType<typeof setTimeout> | null = null

async function loadRecs() {
  loading.value = true
  try { recs.value = await listAdminRecommendations() } catch { recs.value = [] } finally { loading.value = false }
}

function openCreate() {
  modalMode.value = 'create'; editId.value = 0
  form.value = { bookInfoId: 0, bookTitle: '', remark: '', sort: recs.value.length > 0 ? recs.value.length : 0 }
  clearBookSearch()
  selectedBookId.value = null; selectedBookTitle.value = ''
  formError.value = ''; showModal.value = true
}

function openEdit(rec: any) {
  modalMode.value = 'edit'; editId.value = rec.id
  form.value = { bookInfoId: rec.bookInfoId, bookTitle: rec.title || '', remark: rec.remark || '', sort: rec.sort ?? 0 }
  selectedBookId.value = rec.bookInfoId; selectedBookTitle.value = rec.title || ''
  clearBookSearch()
  formError.value = ''; showModal.value = true
}

function clearBookSearch() {
  if (searchTimer) { clearTimeout(searchTimer); searchTimer = null }
  searchKeyword.value = ''
  searchResults.value = []
  showSuggest.value = false
}

function clearSelected() {
  selectedBookId.value = null
  selectedBookTitle.value = ''
  form.value.bookInfoId = 0
  form.value.bookTitle = ''
}

function onSearchInput() {
  clearSelected()
  if (!searchKeyword.value.trim()) { searchResults.value = []; showSuggest.value = false; return }
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => { doSearchBook() }, 300)
}

function onSearchFocus() {
  if (searchKeyword.value.trim() && searchResults.value.length > 0) showSuggest.value = true
}

function clearBookSuggest() {
  // delay so the mousedown on a suggestion fires first
  setTimeout(() => { showSuggest.value = false }, 200)
}

async function doSearchBook() {
  const kw = searchKeyword.value.trim()
  if (!kw) { searchResults.value = []; showSuggest.value = false; return }
  searching.value = true; showSuggest.value = true
  try {
    const r = await searchBooks({ keyword: kw, page: 1, size: 8 })
    searchResults.value = r.records || []
  } catch { searchResults.value = [] } finally { searching.value = false }
}

function selectBook(b: any) {
  selectedBookId.value = b.id
  selectedBookTitle.value = b.title
  form.value.bookInfoId = b.id
  form.value.bookTitle = b.title
  showSuggest.value = false
  searchKeyword.value = ''
}

onUnmounted(() => { if (searchTimer) clearTimeout(searchTimer) })

async function submitForm() {
  if (!selectedBookId.value) { formError.value = '请选择要推荐的图书'; return }
  formError.value = ''
  saving.value = true
  const payload = { bookInfoId: selectedBookId.value, remark: form.value.remark, sort: Number(form.value.sort) || 0 }
  try {
    if (modalMode.value === 'create') await createRecommendation(payload)
    else await updateRecommendation(editId.value, payload)
    showModal.value = false; loadRecs()
  } catch (err: any) { formError.value = err.message || '操作失败' } finally { saving.value = false }
}

async function handleDelete(rec: any) {
  if (!confirm(`确认移除推荐《${rec.title}》？`)) return
  try { await deleteRecommendation(rec.id); loadRecs() } catch (err: any) { alert(err.message || '删除失败') }
}

async function move(index: number, dir: -1 | 1) {
  const target = index + dir
  if (target < 0 || target >= recs.value.length) return
  const a = recs.value[index], b = recs.value[target]
  try {
    await Promise.all([
      updateRecommendation(a.id, { sort: b.sort }),
      updateRecommendation(b.id, { sort: a.sort }),
    ])
    loadRecs()
  } catch (err: any) { alert(err.message || '调整失败') }
}

onMounted(() => { loadRecs() })
</script>

<template>
  <div class="admin-rec">
    <main class="main">
      <div class="toolbar">
        <div class="toolbar-title">推荐图书管理</div>
        <button class="btn-add" @click="openCreate"><span class="btn-add__icon">+</span><span>添加推荐</span></button>
      </div>

      <div class="table">
        <div class="table-head"><span class="th" style="width:240px">图书</span><span class="th" style="width:260px">推荐语</span><span class="th" style="width:80px">排序</span><span class="th-spacer"></span><span class="th th--right" style="width:220px">操作</span></div>
        <div v-if="loading" class="table-empty">加载中...</div>
        <div v-if="!loading && recs.length === 0" class="table-empty">暂无推荐，点击右上角「添加推荐」</div>
        <div v-for="(rec, i) in recs" :key="rec.id" class="table-row">
          <span class="td td--title" style="width:240px">{{ rec.title }}<span class="td-sub">{{ rec.author }}</span></span>
          <span class="td td--secondary" style="width:260px">{{ rec.remark || '—' }}</span>
          <span class="td td--mono td--muted" style="width:80px">{{ rec.sort ?? 0 }}</span>
          <div class="td-spacer"></div>
          <div class="td td--actions" style="width:220px">
            <button class="btn-sm btn-sm--edit" :disabled="i === 0" @click="move(i, -1)">上移</button>
            <button class="btn-sm btn-sm--edit" :disabled="i === recs.length - 1" @click="move(i, 1)">下移</button>
            <button class="btn-sm btn-sm--edit" @click="openEdit(rec)">编辑</button>
            <button class="btn-sm btn-sm--danger" @click="handleDelete(rec)">删除</button>
          </div>
        </div>
      </div>
    </main>

    <!-- Add/Edit Modal -->
    <div v-if="showModal" class="modal-overlay" @click.self="showModal = false">
      <div class="modal">
        <div class="modal__header"><h2 class="modal__title">{{ modalMode === 'create' ? '添加推荐' : '编辑推荐' }}</h2><button class="modal__close" @click="showModal = false">✕</button></div>
        <div v-if="formError" class="modal__error">{{ formError }}</div>
        <div class="modal__body">
          <div class="field">
            <label class="field-label">选择图书 *</label>
            <div class="book-pick">
              <div class="book-search-box">
                <span class="book-search-icon">🔍</span>
                <input v-model="searchKeyword" type="text" placeholder="输入书名、作者或ISBN，边输入边联想..." @input="onSearchInput" @focus="onSearchFocus" @blur="clearBookSuggest()" @keyup.enter="doSearchBook" />
                <button class="search-btn-sm" @click="doSearchBook">搜索</button>
              </div>
              <div v-if="showSuggest" class="suggest-dropdown">
                <div v-if="searching" class="suggest-tip">搜索中...</div>
                <template v-else-if="searchResults.length > 0">
                  <div v-for="b in searchResults" :key="b.id" :class="['suggest-item', { 'suggest-item--active': selectedBookId === b.id }]" @mousedown.prevent="selectBook(b)">
                    <span class="suggest-title">{{ b.title }}</span>
                    <span class="suggest-sub">{{ b.author }}<template v-if="b.isbn"> · {{ b.isbn }}</template></span>
                  </div>
                </template>
                <div v-else class="suggest-tip">未找到相关图书</div>
              </div>
              <div v-if="selectedBookId && !showSuggest" class="pick-selected">
                <span>已选：《{{ selectedBookTitle }}》</span>
                <button class="pick-clear" title="重新选择" @click="clearSelected">✕</button>
              </div>
            </div>
          </div>
          <div class="field">
            <label class="field-label">推荐语</label>
            <div class="input-box"><input v-model="form.remark" type="text" placeholder="例如：本月馆方特别推荐" maxlength="200" /></div>
          </div>
          <div class="field">
            <label class="field-label">排序（数字越小越靠前）</label>
            <div class="input-box"><input v-model.number="form.sort" type="number" placeholder="0" /></div>
          </div>
        </div>
        <div class="modal__footer"><button class="btn-cancel" @click="showModal = false">取消</button><button class="btn-primary" :disabled="saving" @click="submitForm"><span v-if="saving" class="spinner"></span><span v-else>{{ modalMode === 'create' ? '添加' : '保存' }}</span></button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin-rec { display: flex; min-height: 100vh; flex: 1; width: 100%; background: var(--bg-page, #F3F5FA); }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }

.toolbar { display: flex; justify-content: space-between; align-items: center; }
.toolbar-title { font-family: var(--font-sans, Inter); font-size: 20px; font-weight: 600; color: var(--text-primary, #1A1F36); }
.btn-add { display: flex; align-items: center; gap: 8px; padding: 10px 20px; border-radius: var(--button-radius,999px); background: var(--accent,#6366F1); color: var(--text-inverse,#FFF); border: none; cursor: pointer; font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; }
.btn-add:hover { opacity: 0.9; }
.btn-add__icon { font-size: 16px; line-height: 1; }

.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 2px; overflow: hidden; }
.table-head { display: flex; align-items: center; padding: 14px 20px; background: var(--bg-secondary,#F3F5FA); }
.th { font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 600; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.th--right { text-align: right; }
.th-spacer { flex: 1; }
.table-row { display: flex; align-items: center; padding: 12px 20px; min-height: 56px; border-top: 0.5px solid var(--border,#E0E4EE); }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.td { flex-shrink: 0; display: flex; align-items: center; gap: 6px; font-family: var(--font-sans, Inter); font-size: 12px; }
.td--title { font-weight: 500; color: var(--text-primary,#1A1F36); flex-direction: column; align-items: flex-start; gap: 2px; }
.td--secondary { color: var(--text-secondary,#5A6478); }
.td--mono { font-family: var(--font-mono,'Geist Mono',monospace); }
.td--muted { color: var(--text-muted,#8A93A6); }
.td-sub { font-size: 11px; color: var(--text-muted,#8A93A6); font-weight: 400; }
.td-spacer { flex: 1; }
.td--actions { display: flex; gap: 6px; justify-content: flex-end; }

.btn-sm { padding: 5px 10px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans, Inter); font-size: 10px; font-weight: 500; transition: opacity 0.15s; }
.btn-sm:hover:not(:disabled) { opacity: 0.8; }
.btn-sm:disabled { opacity: 0.4; cursor: not-allowed; }
.btn-sm--edit { background: var(--accent-light,#E0E7FF); color: var(--accent,#6366F1); }
.btn-sm--danger { background: rgba(248,113,113,0.1); color: var(--danger,#F87171); }

.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 560px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); display: flex; flex-direction: column; max-height: 90vh; overflow-y: auto; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-family: var(--font-sans, Inter); font-size: 20px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary,#F3F5FA); border: none; font-size: 14px; color: var(--text-muted,#8A93A6); cursor: pointer; display: flex; align-items: center; justify-content: center; }
.modal__error { margin: 12px 28px 0; padding: 10px 14px; border-radius: 10px; background: rgba(248,113,113,0.1); color: var(--danger,#F87171); font-size: 13px; }
.modal__body { padding: 24px 28px; display: flex; flex-direction: column; gap: 16px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field-label { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.input-box { width: 100%; padding: 10px 14px; border-radius: var(--input-radius,12px); background: var(--bg-secondary,#F3F5FA); border: 1.5px solid var(--border,#E0E4EE); }
.input-box input { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.input-box input::placeholder { color: var(--text-muted,#8A93A6); }
.book-pick { position: relative; }
.book-search-box { display: flex; align-items: center; gap: 8px; width: 100%; padding: 4px 6px 4px 16px; border-radius: 999px; background: var(--bg-secondary,#F3F5FA); border: 1.5px solid var(--border,#E0E4EE); transition: border-color 0.2s; }
.book-search-box:focus-within { border-color: var(--accent,#6366F1); }
.book-search-icon { font-size: 14px; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.book-search-box input { flex: 1; height: 34px; background: transparent; border: none; outline: none; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.book-search-box input::placeholder { color: var(--text-muted,#8A93A6); }
.search-btn-sm { padding: 7px 16px; border-radius: 999px; background: var(--accent,#6366F1); color: #FFF; border: none; cursor: pointer; font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 600; flex-shrink: 0; transition: opacity 0.15s; }
.search-btn-sm:hover { opacity: 0.9; }
.suggest-dropdown { position: absolute; top: calc(100% + 4px); left: 0; right: 0; background: var(--bg-primary,#FFF); border-radius: 12px; border: 1px solid var(--border,#E0E4EE); box-shadow: 0 4px 16px rgba(0,0,0,0.08); z-index: 200; max-height: 240px; overflow-y: auto; padding: 4px; }
.suggest-item { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 9px 12px; border-radius: 8px; cursor: pointer; transition: background 0.1s; }
.suggest-item:hover, .suggest-item--active { background: var(--accent-light,#E0E7FF); }
.suggest-title { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.suggest-sub { font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.suggest-tip { padding: 12px; font-size: 12px; color: var(--text-muted,#8A93A6); text-align: center; }
.pick-selected { margin-top: 8px; display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 10px 14px; border-radius: 10px; background: var(--accent-light,#E0E7FF); font-family: var(--font-sans, Inter); font-size: 13px; color: var(--accent,#6366F1); }
.pick-clear { width: 20px; height: 20px; border-radius: 999px; border: none; background: rgba(99,102,241,0.15); color: var(--accent,#6366F1); font-size: 10px; line-height: 1; cursor: pointer; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.pick-clear:hover { background: rgba(99,102,241,0.25); }
.btn-cancel { padding: 10px 24px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); color: var(--text-secondary,#5A6478); font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 500; border: 1.5px solid var(--border,#E0E4EE); cursor: pointer; }
.btn-primary { display: flex; align-items: center; gap: 8px; padding: 10px 20px; border-radius: var(--button-radius,999px); background: var(--accent,#6366F1); color: var(--text-inverse,#FFF); font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; border: none; cursor: pointer; }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.spinner { width: 16px; height: 16px; border: 2px solid #FFF; border-top-color: transparent; border-radius: 50%; animation: spin 0.6s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
</style>
