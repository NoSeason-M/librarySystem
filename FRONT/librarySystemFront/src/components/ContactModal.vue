<script setup lang="ts">
// 联系我们弹窗 —— 登录/注册页左下角 "联系我们" 链接共用。
// 通过 :visible + @close 由父页面控制显隐（v-if 卸载时内部状态自动重置）。
// 联系邮箱动态读取后台公开配置 system.contact_email（管理员端「系统参数 → 系统信息」可改），读取失败时用默认值兜底。
import { ref, onMounted } from 'vue'
import { listPublicConfigs } from '../api/system'

defineProps<{ visible: boolean }>()

const emit = defineEmits<{ close: [] }>()

const FALLBACK_EMAIL = '1538808558@qq.com'
const email = ref(FALLBACK_EMAIL)
const loading = ref(true)
const copied = ref(false)
let copyTimer: ReturnType<typeof setTimeout> | null = null

onMounted(async () => {
  try {
    const list = await listPublicConfigs()
    const item = (list || []).find((c: any) => c.configKey === 'system.contact_email')
    if (item?.configValue) email.value = item.configValue
  } catch {
    /* 读取失败时保留默认邮箱 */
  } finally {
    loading.value = false
  }
})

function copyEmail() {
  const done = () => {
    copied.value = true
    if (copyTimer) clearTimeout(copyTimer)
    copyTimer = setTimeout(() => {
      copied.value = false
    }, 1500)
  }
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(email.value).then(done).catch(() => fallbackCopy())
  } else {
    fallbackCopy()
  }

  function fallbackCopy() {
    const ta = document.createElement('textarea')
    ta.value = email.value
    ta.style.position = 'fixed'
    ta.style.opacity = '0'
    document.body.appendChild(ta)
    ta.select()
    try {
      document.execCommand('copy')
      done()
    } catch {
      /* ignore — clipboard unavailable */
    }
    document.body.removeChild(ta)
  }
}

function onClose() {
  emit('close')
}
</script>

<template>
  <div v-if="visible" class="modal-overlay" @click.self="onClose">
    <div class="modal">
      <div class="modal__header">
        <h2 class="modal__title">联系我们</h2>
        <button class="modal__close" @click="onClose">✕</button>
      </div>
      <div class="modal__body">
        <div class="contact-icon">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path>
            <polyline points="22,6 12,13 2,6"></polyline>
          </svg>
        </div>
        <p class="modal__desc">如需帮助或咨询，请通过以下邮箱联系我们：</p>
        <div class="contact-email">{{ loading ? '加载中…' : email }}</div>
      </div>
      <div class="modal__footer">
        <button class="btn-cancel" @click="onClose">关闭</button>
        <button class="btn-primary" @click="copyEmail">
          {{ copied ? '已复制 ✓' : '复制邮箱' }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.45); display: flex; align-items: center; justify-content: center; z-index: 1000; padding: 24px; }
.modal { width: 100%; max-width: 380px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); display: flex; flex-direction: column; }
.modal__header { display: flex; justify-content: space-between; align-items: center; padding: 24px 28px 0; }
.modal__title { font-family: var(--font-sans,Inter); font-size: 20px; font-weight: 600; color: var(--text-primary,#1A1A1A); margin: 0; }
.modal__close { width: 32px; height: 32px; border-radius: 8px; background: var(--bg-secondary,#F7F8FA); border: none; font-size: 14px; color: var(--text-muted,#888); cursor: pointer; display: flex; align-items: center; justify-content: center; }
.modal__close:hover { background: var(--border,#E5E7EB); }
.modal__body { padding: 20px 28px; display: flex; flex-direction: column; align-items: center; gap: 14px; }
.modal__footer { display: flex; gap: 12px; justify-content: flex-end; padding: 16px 28px 24px; }
.modal__desc { font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-secondary,#666); margin: 0; line-height: 1.5; text-align: center; }
.contact-icon { width: 56px; height: 56px; border-radius: 50%; background: #EDE9FE; color: #5B21B6; display: flex; align-items: center; justify-content: center; }
.contact-email { font-family: var(--font-mono,'Geist Mono',monospace); font-size: 15px; font-weight: 600; color: var(--text-primary,#1A1A1A); background: var(--bg-secondary,#F7F8FA); border: 1px solid var(--border,#E5E7EB); border-radius: 10px; padding: 10px 16px; user-select: all; }
.btn-cancel { padding: 10px 24px; border-radius: var(--button-radius,10px); background: var(--bg-primary,#FFF); color: var(--text-secondary,#666); font-family: var(--font-sans,Inter); font-size: 14px; font-weight: 500; border: 1.5px solid var(--border,#E5E7EB); cursor: pointer; }
.btn-cancel:hover { background: var(--bg-secondary,#F7F8FA); }
.btn-primary { display: flex; align-items: center; justify-content: center; padding: 10px 24px; border-radius: var(--button-radius,10px); background: #5B21B6; color: #fff; font-size: 14px; font-weight: 600; transition: opacity 0.2s; border: none; cursor: pointer; min-width: 108px; }
.btn-primary:hover { opacity: 0.9; }
</style>
