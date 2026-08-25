<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { selectedNotif, closeNotifDetail } from '../lib/notifDetail'
import { activePopup } from '../lib/popupCoordinator'
import AppIcon from './AppIcon.vue'

const router = useRouter()

// 只有当本弹窗被协调器选中展示时才渲染（避免和系统公告/预约到书提醒同时弹出）
const visible = computed(() => !!selectedNotif.value && activePopup.value === 'notifDetail')

function notifIcon(type: string): string {
  const icons: Record<string, string> = {
    overdue_due: '🔴', due_soon: '🟡', arrival: '🟢',
    cancel: '⚪', fine: '💰', system: '🔵',
  }
  return icons[type] || '🔔'
}

function close() {
  closeNotifDetail()
}

// 到书类通知可直接跳转我的预约
function goToRelated() {
  const isArrival = selectedNotif.value?.type === 'arrival'
  close()
  if (isArrival) router.push('/reader/reservations')
}
</script>

<template>
  <div v-if="visible" class="modal-overlay" @click.self="close">
    <div v-if="selectedNotif" class="modal">
      <div class="modal__header">
        <span class="modal__badge"><AppIcon name="note" :size="15" /> 通知详情</span>
        <button class="modal__close" @click="close" aria-label="关闭">✕</button>
      </div>
      <div class="modal__body">
        <div class="notif-title-row">
          <span class="notif-icon">{{ notifIcon(selectedNotif.type) }}</span>
          <h2 class="notif-title">{{ selectedNotif.title }}</h2>
        </div>
        <div class="notif-meta-row">
          <span class="notif-time">{{ selectedNotif.createTime?.slice(0, 16) }}</span>
          <span class="notif-type">{{ selectedNotif.typeLabel }}</span>
        </div>
        <div class="notif-content">{{ selectedNotif.content }}</div>
      </div>
      <div class="modal__footer">
        <button v-if="selectedNotif.type === 'arrival'" class="btn-ghost" @click="goToRelated">去我的预约</button>
        <button class="btn-primary" @click="close">知道了</button>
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
  z-index: 3050; padding: 24px;
}
.modal {
  width: 100%; max-width: 520px;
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
  color: var(--accent,#6366F1);
  background: var(--accent-light,#E0E7FF);
  border: 1px solid rgba(99,102,241,0.2);
  padding: 4px 10px; border-radius: 999px;
  display: inline-flex; align-items: center; gap: 6px;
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
.notif-title-row { display: flex; align-items: flex-start; gap: 10px; }
.notif-icon { font-size: 18px; line-height: 1.4; flex-shrink: 0; }
.notif-title { font-family: var(--font-sans,Inter); font-size: 18px; font-weight: 700; color: var(--text-primary,#1A1F36); margin: 0; line-height: 1.4; }
.notif-meta-row { display: flex; align-items: center; gap: 10px; }
.notif-time { font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-muted,#8A93A6); }
.notif-type { font-family: var(--font-sans,Inter); font-size: 11px; font-weight: 500; color: var(--accent,#6366F1); background: var(--accent-light,#E0E7FF); padding: 2px 8px; border-radius: 999px; width: fit-content; }
.notif-content {
  font-family: var(--font-sans,Inter);
  font-size: 15px; line-height: 1.8;
  color: var(--text-secondary,#5A6478);
  white-space: pre-wrap;
  max-height: 300px; overflow-y: auto;
  padding: 14px 0 4px; margin-top: 2px;
  border-top: 1px solid var(--border,#E0E4EE);
}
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
