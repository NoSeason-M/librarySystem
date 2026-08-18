<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listAnnouncements, createAnnouncement, updateAnnouncement, deleteAnnouncement, publishAnnouncement } from '../api/system'

const router = useRouter()

function goBack() { router.push('/admin/settings') }

const announcements = ref<any[]>([])
const total = ref(0)
const currentPage = ref(1)
const totalPages = ref(1)
const loading = ref(false)
const showModal = ref(false)
const modalMode = ref<'create'|'edit'>('create')
const editId = ref(0)
const form = ref({ content: '', type: 'general', targetRoles: 'all', topFlag: 0, status: 0 })
const saving = ref(false)
const formError = ref('')

async function loadList() {
  loading.value = true
  try { const r = await listAnnouncements(currentPage.value, 10); announcements.value = r.records; total.value = r.total; totalPages.value = r.pages || 1 }
  catch { announcements.value = [] } finally { loading.value = false }
}
function openCreate() { modalMode.value = 'create'; editId.value = 0; form.value = { content: '', type: 'general', targetRoles: 'all', topFlag: 0, status: 0 }; formError.value = ''; showModal.value = true }
function openEdit(a: any) { modalMode.value = 'edit'; editId.value = a.id; form.value = { content: a.content, type: a.type, targetRoles: a.targetRoles, topFlag: a.topFlag || 0, status: a.status }; formError.value = ''; showModal.value = true }
async function submitForm() {
  if (!form.value.content.trim()) { formError.value = '公告内容不能为空'; return }
  saving.value = true; formError.value = ''
  try { if (modalMode.value === 'create') await createAnnouncement(form.value); else await updateAnnouncement(editId.value, form.value); showModal.value = false; loadList() }
  catch (err: any) { formError.value = err.message } finally { saving.value = false }
}
async function handleDelete(id: number) { if (!confirm('确认删除此公告？')) return; try { await deleteAnnouncement(id); loadList() } catch { alert('删除失败') } }
async function publishItem(a: any) { try { await publishAnnouncement(a.id); loadList() } catch { alert('发布失败') } }

function getStatusLabel(s: number) { return s === 1 ? '已发布' : s === 0 ? '草稿' : '已归档' }
function getStatusColor(s: number) { return s === 1 ? 'var(--success,#34D399)' : s === 0 ? 'var(--text-muted,#8A93A6)' : 'var(--danger,#F87171)' }
function getTargetLabel(t: string) {
  const map: Record<string, string> = {
    all: '全部', reader: '仅读者', librarian: '仅图书管理员', cataloger: '仅采编员', admin: '仅管理员',
  }
  return map[t] || t
}

onMounted(() => { loadList() })
</script>

<template>
  <div class="settings-page">
    <main class="main">
      <header class="header">
        <div class="header-left"><button class="btn-back" @click="goBack">&#8592;</button></div>
        <button class="btn-primary" @click="openCreate">+ 创建</button>
      </header>
      <div class="table">
        <div class="table-head"><span class="th" style="width:220px">内容</span><span class="th" style="width:80px">范围</span><span class="th" style="width:90px">状态</span><span class="th" style="width:150px">发布时间</span><span class="th-spacer"></span><span class="th th--right" style="width:140px">操作</span></div>
        <div v-if="loading" class="table-empty">加载中...</div>
        <div v-if="!loading && announcements.length === 0" class="table-empty">暂无公告</div>
        <div v-for="a in announcements" :key="a.id" class="table-row">
          <span class="td td--title" style="width:220px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">{{ a.content }}</span>
          <span class="td td--secondary" style="width:80px">{{ getTargetLabel(a.targetRoles) }}</span>
          <div class="td" style="width:90px"><span class="status-badge" :style="{background:getStatusColor(a.status)}">{{ getStatusLabel(a.status) }}</span></div>
          <span class="td td--muted" style="width:150px;font-size:11px">{{ a.publishTime || '-' }}</span>
          <div class="td-spacer"></div>
          <div class="td td--actions" style="width:140px">
            <button v-if="a.status === 0" class="btn-sm btn-sm--edit" @click="publishItem(a)">发布</button>
            <button class="btn-sm btn-sm--edit" @click="openEdit(a)">编辑</button>
            <button class="btn-sm btn-sm--del" @click="handleDelete(a.id)">删除</button>
          </div>
        </div>
      </div>

      <!-- Create/Edit Modal -->
      <div v-if="showModal" class="modal-overlay" @click.self="showModal = false">
        <div class="modal">
          <div class="modal__header">
            <h2 class="modal__title">{{ modalMode === 'create' ? '创建公告' : '编辑公告' }}</h2>
            <button class="modal__close" @click="showModal = false">✕</button>
          </div>
          <div v-if="formError" class="modal__error">{{ formError }}</div>
          <div class="modal__body">
            <div class="field"><label class="field-label">内容 *</label><div class="input-box"><textarea v-model="form.content" class="input-textarea" placeholder="公告内容" rows="5"></textarea></div></div>
            <div class="field"><label class="field-label">发布范围</label><div class="input-box select-box"><select v-model="form.targetRoles"><option value="all">全部</option><option value="reader">仅读者</option><option value="librarian">仅图书管理员</option><option value="cataloger">仅采编员</option><option value="admin">仅管理员</option></select><span class="select-arrow">▼</span></div></div>
          </div>
          <div class="modal__footer">
            <button class="btn-cancel" @click="showModal = false">取消</button>
            <button class="btn-primary" :disabled="saving" @click="submitForm">
              <span v-if="saving" class="spinner"></span><span v-else>{{ modalMode === 'create' ? '创建' : '保存' }}</span>
            </button>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.settings-page { flex: 1; display: flex; flex-direction: column; }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 12px; }
