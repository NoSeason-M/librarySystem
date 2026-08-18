<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listDicts, getDictWithItems, createDictItem, updateDictItem, deleteDictItem } from '../api/system'

const router = useRouter()
function goBack() { router.push('/admin/settings') }

const dicts = ref<any[]>([])
const selectedDict = ref<any>(null)
const items = ref<any[]>([])
const loading = ref(false)
const showItemModal = ref(false)
const editItemId = ref(0)
const itemForm = ref({ itemLabel: '', itemValue: '', sort: 0 })
const itemSaving = ref(false)
const itemError = ref('')

async function loadDicts() {
  loading.value = true
  try { dicts.value = await listDicts() } catch { dicts.value = [] } finally { loading.value = false }
}
async function selectDict(d: any) {
  selectedDict.value = d
  items.value = []
  try { const r = await getDictWithItems(d.dictCode); items.value = r.items || [] } catch { items.value = [] }
}
function openCreateItem() {
  editItemId.value = 0; itemForm.value = { itemLabel: '', itemValue: '', sort: 0 }
  itemError.value = ''; showItemModal.value = true
}
function openEditItem(item: any) {
  editItemId.value = item.id; itemForm.value = { itemLabel: item.itemLabel, itemValue: item.itemValue, sort: item.sort || 0 }
  itemError.value = ''; showItemModal.value = true
}
async function submitItem() {
  if (!itemForm.value.itemLabel.trim() || !itemForm.value.itemValue.trim()) { itemError.value = '标签和值不能为空'; return }
  itemSaving.value = true; itemError.value = ''
  try {
    if (editItemId.value === 0) await createDictItem({ ...itemForm.value, dictCode: selectedDict.value.dictCode })
    else await updateDictItem(editItemId.value, itemForm.value)
    showItemModal.value = false; selectDict(selectedDict.value)
  } catch (err: any) { itemError.value = err.message } finally { itemSaving.value = false }
}
async function handleDeleteItem(id: number) {
  if (!confirm('确认删除此项？')) return
  try { await deleteDictItem(id); selectDict(selectedDict.value) } catch { alert('删除失败') }
}
onMounted(() => { loadDicts() })
</script>

