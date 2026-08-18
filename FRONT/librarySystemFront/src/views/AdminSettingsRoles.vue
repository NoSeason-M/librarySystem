<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listRoles, createRole, updateRole, deleteRole, listMenus } from '../api/system'

const router = useRouter()
function goBack() { router.push('/admin/settings') }

const roles = ref<any[]>([])
const menus = ref<any[]>([])
const loading = ref(false)
const showModal = ref(false)
const modalMode = ref<'create' | 'edit'>('create')
const editId = ref(0)
const form = ref({ name: '', code: '', description: '', menuIds: [] as number[] })
const saving = ref(false)
const formError = ref('')

async function loadRoles() {
  loading.value = true
  try { roles.value = await listRoles() } catch { roles.value = [] } finally { loading.value = false }
}
async function loadMenus() {
  try { menus.value = await listMenus() } catch { menus.value = [] }
}

function openCreate() {
  modalMode.value = 'create'; editId.value = 0
  form.value = { name: '', code: '', description: '', menuIds: [] }; formError.value = ''; showModal.value = true
}
function openEdit(r: any) {
  modalMode.value = 'edit'; editId.value = r.id
  form.value = { name: r.name, code: r.code, description: r.description || '', menuIds: (r.menuIds || []).map(Number) }
  formError.value = ''; showModal.value = true
}
async function submitForm() {
  if (!form.value.name.trim() || !form.value.code.trim()) { formError.value = '名称和编码不能为空'; return }
  saving.value = true; formError.value = ''
  try {
    if (modalMode.value === 'create') await createRole(form.value)
    else await updateRole(editId.value, form.value)
    showModal.value = false; loadRoles()
  } catch (err: any) { formError.value = err.message } finally { saving.value = false }
}
async function handleDelete(id: number) {
  if (!confirm('确认删除此角色？')) return
  try { await deleteRole(id); loadRoles() } catch { alert('删除失败') }
}

/** 递归收集一个菜单节点及其全部子孙的 id */
function collectIds(node: any): number[] {
  let ids = [node.id]
  for (const c of node.children || []) ids = ids.concat(collectIds(c))
  return ids
}

/** 从全部菜单树中按 id 找到节点 */
function findNode(items: any[], id: number): any | null {
  for (const m of items) {
    if (m.id === id) return m
    const found = findNode(m.children || [], id)
    if (found) return found
  }
  return null
}

/** 级联勾选：勾选/取消父级时同步其全部子孙，保证模块级"取消勾选"能清空整棵子树 */
function toggleMenu(mid: number) {
  const node = findNode(menus.value, mid)
  const ids = node ? collectIds(node) : [mid]
  const allChecked = ids.every((id) => form.value.menuIds.includes(id))
  if (allChecked) {
    form.value.menuIds = form.value.menuIds.filter((id) => !ids.includes(id))
  } else {
    form.value.menuIds = Array.from(new Set([...form.value.menuIds, ...ids]))
  }
}

function getAllMenuIds(items: any[]): number[] {
  let ids: number[] = []
  for (const m of items) { ids.push(m.id); if (m.children) ids = ids.concat(getAllMenuIds(m.children)) }
  return ids
}

function selectAll() { form.value.menuIds = getAllMenuIds(menus.value) }
function deselectAll() { form.value.menuIds = [] }

onMounted(() => { loadRoles(); loadMenus() })
</script>

