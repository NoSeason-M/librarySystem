<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import http from '../api/index'
import { requestPopup, closePopup, activePopup } from '../lib/popupCoordinator'

const route = useRoute()

const announcements = ref<any[]>([])
const currentIndex = ref(0)
const showModal = ref(false)

// 只有当本弹窗被协调器选中展示时才渲染（避免和预约到书提醒同时弹出）
const visible = computed(() => showModal.value && activePopup.value === 'announcement')

// Token for which we already checked announcements — so we only pop
// right after a fresh login, not again on every route change / token refresh.
const checkedToken = ref('')

function currentRoles(): { isReader: boolean; isAdmin: boolean; isLibrarian: boolean; isCataloger: boolean } {
  let roles: string[] = []
  try { roles = JSON.parse(localStorage.getItem('roles') || '[]') } catch { /* ignore */ }
  return {
    isReader: roles.includes('ROLE_READER'),
    isAdmin: roles.includes('ROLE_ADMIN'),
    isLibrarian: roles.includes('ROLE_LIBRARIAN'),
    isCataloger: roles.includes('ROLE_CATALOGER'),
  }
}

async function checkAnnouncements() {
  // Never interrupt an already-open popup
  if (showModal.value) return

  const token = localStorage.getItem('accessToken')
  if (!token) return
  const { isReader, isAdmin, isLibrarian, isCataloger } = currentRoles()
  if (!isReader && !isAdmin && !isLibrarian && !isCataloger) return

  try {
    const list: any[] = await http.get('/announcements', { params: { page: 1, size: 10 } })
    // Keep only announcements targeted at this user's exact role
    const filtered = list.filter((a: any) => {
      switch (a.targetRoles) {
        case 'all': return true
        case 'reader': return isReader
        case 'admin': return isAdmin
        case 'librarian': return isLibrarian
        case 'cataloger': return isCataloger
        default: return false
      }
    })

    // Only pop announcements the reader has not seen yet (per browser)
    const seenIds = JSON.parse(localStorage.getItem('seenAnnouncements') || '[]')
    const unseen = filtered.filter((a: any) => !seenIds.includes(a.id))
    if (unseen.length === 0) return

    announcements.value = unseen
    currentIndex.value = 0
    showModal.value = true
    requestPopup('announcement')
  } catch { /* ignore */ }
}

// A fresh login (or a page refresh while logged in) navigates to a new route
// with a token we haven't checked yet → run the popup check.
watch(() => route.fullPath, () => {
  const token = localStorage.getItem('accessToken') || ''
  if (token && token !== checkedToken.value) {
    checkedToken.value = token
    checkAnnouncements()
  }
})

onMounted(() => {
  checkedToken.value = localStorage.getItem('accessToken') || ''
  // Already logged in when the app boots (e.g. page refresh on a reader page)
  if (checkedToken.value) checkAnnouncements()
})

function markCurrentSeen() {
  const seenIds = JSON.parse(localStorage.getItem('seenAnnouncements') || '[]')
  if (announcements.value[currentIndex.value]) {
    seenIds.push(announcements.value[currentIndex.value].id)
    localStorage.setItem('seenAnnouncements', JSON.stringify(seenIds))
  }
}

function closeAnnouncement() {
  markCurrentSeen()
  showModal.value = false
  closePopup('announcement')
  announcements.value = []
}

function nextAnnouncement() {
  markCurrentSeen()
  if (currentIndex.value < announcements.value.length - 1) {
    currentIndex.value++
  } else {
    showModal.value = false
    closePopup('announcement')
    currentIndex.value = 0
    announcements.value = []
  }
}
</script>

<template>
  <div v-if="visible && announcements.length > 0" class="modal-overlay" @click.self="closeAnnouncement">
    <div class="modal">
      <div class="modal__header">
        <span class="modal__badge">系统公告</span>
        <button class="modal__close" @click="closeAnnouncement" aria-label="关闭">✕</button>
      </div>
      <div class="modal__body">
        <p class="modal__meta" v-if="announcements[currentIndex]?.publishTime">
          <span class="modal__dot"></span>{{ announcements[currentIndex].publishTime.slice(0, 10) }}
        </p>
        <div class="modal__content">{{ announcements[currentIndex]?.content }}</div>
      </div>
      <div class="modal__footer">
        <span v-if="announcements.length > 1" class="modal__counter">{{ currentIndex + 1 }} / {{ announcements.length }}</span>
        <div class="modal__footer-right">
          <button class="btn-ghost" @click="closeAnnouncement">关闭</button>
          <button class="btn-primary" @click="nextAnnouncement">
            {{ currentIndex < announcements.length - 1 ? '下一条' : '知道了' }}
          </button>
        </div>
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
  z-index: 3000; padding: 24px;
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
}
.modal__close {
  width: 32px; height: 32px; border-radius: 8px;
  background: transparent; border: none;
  font-size: 15px; color: var(--text-muted,#8A93A6);
  cursor: pointer; display: flex; align-items: center; justify-content: center;
  transition: background 0.15s, color 0.15s;
}
.modal__close:hover { background: var(--bg-secondary,#F3F5FA); color: var(--text-primary,#1A1F36); }
.modal__body { padding: 20px 24px 8px; display: flex; flex-direction: column; gap: 6px; }
.modal__meta {
  display: flex; align-items: center; gap: 8px;
  font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-muted,#8A93A6);
  margin: 0;
}
.modal__dot { width: 4px; height: 4px; border-radius: 999px; background: var(--text-muted,#8A93A6); }
.modal__content {
  font-family: var(--font-sans,Inter);
  font-size: 16px; line-height: 1.8;
  color: var(--text-secondary,#5A6478);
  white-space: pre-wrap;
  max-height: 320px; overflow-y: auto;
  padding: 12px 0 4px; margin-top: 2px;
  border-top: 1px solid var(--border,#E0E4EE);
}
.modal__footer { display: flex; justify-content: flex-end; align-items: center; padding: 16px 24px 20px; }
.modal__counter { margin-right: auto; font-family: var(--font-sans,Inter); font-size: 12px; color: var(--text-muted,#8A93A6); }
.modal__footer-right { display: flex; gap: 10px; }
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
}</style>