<template>
  <div class="settings-page">
    <main class="main">
      <header class="header"><div class="header-left"><button class="btn-back" @click="goBack">←</button></div></header>
      <div class="dict-layout">
        <div class="dict-list">
          <div v-if="loading" class="table-empty">加载中...</div>
          <div v-for="d in dicts" :key="d.id" :class="['dict-card', { 'dict-card--active': selectedDict?.id === d.id }]" @click="selectDict(d)">
            <span class="dict-name">{{ d.dictName }}</span>
            <span class="dict-code">{{ d.dictCode }}</span>
          </div>
        </div>
        <div class="dict-items">
          <div v-if="!selectedDict" class="table-empty">请从左侧选择一个字典</div>
          <template v-else>
            <div class="dict-header"><h2 class="dict-title">{{ selectedDict.dictName }} <span class="dict-code-inline">({{ selectedDict.dictCode }})</span></h2><button v-perm="'system:dict:create'" class="btn-primary btn-sm--text" @click="openCreateItem">+ 添加项</button></div>
            <div class="table">
              <div class="table-head"><span class="th" style="width:60px">ID</span><span class="th" style="width:140px">标签</span><span class="th" style="width:140px">值</span><span class="th" style="width:60px">排序</span><span class="th" style="width:60px">默认</span><span class="th-spacer"></span><span class="th th--right" style="width:120px">操作</span></div>
              <div v-if="items.length === 0" class="table-empty">暂无数据</div>
              <div v-for="item in items" :key="item.id" class="table-row">
                <span class="td td--mono td--muted" style="width:60px">{{ item.id }}</span>
                <span class="td td--title" style="width:140px">{{ item.itemLabel }}</span>
                <span class="td td--mono" style="width:140px">{{ item.itemValue }}</span>
                <span class="td td--secondary" style="width:60px">{{ item.sort }}</span>
                <span class="td td--secondary" style="width:60px"><span v-if="item.defaultFlag" class="status-badge" style="background:var(--accent,#6366F1);padding:2px 8px;border-radius:999px;font-size:10px;color:#FFF">默认</span></span>
                <div class="td-spacer"></div>
                <div class="td td--actions" style="width:120px"><button v-perm="'system:dict:edit'" class="btn-sm btn-sm--edit" @click="openEditItem(item)">编辑</button><button v-perm="'system:dict:delete'" class="btn-sm btn-sm--del" @click="handleDeleteItem(item.id)">删除</button></div>
              </div>
            </div>
          </template>
        </div>
      </div>
    </main>

    <div v-if="showItemModal" class="modal-overlay" @click.self="showItemModal = false">
      <div class="modal">
        <div class="modal__header"><h2 class="modal__title">{{ editItemId === 0 ? '添加' : '编辑' }}字典项</h2><button class="modal__close" @click="showItemModal = false">✕</button></div>
        <div v-if="itemError" class="modal__error">{{ itemError }}</div>
        <div class="modal__body">
          <div class="form-row-2">
            <div class="field"><label class="field-label">标签 *</label><div class="input-box"><input v-model="itemForm.itemLabel" type="text" placeholder="显示标签" /></div></div>
            <div class="field"><label class="field-label">值 *</label><div class="input-box"><input v-model="itemForm.itemValue" type="text" placeholder="实际值" /></div></div>
          </div>
          <div class="field"><label class="field-label">排序</label><div class="input-box"><input v-model.number="itemForm.sort" type="number" placeholder="0" /></div></div>
        </div>
        <div class="modal__footer"><button class="btn-cancel" @click="showItemModal = false">取消</button><button v-perm="['system:dict:create','system:dict:edit']" class="btn-primary" :disabled="itemSaving" @click="submitItem"><span v-if="itemSaving" class="spinner"></span><span v-else>保存</span></button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.settings-page { display: flex; min-height: 100vh; background: var(--bg-page,#F3F5FA); }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 12px; }
.btn-back { width: 36px; height: 36px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); border: 1px solid var(--border,#E0E4EE); cursor: pointer; font-size: 16px; display: flex; align-items: center; justify-content: center; color: var(--text-secondary,#5A6478); }
.header__title { font-family: var(--font-sans,Inter); font-size: 24px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; }
.btn-primary { padding: 10px 20px; border-radius: var(--button-radius,999px); background: var(--accent,#6366F1); color: #FFF; border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 600; }
.btn-primary:disabled { opacity: 0.6; }
.btn-cancel { padding: 10px 24px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); color: var(--text-secondary,#5A6478); border: 1.5px solid var(--border,#E0E4EE); cursor: pointer; font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 500; }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 2px; overflow: hidden; }
.table-head { display: flex; padding: 14px 20px; background: var(--bg-secondary,#F3F5FA); }
.th { font-family: var(--font-sans,Inter); font-size: 12px; font-weight: 600; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.th--right { text-align: right; }
.th-spacer { flex: 1; }
.table-row { display: flex; padding: 10px 20px; border-top: 0.5px solid var(--border,#E0E4EE); align-items: center; }
.td { flex-shrink: 0; font-family: var(--font-sans,Inter); font-size: 12px; display: flex; align-items: center; }
.td--title { font-weight: 500; color: var(--text-primary,#1A1F36); }
.td--secondary { color: var(--text-secondary,#5A6478); }
.td--mono { font-family: var(--font-mono,'Geist Mono',monospace); }
.td--muted { color: var(--text-muted,#8A93A6); }
.td-spacer { flex: 1; }
.td--actions { display: flex; gap: 6px; justify-content: flex-end; }
.btn-sm { padding: 5px 10px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 10px; font-weight: 500; }
.btn-sm--edit { background: var(--accent-light,#E0E7FF); color: var(--accent,#6366F1); }
.btn-sm--del { background: rgba(248,113,113,0.1); color: var(--danger,#F87171); }
.status-badge { font-weight: 500; white-space: nowrap; }

.dict-layout { display: flex; gap: 24px; flex: 1; }
.dict-list { width: 280px; display: flex; flex-direction: column; gap: 6px; flex-shrink: 0; }
.dict-card { padding: 14px; border-radius: 12px; background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; cursor: pointer; transition: all 0.1s; display: flex; flex-direction: column; gap: 4px; }
.dict-card:hover { border-color: var(--accent,#6366F1); }
.dict-card--active { border-color: var(--accent,#6366F1); background: var(--accent-light,#E0E7FF); }
.dict-name { font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.dict-code { font-family: var(--font-mono,'Geist Mono',monospace); font-size: 11px; color: var(--text-muted,#8A93A6); }
.dict-items { flex: 1; display: flex; flex-direction: column; gap: 16px; }
.dict-header { display: flex; justify-content: space-between; align-items: center; }
.dict-title { font-family: var(--font-sans,Inter); font-size: 16px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.dict-code-inline { font-weight: 400; font-size: 12px; color: var(--text-muted,#8A93A6); }
.btn-sm--text { padding: 6px 14px; font-size: 12px; }
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 500px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); display: flex; flex-direction: column; max-height: 90vh; overflow-y: auto; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-size: 20px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary,#F3F5FA); border: none; font-size: 14px; color: var(--text-muted,#8A93A6); cursor: pointer; }
.modal__error { margin: 12px 28px 0; padding: 10px; border-radius: 10px; background: rgba(248,113,113,0.1); color: var(--danger,#F87171); font-size: 13px; }
.modal__body { padding: 24px 28px; display: flex; flex-direction: column; gap: 16px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }
.field { display: flex; flex-direction: column; gap: 6px; flex: 1; }
.field-label { font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.input-box { width: 100%; padding: 10px 14px; border-radius: 12px; background: var(--bg-secondary,#F3F5FA); border: 1.5px solid var(--border,#E0E4EE); }
.input-box:focus-within { border-color: var(--accent,#6366F1); }
.input-box input { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.form-row-2 { display: flex; gap: 12px; }
.spinner { width: 16px; height: 16px; border: 2px solid var(--text-inverse,#FFF); border-top-color: transparent; border-radius: 50%; animation: spin 0.6s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }</style>
