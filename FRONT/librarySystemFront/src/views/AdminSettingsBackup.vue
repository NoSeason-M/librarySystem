<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { listBackups, createBackup } from '../api/system'

const router = useRouter()

function goBack() { router.push('/admin/settings') }

const backups = ref<any[]>([])
const loading = ref(false)
const creating = ref(false)
const msg = ref('')

async function loadBackups() {
  loading.value = true
  try { backups.value = await listBackups() } catch { backups.value = [] } finally { loading.value = false }
}
async function handleCreate() {
  creating.value = true; msg.value = ''
  try {
    const r = await createBackup()
    msg.value = '备份已创建: ' + r.fileName + ' (' + r.fileSizeDisplay + ')'
    loadBackups()
  } catch (err: any) { msg.value = err.message || '备份失败' } finally { creating.value = false }
}

onMounted(() => { loadBackups() })
</script>

<template>
  <div class="settings-page">
    <main class="main">
      <header class="header">
        <div class="header-left"><button class="btn-back" @click="goBack">&#8592;</button></div>
      </header>
      <div class="backup-actions">
        <button class="btn-primary" :disabled="creating" @click="handleCreate">
          <span v-if="creating" class="spinner"></span><span v-else>立即备份</span>
        </button>
        <div v-if="msg" :class="['backup-msg', { 'backup-msg--err': msg.includes('fail') }]">{{ msg }}</div>
      </div>
      <div class="table">
        <div class="table-head"><span class="th" style="width:200px">文件名</span><span class="th" style="width:100px">大小</span><span class="th" style="width:100px">类型</span><span class="th" style="width:100px">状态</span><span class="th" style="width:160px">创建时间</span><span class="th-spacer"></span><span class="th th--right" style="width:120px">操作</span></div>
        <div v-if="loading" class="table-empty">加载中...</div>
        <div v-if="!loading && backups.length === 0" class="table-empty">暂无备份</div>
        <div v-for="b in backups" :key="b.id" class="table-row">
          <span class="td td--mono td--title" style="width:200px">{{ b.fileName }}</span>
          <span class="td td--mono" style="width:100px">{{ b.fileSizeDisplay }}</span>
          <span class="td td--secondary" style="width:100px">{{ b.backupType }}</span>
          <div class="td" style="width:100px"><span class="status-badge" :style="{background: b.backupStatus === 1 ? 'var(--success,#34D399)' : 'var(--warning,#FBBF24)'}">{{ b.backupStatus === 1 ? '成功' : '进行中' }}</span></div>
          <span class="td td--muted" style="width:160px;font-size:11px">{{ b.createTime ? b.createTime.slice(0,19) : '-' }}</span>
          <div class="td-spacer"></div>
          <div class="td td--actions" style="width:120px"><button class="btn-sm btn-sm--edit">下载</button></div>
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
.btn-primary { display: flex; align-items: center; gap: 8px; padding: 10px 24px; border-radius: var(--button-radius,999px); background: var(--accent,#6366F1); color: #FFF; border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 600; }
.btn-primary:disabled { opacity: 0.6; }
.backup-actions { display: flex; align-items: center; gap: 16px; }
.backup-msg { padding: 10px 14px; border-radius: 10px; background: rgba(52,211,153,0.1); color: var(--success,#34D399); font-size: 13px; border: 1px solid var(--success,#34D399); }
.table { background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius,16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; display: flex; flex-direction: column; gap: 2px; overflow: hidden; }
.table-head { display: flex; padding: 14px 20px; background: var(--bg-secondary,#F3F5FA); }
.th { font-family: var(--font-sans,Inter); font-size: 12px; font-weight: 600; color: var(--text-muted,#8A93A6); flex-shrink: 0; }
.th--right { text-align: right; }
.th-spacer { flex: 1; }
.table-row { display: flex; padding: 12px 20px; border-top: 0.5px solid var(--border,#E0E4EE); align-items: center; }
.table-empty { padding: 40px; text-align: center; color: var(--text-muted,#8A93A6); font-size: 13px; }
.td { flex-shrink: 0; font-family: var(--font-sans,Inter); font-size: 12px; display: flex; align-items: center; }
.td--title { font-weight: 500; color: var(--text-primary,#1A1F36); }
.td--secondary { color: var(--text-secondary,#5A6478); }
.td--mono { font-family: var(--font-mono,'Geist Mono',monospace); }
.td--muted { color: var(--text-muted,#8A93A6); }
.td-spacer { flex: 1; }
.td--actions { display: flex; gap: 6px; justify-content: flex-end; }
.status-badge { padding: 3px 10px; border-radius: 999px; font-size: 11px; font-weight: 500; color: #FFF; }
.btn-sm { padding: 5px 10px; border-radius: var(--button-radius,999px); border: none; cursor: pointer; font-family: var(--font-sans,Inter); font-size: 10px; font-weight: 500; }
.btn-sm--edit { background: var(--accent-light,#E0E7FF); color: var(--accent,#6366F1); }
.spinner { width: 16px; height: 16px; border: 2px solid var(--text-inverse,#FFF); border-top-color: transparent; border-radius: 50%; animation: spin 0.6s linear infinite; }</style>
