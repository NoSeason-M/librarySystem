<script setup lang="ts">
import { ref, computed, watch, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { checkReader, checkBarcode, borrowBooks, findReturn, returnBooks } from '../api/borrow'
import { listReaders } from '../api/readers'
import AppSearchBox from '../components/AppSearchBox.vue'

// ======== No tab state — both panels always visible ========

// 快捷操作传入 ?mode=borrow|return 时高亮对应面板
const route = useRoute()
const activeMode = ref<'borrow' | 'return' | null>(null)
watch(
  () => route.query.mode,
  (m) => {
    activeMode.value = m === 'return' ? 'return' : m === 'borrow' ? 'borrow' : null
  },
  { immediate: true },
)

// ======== Borrow state ========
const readerNoInput = ref('')
const readerInfo = ref<any>(null)
const readerLoading = ref(false)
const barcodeInput = ref('')
const scannedBooks = ref<any[]>([])
const borrowLoading = ref(false)
const borrowResult = ref<any>(null)

// 读者联想搜索
const readerSuggestions = ref<any[]>([])
const suggestLoading = ref(false)
let searchTimer: ReturnType<typeof setTimeout> | null = null

function onReaderInput() {
  if (searchTimer) clearTimeout(searchTimer)
  const kw = readerNoInput.value.trim()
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
  readerNoInput.value = r.readerNo
  lookupReader()
}

watch(readerNoInput, () => onReaderInput())
onUnmounted(() => { if (searchTimer) clearTimeout(searchTimer) })

// ======== Return state ========
const returnBarcodeInput = ref('')
const returnInfo = ref<any>(null)
const returnLoading = ref(false)
const returnResult = ref<any>(null)

const availableSlots = computed(() => {
  if (!readerInfo.value) return 0
  return readerInfo.value.maxBorrow - readerInfo.value.currentBorrowed - scannedBooks.value.length
})

// ======== Borrow: Lookup Reader ========
async function lookupReader() {
  const no = readerNoInput.value.trim()
  if (!no) return
  readerLoading.value = true
  readerInfo.value = null
  scannedBooks.value = []
  borrowResult.value = null
  try {
    readerInfo.value = await checkReader(no)
  } catch (e: any) {
    alert(e.message || '未找到读者')
  } finally {
    readerLoading.value = false
  }
}

// ======== Borrow: Scan Barcode ========
async function addBook() {
  const bc = barcodeInput.value.trim()
  if (!bc) return
  if (scannedBooks.value.some(b => b.barcode === bc)) {
    alert('该书已扫描')
    return
  }
  if (scannedBooks.value.length >= (readerInfo.value?.maxBorrow || 5) - (readerInfo.value?.currentBorrowed || 0)) {
    alert('已无可用借阅名额')
    return
  }
  try {
    const book = await checkBarcode(bc)
    scannedBooks.value.push(book)
    barcodeInput.value = ''
  } catch (e: any) {
    alert(e.message || '图书不可借')
  }
}

function removeBook(barcode: string) {
  scannedBooks.value = scannedBooks.value.filter(b => b.barcode !== barcode)
}

// ======== Borrow: Confirm ========
async function confirmBorrow() {
  if (!readerInfo.value || scannedBooks.value.length === 0) return
  borrowLoading.value = true
  borrowResult.value = null
  try {
    const result = await borrowBooks(
      readerInfo.value.readerNo,
      scannedBooks.value.map(b => b.barcode)
    )
    borrowResult.value = result
    scannedBooks.value = []
    readerInfo.value = await checkReader(readerInfo.value.readerNo)
  } catch (e: any) {
    alert(e.message || '借书失败')
  } finally {
    borrowLoading.value = false
  }
}

// ======== Return: Find ========
async function lookupReturn() {
  const bc = returnBarcodeInput.value.trim()
  if (!bc) return
  returnLoading.value = true
  returnInfo.value = null
  returnResult.value = null
  try {
    returnInfo.value = await findReturn(bc)
  } catch (e: any) {
    alert(e.message || '未找到借阅记录')
  } finally {
    returnLoading.value = false
  }
}

// ======== Return: Confirm ========
async function confirmReturn() {
  if (!returnInfo.value) return
  returnLoading.value = true
  try {
    const result = await returnBooks([returnInfo.value.barcode])
    returnResult.value = result
    returnInfo.value = null
    returnBarcodeInput.value = ''
  } catch (e: any) {
    alert(e.message || '还书失败')
  } finally {
    returnLoading.value = false
  }
}
</script>

<template>
  <div class="admin-borrow-return">
    <div class="abr-content">
      <!-- ============ BORROW PANEL ============ -->
      <div class="abr-panel" :class="{ 'abr-panel--focus': activeMode === 'borrow' }">
        <div class="abr-panel-header">借书</div>

        <!-- Step 1: Reader Lookup -->
        <div class="abr-section">
          <div class="abr-section-label">步骤 1：输入读者证号</div>
          <div class="abr-row">
            <div class="abr-reader-search">
              <AppSearchBox
                v-model="readerNoInput"
                :suggestions="readerSuggestions"
                :loading="suggestLoading"
                placeholder="扫描或输入读者证号..."
                empty-text="未找到相关读者"
                button-text="查询"
                :suggest-label="(r: any) => r.realName"
                :suggest-sub="(r: any) => r.readerNo + (r.phone ? ' · ' + r.phone : '')"
                @select="selectReaderSuggestion"
                @search="lookupReader"
              />
            </div>
          </div>

          <!-- Reader Info Card -->
          <div v-if="readerInfo" class="abr-reader-card">
            <div class="abr-reader-avatar">{{ (readerInfo.realName || '?').charAt(0).toUpperCase() }}</div>
            <div class="abr-reader-details">
              <div class="abr-reader-name">{{ readerInfo.realName }}</div>
              <div class="abr-reader-meta">
                {{ readerInfo.readerNo }} · {{ readerInfo.readerTypeName }} · {{ readerInfo.currentBorrowed }}/{{ readerInfo.maxBorrow }} 本已借
              </div>
              <div v-if="readerInfo.overdueCount > 0" class="abr-reader-warning">
                ⚠ {{ readerInfo.overdueCount }} 本书逾期 — 无法继续借书
              </div>
            </div>
          </div>
        </div>

        <!-- Step 2: Scan Books -->
        <div class="abr-section" v-if="readerInfo && readerInfo.overdueCount === 0">
          <div class="abr-section-label">步骤 2：扫描图书条码</div>
          <div class="abr-row">
            <div class="abr-input-icon">
              <span class="abr-icon">🔍</span>
              <input
                v-model="barcodeInput"
                class="abr-input"
                placeholder="扫描条码..."
                @keyup.enter="addBook"
              />
            </div>
            <button v-perm="'borrow:create'" class="abr-btn abr-btn--primary" :disabled="!barcodeInput.trim()" @click="addBook">+</button>
          </div>

          <!-- Available slots -->
          <div v-if="readerInfo" class="abr-slots">
            <span :class="['abr-slot-count', { 'abr-slot-count--low': availableSlots <= 2 }]">
              剩余 {{ availableSlots }} 个借阅名额
            </span>
          </div>

          <!-- Scanned Books List -->
          <div v-if="scannedBooks.length > 0" class="abr-book-list">
            <div class="abr-book-list-header">
              <span class="abr-book-col abr-col-barcode">条码号</span>
              <span class="abr-book-col abr-col-title">书名</span>
              <span class="abr-book-col abr-col-status">状态</span>
              <span class="abr-book-col abr-col-action"></span>
            </div>
            <div
              v-for="book in scannedBooks"
              :key="book.barcode"
              class="abr-book-row"
            >
              <span class="abr-book-col abr-col-barcode abr-barcode">{{ book.barcode }}</span>
              <span class="abr-book-col abr-col-title">{{ book.title }}</span>
              <span class="abr-book-col abr-col-status"><span class="abr-badge abr-badge--ok">可借</span></span>
              <span class="abr-book-col abr-col-action">
                <button class="abr-remove-btn" @click="removeBook(book.barcode)">✕</button>
              </span>
            </div>
          </div>

          <!-- Confirm Button -->
          <button
            v-perm="'borrow:create'"
            v-if="readerInfo && scannedBooks.length > 0"
            class="abr-confirm-btn"
            :disabled="borrowLoading"
            @click="confirmBorrow"
          >
            <span v-if="borrowLoading" class="abr-spinner" />
            <span v-else>确认借出（{{ scannedBooks.length }} 本）</span>
          </button>

          <!-- Borrow Result -->
          <div v-if="borrowResult" class="abr-result abr-result--success">
            ✅ 成功借出 {{ borrowResult.successCount }} 本
            <div v-if="borrowResult.failCount > 0" class="abr-result--warning" style="margin-top:4px">
              ❌ {{ borrowResult.failCount }} 本失败
            </div>
            <div v-for="r in borrowResult.records" :key="r.barcode" class="abr-result-item">
              <template v-if="r.success">{{ r.title }} — 应还：{{ r.dueDate }}</template>
              <template v-else>❌ {{ r.barcode }} — 失败</template>
            </div>
          </div>
        </div>
      </div>

      <!-- ============ RETURN PANEL ============ -->
      <div class="abr-panel" :class="{ 'abr-panel--focus': activeMode === 'return' }">
        <div class="abr-panel-header">还书</div>

        <!-- Scan Input -->
        <div class="abr-section">
          <div class="abr-row">
            <div class="abr-input-icon abr-input-icon--fill">
              <span class="abr-icon">🔍</span>
              <input
                v-model="returnBarcodeInput"
                class="abr-input"
                placeholder="扫描图书条码还书..."
                @keyup.enter="lookupReturn"
              />
            </div>
            <button v-perm="'borrow:return'" class="abr-btn abr-btn--primary" :disabled="returnLoading || !returnBarcodeInput.trim()" @click="lookupReturn">
              <span v-if="returnLoading" class="abr-spinner" />
              <span v-else>查找</span>
            </button>
          </div>
        </div>

        <!-- Return Book Info -->
        <div v-if="returnInfo" class="abr-return-info">
          <div class="abr-return-info-card">
            <div class="abr-cover-thumb">📖</div>
            <div class="abr-return-details">
              <div class="abr-return-title">{{ returnInfo.title }}</div>
              <div class="abr-return-meta">{{ returnInfo.author }}</div>
              <div class="abr-return-meta">借出：{{ returnInfo.borrowDate }} — 应还：{{ returnInfo.dueDate }}</div>
              <div class="abr-return-meta abr-return-reader">借阅人：{{ returnInfo.readerName }}（{{ returnInfo.readerNo }}）</div>
            </div>
          </div>

          <!-- Overdue Warning -->
          <div v-if="returnInfo.isOverdue" class="abr-overdue-warning">
            <div class="abr-overdue-icon">⚠️</div>
            <div class="abr-overdue-text">
              <div class="abr-overdue-title">逾期 {{ returnInfo.overdueDays }} 天</div>
              <div class="abr-overdue-fine">罚款金额：¥{{ returnInfo.fineAmount }}</div>
            </div>
          </div>

          <!-- Confirm Return -->
          <button
            v-perm="'borrow:return'"
            class="abr-confirm-btn abr-confirm-btn--return"
            :disabled="returnLoading"
            @click="confirmReturn"
          >
            <span v-if="returnLoading" class="abr-spinner" />
            <span v-else>确认还书</span>
          </button>
        </div>

        <!-- Return Result -->
        <div v-if="returnResult && returnResult.records" class="abr-result" :class="returnResult.records[0]?.overdueDays > 0 ? 'abr-result--warning' : 'abr-result--success'">
          <template v-for="rec in returnResult.records" :key="rec.barcode">
            <template v-if="rec.overdueDays > 0">
              ⚠️ "{{ rec.title }}" 已还，逾期 {{ rec.overdueDays }} 天 — 欠款 ¥{{ rec.fineAmount }}
            </template>
            <template v-else>
              ✅ 成功归还 "{{ rec.title }}"
            </template>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin-borrow-return { flex: 1; display: flex; flex-direction: column; padding: 28px 32px; gap: 24px; background: var(--bg-page, #ECEEF2); min-width: 0; }
.abr-header { display: flex; flex-direction: column; gap: 16px; }
.abr-title { font-family: var(--font-sans, Inter); font-size: 24px; font-weight: 700; color: var(--text-primary, #1A1F36); }
.abr-content { display: flex; gap: 20px; flex: 1; }
.abr-panel { flex: 1; min-width: 0; background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius, 16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; padding: 24px; display: flex; flex-direction: column; gap: 20px; align-self: flex-start; transition: border-color 0.2s, box-shadow 0.2s; }
.abr-panel--focus { border-color: var(--accent, #6366F1); box-shadow: 0 0 0 3px var(--accent-light, #E0E7FF); }
.abr-panel-header { font-family: var(--font-sans, Inter); font-size: 16px; font-weight: 600; color: var(--text-primary, #1A1F36); }
.abr-section { display: flex; flex-direction: column; gap: 12px; }
.abr-section-label { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 600; color: var(--text-primary, #1A1F36); }
.abr-row { display: flex; gap: 10px; align-items: center; }
.abr-reader-search { width: 340px; max-width: 100%; }
.abr-input-icon { display: flex; align-items: center; gap: 8px; background: var(--bg-secondary, #F3F5FA); border: 1.5px solid var(--border, #E0E4EE); border-radius: var(--input-radius, 12px); padding: 10px 14px; width: 240px; transition: border-color 0.2s; }
.abr-input-icon:focus-within { border-color: var(--accent, #6366F1); background: var(--bg-primary, #FFF); }
.abr-input-icon--fill { flex: 1; width: auto; }
.abr-icon { font-size: 14px; line-height: 1; flex-shrink: 0; }
.abr-input { flex: 1; border: none; background: transparent; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-primary, #1A1F36); outline: none; }
.abr-input::placeholder { color: var(--text-muted, #8A93A6); }
.abr-btn { padding: 10px 20px; border-radius: var(--button-radius,999px); font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 600; border: none; cursor: pointer; transition: opacity 0.15s; white-space: nowrap; line-height: 1; display: inline-flex; align-items: center; gap: 6px; }
.abr-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.abr-btn--primary { background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); }
.abr-btn--primary:hover:not(:disabled) { opacity: 0.85; }
.abr-reader-card { display: flex; gap: 14px; padding: 14px; background: var(--bg-secondary, #F3F5FA); border-radius: 10px; align-items: center; }
.abr-reader-avatar { width: 40px; height: 40px; border-radius: 999px; background: var(--accent-light, #E0E7FF); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; color: var(--accent, #6366F1); flex-shrink: 0; }
.abr-reader-details { display: flex; flex-direction: column; gap: 2px; }
.abr-reader-name { font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; color: var(--text-primary, #1A1F36); }
.abr-reader-meta { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-muted, #8A93A6); }
.abr-reader-warning { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--danger, #F87171); margin-top: 2px; }
.abr-slots { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-muted, #8A93A6); }
.abr-slot-count--low { color: var(--warning, #FBBF24); font-weight: 600; }
.abr-book-list { border: 1px solid var(--border, #E0E4EE); border-radius: 10px; overflow: hidden; }
.abr-book-list-header { display: flex; padding: 8px 14px; background: var(--bg-secondary, #F3F5FA); border-bottom: 1px solid var(--border, #E0E4EE); }
.abr-book-list-header .abr-book-col { font-family: var(--font-sans, Inter); font-size: 11px; font-weight: 700; color: var(--text-muted, #8A93A6); }
.abr-book-row { display: flex; padding: 10px 14px; border-bottom: 1px solid var(--border, #E0E4EE); align-items: center; }
.abr-book-row:last-child { border-bottom: none; }
.abr-book-col { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-primary, #1A1F36); }
.abr-col-barcode { width: 140px; flex-shrink: 0; }
.abr-col-title { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; padding: 0 8px; }
.abr-col-status { width: 80px; flex-shrink: 0; }
.abr-col-action { width: 30px; flex-shrink: 0; text-align: right; }
.abr-barcode { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 11px; }
.abr-badge { display: inline-block; font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 4px; }
.abr-badge--ok { background: rgba(52, 211, 153, 0.12); color: var(--success, #34D399); }
.abr-remove-btn { background: none; border: none; cursor: pointer; font-size: 13px; color: var(--danger, #F87171); padding: 2px; line-height: 1; }
.abr-remove-btn:hover { opacity: 0.7; }
.abr-confirm-btn { display: flex; align-items: center; justify-content: center; gap: 8px; width: 100%; padding: 12px 28px; border-radius: var(--button-radius,999px); background: var(--accent, #6366F1); color: var(--text-inverse, #FFF); font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; border: none; cursor: pointer; transition: opacity 0.15s; line-height: 1; }
.abr-confirm-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.abr-confirm-btn:hover:not(:disabled) { opacity: 0.85; }
.abr-confirm-btn--return { background: var(--success, #34D399); }
.abr-result { padding: 12px 16px; border-radius: 10px; font-family: var(--font-sans, Inter); font-size: 13px; display: flex; flex-direction: column; gap: 4px; }
.abr-result--success { background: rgba(52, 211, 153, 0.08); color: var(--success, #34D399); border: 1px solid rgba(52, 211, 153, 0.3); }
.abr-result--warning { background: rgba(248, 113, 113, 0.08); color: var(--danger, #F87171); border: 1px solid rgba(248, 113, 113, 0.3); }
.abr-result-item { font-size: 12px; padding-left: 20px; }
.abr-return-info { display: flex; flex-direction: column; gap: 16px; }
.abr-return-info-card { display: flex; gap: 14px; padding: 16px; background: var(--bg-secondary, #F3F5FA); border-radius: 10px; }
.abr-cover-thumb { width: 40px; height: 56px; border-radius: 6px; background: var(--accent-light, #E0E7FF); display: flex; align-items: center; justify-content: center; font-size: 18px; flex-shrink: 0; }
.abr-return-details { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.abr-return-title { font-family: var(--font-sans, Inter); font-size: 14px; font-weight: 600; color: var(--text-primary, #1A1F36); }
.abr-return-meta { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-muted, #8A93A6); }
.abr-return-reader { color: var(--text-secondary, #5A6478); }
.abr-overdue-warning { display: flex; gap: 10px; padding: 12px 16px; background: rgba(248, 113, 113, 0.08); border: 1px solid var(--danger, #F87171); border-radius: 10px; align-items: flex-start; }
.abr-overdue-icon { font-size: 16px; line-height: 1.3; flex-shrink: 0; }
.abr-overdue-text { display: flex; flex-direction: column; gap: 2px; }
.abr-overdue-title { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 600; color: var(--danger, #F87171); }
.abr-overdue-fine { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--danger, #F87171); }
.abr-spinner { width: 16px; height: 16px; border: 2px solid currentColor; border-top-color: transparent; border-radius: 50%; animation: abr-spin 0.6s linear infinite; }
@keyframes abr-spin { to { transform: rotate(360deg); } }</style>