.btn-back { width: 36px; height: 36px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); border: 1px solid var(--border,#E0E4EE); cursor: pointer; font-size: 16px; display: flex; align-items: center; justify-content: center; color: var(--text-secondary,#5A6478); }
.header__title { font-family: var(--font-sans,Inter); font-size: 24px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; }
.btn-primary { display: flex; align-items: center; gap: 8px; padding: 10px 20px; border-radius: var(--button-radius,999px); background: var(--accent,#6366F1); color: #FFF; font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 600; border: none; cursor: pointer; }
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 2px; overflow: hidden; }
.table-head { display: flex; align-items: center; padding: 14px 20px; background: var(--bg-secondary,#F3F5FA); }
.th { font-family: var(--font-sans,Inter); font-size: 12px; font-weight: 600; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.th--right { text-align: right; }
.th-spacer { flex: 1; }
.table-row { display: flex; align-items: center; padding: 12px 20px; min-height: 48px; border-top: 0.5px solid var(--border,#E0E4EE); }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.td { flex-shrink: 0; font-family: var(--font-sans,Inter); font-size: 12px; display: flex; align-items: center; }
.td--title { font-weight: 500; color: var(--text-primary,#1A1F36); }
.td--secondary { color: var(--text-secondary,#5A6478); }
.td--muted { color: var(--text-muted,#8A93A6); }
.td-spacer { flex: 1; }
.td--actions { display: flex; gap: 6px; justify-content: flex-end; }
.status-badge { padding: 3px 10px; border-radius: 999px; font-size: 11px; font-weight: 500; color: #FFF; }
.btn-sm { padding: 5px 10px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 10px; font-weight: 500; }
.btn-sm--edit { background: var(--accent-light,#E0E7FF); color: var(--accent,#6366F1); }
.btn-sm--del { background: rgba(248,113,113,0.1); color: var(--danger,#F87171); }

/* Modal */
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 560px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); display: flex; flex-direction: column; max-height: 90vh; overflow-y: auto; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-family: var(--font-sans,Inter); font-size: 20px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary,#F3F5FA); border: none; font-size: 14px; color: var(--text-muted,#8A93A6); cursor: pointer; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.modal__close:hover { background: var(--border,#E0E4EE); }
.modal__error { margin: 12px 28px 0; padding: 10px 14px; border-radius: 10px; background: rgba(248,113,113,0.1); color: var(--danger,#F87171); font-size: 13px; }
.modal__body { padding: 24px 28px; display: flex; flex-direction: column; gap: 16px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field-label { font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.input-box { width: 100%; padding: 10px 14px; border-radius: var(--input-radius,12px); background: var(--bg-secondary,#F3F5FA); border: 1.5px solid var(--border,#E0E4EE); }
.input-box:focus-within { border-color: var(--accent,#6366F1); border-width: 2px; }
.input-box input, .input-box select, .input-textarea { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.input-textarea { resize: vertical; min-height: 80px; padding: 0; }
.select-box { position: relative; padding: 0; }
.select-box select { padding: 10px 14px; cursor: pointer; appearance: none; -webkit-appearance: none; }
.select-arrow { position: absolute; right: 14px; top: 50%; transform: translateY(-50%); font-size: 10px; color: var(--text-muted,#8A93A6); pointer-events: none; }
.form-row-2 { display: flex; gap: 12px; }
.checkbox-label { display: flex; align-items: center; gap: 8px; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); cursor: pointer; }
.checkbox-label input[type="checkbox"] { accent-color: var(--accent,#6366F1); width: 16px; height: 16px; }
.btn-cancel { padding: 10px 24px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); color: var(--text-secondary,#5A6478); font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 500; border: 1.5px solid var(--border,#E0E4EE); cursor: pointer; }
.btn-cancel:hover { background: var(--bg-secondary,#F3F5FA); }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.spinner { width: 16px; height: 16px; border: 2px solid var(--text-inverse,#FFF); border-top-color: transparent; border-radius: 50%; animation: spin 0.6s linear infinite; display: inline-block; }
@keyframes spin { to { transform: rotate(360deg); } }</style>