<template>
  <div class="settings-page">
    <main class="main">
      <header class="header"><div class="header-left"><button class="btn-back" @click="goBack">←</button></div><button v-perm="'system:role:create'" class="btn-primary" @click="openCreate">+ 创建角色</button></header>
      <div class="table">
        <div class="table-head"><span class="th" style="width:80px">ID</span><span class="th" style="width:150px">名称</span><span class="th" style="width:180px">编码</span><span class="th" style="width:220px">描述</span><span class="th" style="width:60px">排序</span><span class="th-spacer"></span><span class="th th--right" style="width:120px">操作</span></div>
        <div v-if="loading" class="table-empty">加载中...</div>
        <div v-if="!loading && roles.length === 0" class="table-empty">暂无角色</div>
        <div v-for="r in roles" :key="r.id" class="table-row">
          <span class="td td--mono td--muted" style="width:80px">{{ r.id }}</span>
          <span class="td td--title" style="width:150px">{{ r.name }}</span>
          <span class="td td--mono" style="width:180px">{{ r.code }}</span>
          <span class="td td--secondary" style="width:220px">{{ r.description || '—' }}</span>
          <span class="td td--secondary" style="width:60px">{{ r.sort }}</span>
          <div class="td-spacer"></div>
          <div class="td td--actions" style="width:120px">
            <button v-perm="'system:role:edit'" class="btn-sm btn-sm--edit" @click="openEdit(r)">编辑</button>
            <button v-perm="'system:role:delete'" class="btn-sm btn-sm--del" @click="handleDelete(r.id)" v-if="r.code !== 'ROLE_ADMIN'">删除</button>
          </div>
        </div>
      </div>
    </main>

    <div v-if="showModal" class="modal-overlay" @click.self="showModal = false">
      <div class="modal modal--lg">
        <div class="modal__header"><h2 class="modal__title">{{ modalMode === 'create' ? '创建角色' : '编辑角色' }}</h2><button class="modal__close" @click="showModal = false">✕</button></div>
        <div v-if="formError" class="modal__error">{{ formError }}</div>
        <div class="modal__body">
          <div class="form-row-2">
            <div class="field"><label class="field-label">名称 *</label><div class="input-box"><input v-model="form.name" type="text" placeholder="例如: 阅览室管理员" /></div></div>
            <div class="field"><label class="field-label">编码 *</label><div class="input-box"><input v-model="form.code" type="text" placeholder="例如: ROLE_READING_ROOM" /></div></div>
          </div>
          <div class="field"><label class="field-label">描述</label><div class="input-box"><input v-model="form.description" type="text" placeholder="角色描述" /></div></div>
          <div class="field"><label class="field-label">权限 <span style="font-size:11px;color:var(--text-muted,#8A93A6);font-weight:400">（选择菜单和按钮）</span></label>
            <div class="permission-actions"><button class="btn-link" @click="selectAll">全选</button><button class="btn-link" @click="deselectAll">取消全选</button></div>
            <div class="menu-tree">
              <div v-for="m in menus" :key="m.id" class="menu-node menu-node--root">
                <label class="menu-checkbox menu-checkbox--group"><input type="checkbox" :checked="form.menuIds.includes(m.id)" @change="toggleMenu(m.id)" /><span class="menu-checkbox__name">{{ m.name }}</span><span v-if="m.permission" class="menu-checkbox__perm">{{ m.permission }}</span></label>
                <div v-if="m.children && m.children.length" class="menu-children">
                  <div v-for="c in m.children" :key="c.id" class="menu-node">
                    <label class="menu-checkbox"><input type="checkbox" :checked="form.menuIds.includes(c.id)" @change="toggleMenu(c.id)" /><span class="menu-checkbox__name menu-checkbox__name--l1">{{ c.name }}</span><span v-if="c.permission" class="menu-checkbox__perm">{{ c.permission }}</span></label>
                    <div v-if="c.children && c.children.length" class="menu-children">
                      <div v-for="b in c.children" :key="b.id" class="menu-node">
                        <label class="menu-checkbox"><input type="checkbox" :checked="form.menuIds.includes(b.id)" @change="toggleMenu(b.id)" /><span class="menu-checkbox__name menu-checkbox__name--l2">{{ b.name }}</span><span v-if="b.permission" class="menu-checkbox__perm">{{ b.permission }}</span></label>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="modal__footer"><button class="btn-cancel" @click="showModal = false">取消</button><button v-perm="['system:role:create','system:role:edit']" class="btn-primary" :disabled="saving" @click="submitForm"><span v-if="saving" class="spinner"></span><span v-else>保存</span></button></div>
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
.btn-back:hover { background: var(--bg-secondary,#F3F5FA); }
.header__title { font-family: var(--font-sans,Inter); font-size: 24px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; }
.btn-primary { display: flex; align-items: center; gap: 8px; padding: 10px 20px; border-radius: var(--button-radius,999px); background: var(--accent,#6366F1); color: var(--text-inverse,#FFF); font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 600; border: none; cursor: pointer; }
.btn-primary:hover { opacity: 0.9; }
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-cancel { padding: 10px 24px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); color: var(--text-secondary,#5A6478); font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 500; border: 1.5px solid var(--border,#E0E4EE); cursor: pointer; }
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 2px; overflow: hidden; }
.table-head { display: flex; align-items: center; padding: 14px 20px; background: var(--bg-secondary,#F3F5FA); }
.th { font-family: var(--font-sans,Inter); font-size: 12px; font-weight: 600; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.th--right { text-align: right; }
.th-spacer { flex: 1; }
.table-row { display: flex; align-items: center; padding: 12px 20px; min-height: 48px; border-top: 0.5px solid var(--border,#E0E4EE); }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.td { flex-shrink: 0; display: flex; align-items: center; font-family: var(--font-sans,Inter); font-size: 12px; }
.td--title { font-weight: 500; color: var(--text-primary,#1A1F36); }
.td--secondary { color: var(--text-secondary,#5A6478); }
.td--mono { font-family: var(--font-mono,'Geist Mono',monospace); }
.td--muted { color: var(--text-muted,#8A93A6); }
.td-spacer { flex: 1; }
.td--actions { display: flex; gap: 6px; justify-content: flex-end; }
.btn-sm { padding: 5px 10px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 10px; font-weight: 500; }
.btn-sm:hover { opacity: 0.8; }
.btn-sm--edit { background: var(--accent-light,#E0E7FF); color: var(--accent,#6366F1); }
.btn-sm--del { background: rgba(248,113,113,0.1); color: var(--danger,#F87171); }
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.4); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 520px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); display: flex; flex-direction: column; max-height: 90vh; overflow-y: auto; }
.modal--lg { max-width: 640px; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-family: var(--font-sans,Inter); font-size: 20px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary,#F3F5FA); border: none; font-size: 14px; color: var(--text-muted,#8A93A6); cursor: pointer; display: flex; align-items: center; justify-content: center; }
.modal__body { padding: 24px 28px; display: flex; flex-direction: column; gap: 16px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }
.modal__error { margin: 0 28px 0; padding: 10px 14px; border-radius: 10px; background: rgba(248,113,113,0.1); color: var(--danger,#F87171); font-size: 13px; }
.field { display: flex; flex-direction: column; gap: 6px; }
.field-label { font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500; color: var(--text-primary,#1A1F36); }
.input-box { width: 100%; padding: 10px 14px; border-radius: var(--input-radius,12px); background: var(--bg-secondary,#F3F5FA); border: 1.5px solid var(--border,#E0E4EE); }
.input-box:focus-within { border-color: var(--accent,#6366F1); border-width: 2px; }
.input-box input { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.form-row-2 { display: flex; gap: 12px; }
.permission-actions { display: flex; gap: 12px; margin-bottom: 4px; }
.btn-link { background: none; border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 12px; color: var(--accent,#6366F1); padding: 0; }
.btn-link:hover { text-decoration: underline; }
.menu-tree {
  max-height: 380px;
  overflow-y: auto;
  padding: 6px;
  background: var(--bg-secondary,#F3F5FA);
  border: 1px solid var(--border,#E0E4EE);
  border-radius: 12px;
}
.menu-node { display: flex; flex-direction: column; }
.menu-node--root { border-bottom: 1px solid var(--border,#E0E4EE); margin-bottom: 4px; padding-bottom: 2px; }
.menu-node--root:last-child { border-bottom: none; margin-bottom: 0; padding-bottom: 0; }
.menu-checkbox {
  display: grid;
  grid-template-columns: 22px minmax(0, 1fr) 150px;
  align-items: center;
  column-gap: 10px;
  padding: 7px 10px;
  font-size: 13px;
  color: var(--text-secondary,#5A6478);
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.1s;
}
.menu-checkbox:hover { background: var(--accent-light,#E0E7FF); }
.menu-checkbox input[type="checkbox"] { accent-color: var(--accent,#6366F1); width: 14px; height: 14px; margin: 0; }
.menu-checkbox__name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.menu-checkbox__name--l1 { padding-left: 24px; }
.menu-checkbox__name--l2 { padding-left: 48px; }
.menu-checkbox__perm {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-family: var(--font-mono,'Geist Mono',monospace);
  font-size: 10px;
  color: var(--text-muted,#8A93A6);
}
.menu-checkbox--group { font-weight: 600; color: var(--text-primary,#1A1F36); }
.spinner { width: 16px; height: 16px; border: 2px solid var(--text-inverse,#FFF); border-top-color: transparent; border-radius: 50%; animation: spin 0.6s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }</style>
