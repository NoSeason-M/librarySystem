<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getCurrentReservations } from '../api/borrow'
import { getMyProfile } from '../api/readers'
import { requestPopup, closePopup, activePopup } from '../lib/popupCoordinator'

const route = useRoute()
const router = useRouter()

const readyList = ref<any[]>([])
const showModal = ref(false)

// 只有当本弹窗被协调器选中展示时才渲染（避免和系统公告同时弹出）
const visible = computed(() => showModal.value && activePopup.value === 'reservationReady')

// 记录本次浏览器会话内已提醒过的预约 id，避免同一个预约在同一会话里反复弹；
// 下次登录 / 新开标签页会再次检查，直到取书或过期为止。
const SESSION_KEY = 'reservationReadyAlerted'

// Token for which we already checked — only pop right after a fresh login,
// not again on every route change / token refresh.
const checkedToken = ref('')

function isReader(): boolean {
  try { return JSON.parse(localStorage.getItem('roles') || '[]').includes('ROLE_READER') } catch { return false }
}

async function resolveReaderNo(): Promise<string> {
  const cached = localStorage.getItem('readerNo')
  if (cached) return cached
  try {
    const profile = await getMyProfile()
    const no = profile?.readerNo || ''
    if (no) localStorage.setItem('readerNo', no)
    return no
  } catch {
    return ''
  }
}

async function checkReadyReservations() {
  // 已有弹窗时不打断
  if (showModal.value) return
  const token = localStorage.getItem('accessToken')
  if (!token || !isReader()) return

  const readerNo = await resolveReaderNo()
  if (!readerNo) return

  try {
    // 后端返回前已即时清理过期预约，这里只剩真正待取的
    const list: any[] = await getCurrentReservations(readerNo)
    const ready = list.filter((r: any) => r.status === 'ready' && r.expireDate)
    if (ready.length === 0) return

    const alerted: number[] = JSON.parse(sessionStorage.getItem(SESSION_KEY) || '[]')
    const unseen = ready.filter((r: any) => !alerted.includes(r.id))
    if (unseen.length === 0) return

    readyList.value = unseen
    sessionStorage.setItem(SESSION_KEY, JSON.stringify([...alerted, ...unseen.map((r: any) => r.id)]))
    showModal.value = true
    requestPopup('reservationReady')
  } catch { /* ignore — 弹窗非关键路径 */ }
}

// 新登录（或已登录刷新页面）→ 检查一次
watch(() => route.fullPath, () => {
  const token = localStorage.getItem('accessToken') || ''
  if (token && token !== checkedToken.value) {
    checkedToken.value = token
    checkReadyReservations()
  }
})

onMounted(() => {
  checkedToken.value = localStorage.getItem('accessToken') || ''
  if (checkedToken.value) checkReadyReservations()
})

function close() {
  showModal.value = false
  closePopup('reservationReady')
}

function goToReservations() {
  showModal.value = false
  closePopup('reservationReady')
  router.push('/reader/reservations')
}

function fmtExpire(dt: string): string {
  if (!dt) return ''
  return dt.replace('T', ' ').slice(0, 16)
}
</script>

<template>
  <div v-if="visible && readyList.length > 0" class="modal-overlay" @click.self="close">
    <div class="modal">
      <div class="modal__header">
        <span class="modal__badge">📌 预约到书提醒</span>
        <button class="modal__close" @click="close" aria-label="关闭">✕</button>
      </div>
      <div class="modal__body">
        <p class="modal__desc">您有预约的书已到馆，请在到期前到馆办理借阅：</p>
        <div v-for="item in readyList" :key="item.id" class="ready-item">
          <div class="ready-title">{{ item.bookTitle }}</div>
          <div class="ready-meta">请于 <strong>{{ fmtExpire(item.expireDate) }}</strong> 前取书</div>
          <div class="ready-meta" v-if="item.pickLocationName">取书地点：{{ item.pickLocationName }}</div>
        </div>
      </div>
      <div class="modal__footer">
        <button class="btn-ghost" @click="close">知道了</button>
        <button class="btn-primary" @click="goToReservations">去我的预约</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-overlay {
  position: fixed; inset: 0;
  background: rgba(15, 23, 42, 0.5);
  backdrop-filter: blur(4px);
  display: flex; align-items: center; justify-content: center;
  z-index: 3100; padding: 24px;
}
.modal {
  width: 100%; max-width: 480px;
  background: var(--bg-primary,#FFF);
  border-radius: var(--card-radius,16px);
  display: flex; flex-direction: column;
  box-shadow: var(--shadow-pop, 0 24px 48px -12px rgba(16,24,40,0.25));
  overflow: hidden;
  animation: modal-in 0.2s ease-out;
}
.modal__header { display: flex; align-items: center; justify-content: space-between; padding: 20px 24px 0; }
.modal__badge {
  font-family: var(--font-sans,Inter);
  font-size: 11px; font-weight: 600; letter-spacing: 0.12em;
  color: var(--warning,#F59E0B);
  background: rgba(251,191,36,0.14);
  border: 1px solid rgba(251,191,36,0.35);
  padding: 4px 10px; border-radius: 999px;
}
.modal__close {
  width: 32px; height: 32px; border-radius: 8px;
  background: transparent; border: none;
  font-size: 15px; color: var(--text-muted,#8A93A6);
  cursor: pointer; display: flex; align-items: center; justify-content: center;
  transition: background 0.15s, color 0.15s;
}
.modal__close:hover { background: var(--bg-secondary,#F3F5FA); color: var(--text-primary,#1A1F36); }
.modal__body { padding: 20px 24px 8px; display: flex; flex-direction: column; gap: 10px; }
.modal__desc {
  font-family: var(--font-sans,Inter); font-size: 14px; color: var(--text-secondary,#5A6478);
  margin: 0; line-height: 1.6;
}
.ready-item {
  background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%);
  border: 1px solid var(--card-border, #F7FAFF); box-shadow: none;
  border-radius: 12px; padding: 14px 16px;
  display: flex; flex-direction: column; gap: 4px;
}
.ready-title { font-family: var(--font-sans,Inter); font-size: 15px; font-weight: 600; color: var(--text-primary,#1A1F36); }
.ready-meta { font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-muted,#8A93A6); }
.ready-meta strong { color: var(--warning,#F59E0B); font-weight: 600; }
.modal__footer { display: flex; justify-content: flex-end; gap: 10px; padding: 16px 24px 20px; }
.btn-ghost {
  padding: 9px 20px; border-radius: var(--button-radius,999px);
  background: var(--bg-primary,#FFF); color: var(--text-secondary,#5A6478);
  font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 500;
  border: 1px solid var(--border,#E0E4EE); cursor: pointer;
  transition: background 0.15s;
}
.btn-ghost:hover { background: var(--bg-secondary,#F3F5FA); }
.btn-primary {
  padding: 9px 22px; border-radius: var(--button-radius,999px);
  background: var(--accent,#6366F1); color: #FFF;
  font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 600;
  border: none; cursor: pointer; transition: background 0.15s;
}
.btn-primary:hover { background: var(--accent-deep,#4F46E5); }
@keyframes modal-in {
  from { opacity: 0; transform: translateY(8px) scale(0.98); }
  to { opacity: 1; transform: translateY(0) scale(1); }
}
</style>
