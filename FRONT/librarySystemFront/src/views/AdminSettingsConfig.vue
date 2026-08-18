<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listConfigs, updateConfig } from '../api/system'

const router = useRouter()
function goBack() { router.push('/admin/settings') }

const configs = ref<any[]>([])
const loading = ref(false)
const editingId = ref(0)
const editValue = ref('')
const saving = ref(false)

async function loadConfigs() {
  loading.value = true
  try { const r = await listConfigs(); configs.value = r.records || [] } catch { configs.value = [] } finally { loading.value = false }
}
function startEdit(c: any) { editingId.value = c.id; editValue.value = c.configValue || '' }
function cancelEdit() { editingId.value = 0; editValue.value = '' }
async function saveEdit(id: number) {
  saving.value = true
  try { await updateConfig(id, { configValue: editValue.value }); editingId.value = 0; loadConfigs() } catch { alert('保存失败') } finally { saving.value = false }
}

const configGroups = [
  { name: '借阅规则', keys: ['borrow.max_books', 'borrow.days', 'borrow.renew_count', 'borrow.renew_days', 'borrow.renew_advance_days'] },
  { name: '罚款规则', keys: ['fine.overdue_rate', 'fine.damage_multiple', 'fine.lost_multiple'] },
  { name: '预约设置', keys: ['reservation.keep_hours'] },
  { name: '定时任务', keys: ['scheduled.reservation.auto-cancel', 'scheduled.fine.auto-generate', 'scheduled.notify.overdue-check'] },
  { name: '读者默认值', keys: ['reader.initial_password', 'reader.card_prefix'] },
  { name: '安全设置', keys: ['security.captcha', 'security.failed_limit'] },
  { name: '系统信息', keys: ['system.name', 'system.icp', 'system.contact_email'] },
]

const configLabels: Record<string, string> = {
  'borrow.max_books': '最大借阅数',
  'borrow.days': '默认借阅天数',
  'borrow.renew_count': '续借次数上限',
  'borrow.renew_days': '续借天数',
  'borrow.renew_advance_days': '续借提前天数（距应还≤N天可续借）',
  'fine.overdue_rate': '逾期费率（元/天）',
  'fine.damage_multiple': '损坏赔偿倍数',
  'fine.lost_multiple': '丢失赔偿倍数',
  'reservation.keep_hours': '预约保留时长（小时）',
  'scheduled.reservation.auto-cancel': '预约超时自动取消（1=是/0=否）',
  'scheduled.fine.auto-generate': '逾期自动生成罚款（1=是/0=否）',
  'scheduled.notify.overdue-check': '每日逾期提醒检查（1=是/0=否）',
  'reader.initial_password': '读者初始密码',
  'reader.card_prefix': '读者证号前缀',
  'security.captcha': '启用验证码（1=是/0=否）',
  'security.failed_limit': '登录失败次数限制',
  'system.name': '系统名称',
  'system.icp': 'ICP 备案号',
  'system.contact_email': '联系邮箱',
}

function getConfig(key: string): any { return configs.value.find(c => c.configKey === key) }
function getConfigLabel(key: string): string { return configLabels[key] || key }
function getGroupConfigs(keys: string[]) { return keys.map(k => getConfig(k)).filter(Boolean) }

onMounted(() => { loadConfigs() })
</script>

<template>
  <div class="settings-page">
    <main class="main">
      <header class="header"><div class="header-left"><button class="btn-back" @click="goBack">←</button></div></header>
      <div v-if="loading" class="table-empty">加载中...</div>
      <div v-for="group in configGroups" :key="group.name" class="config-group">
        <h2 class="group-title">{{ group.name }}</h2>
        <div class="table">
          <div v-for="c in getGroupConfigs(group.keys)" :key="c.id" class="table-row">
            <div class="config-key">{{ getConfigLabel(c.configKey) }}</div>
            <div v-if="editingId !== c.id" class="config-value">{{ c.configValue || '—' }}</div>
            <div v-else class="config-edit-row"><div class="input-box"><input v-model="editValue" type="text" @keyup.enter="saveEdit(c.id)" /></div></div>
            <div class="config-actions">
              <button v-perm="'system:config:edit'" v-if="editingId !== c.id" class="btn-sm btn-sm--edit" @click="startEdit(c)">编辑</button>
              <template v-else>
                <button v-perm="'system:config:edit'" class="btn-sm btn-sm--edit" :disabled="saving" @click="saveEdit(c.id)">保存</button>
                <button class="btn-sm btn-sm--del" @click="cancelEdit">取消</button>
              </template>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.settings-page { display: flex; min-height: 100vh; background: var(--bg-page,#F3F5FA); }
.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 20px; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 12px; }
.btn-back { width: 36px; height: 36px; border-radius: var(--button-radius,999px); background: var(--bg-primary,#FFF); border: 1px solid var(--border,#E0E4EE); cursor: pointer; font-size: 16px; display: flex; align-items: center; justify-content: center; color: var(--text-secondary,#5A6478); }
.header__title { font-family: var(--font-sans,Inter); font-size: 24px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.config-group { display: flex; flex-direction: column; gap: 8px; }
.group-title { font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 600; color: var(--text-primary,#1A1F36); margin: 0; padding: 8px 0 0; }
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; overflow: hidden; }
.table-row { display: flex; align-items: center; padding: 12px 20px; min-height: 48px; border-top: 0.5px solid var(--border,#E0E4EE); }
.config-key { width: 240px; font-family: var(--font-mono,'Geist Mono',monospace); font-size: 11px; color: var(--text-secondary,#5A6478); flex-shrink: 0; }
.config-value { flex: 1; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.config-edit-row { flex: 1; display: flex; }
.config-actions { display: flex; gap: 6px; margin-left: 16px; }
.input-box { width: 100%; padding: 8px 12px; border-radius: 8px; background: var(--bg-secondary,#F3F5FA); border: 1.5px solid var(--accent,#6366F1); }
.input-box input { width: 100%; background: transparent; border: none; outline: none; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); }
.btn-sm { padding: 5px 10px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 10px; font-weight: 500; }
.btn-sm--edit { background: var(--accent-light,#E0E7FF); color: var(--accent,#6366F1); }
.btn-sm--del { background: rgba(248,113,113,0.1); color: var(--danger,#F87171); }</style>
