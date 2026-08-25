<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getMyProfile } from '../api/readers'
import AppLogo from '../components/AppLogo.vue'
import { getNotifications, markNotifRead, markAllNotifRead } from '../api/notifications'
import UserMenu from '../components/UserMenu.vue'
import AppIcon from '../components/AppIcon.vue'
import type { NotifItem } from '../api/notifications'

const router = useRouter()
const route = useRoute()
const realName = ref(localStorage.getItem('realName') || '读者')
const userInitials = ref(realName.value.charAt(0).toUpperCase())
const readerNo = ref(localStorage.getItem('readerNo') || '')
const readerType = ref(localStorage.getItem('readerType') || '读者')

// Notifications
const notifDropdownOpen = ref(false)
const unreadCount = ref(0)
const recentNotifs = ref<NotifItem[]>([])
const notifLoading = ref(false)

interface SidebarLink { icon?: string; svg?: 'note' | 'setting'; label: string; route: string }

const sidebarLinks: SidebarLink[] = [
  { icon: '📖', label: '当前借阅', route: '/reader' },
  { icon: '⏱', label: '借阅历史', route: '/reader/history' },
  { icon: '📌', label: '我的预约', route: '/reader/reservations' },
  { icon: '⭐', label: '我的收藏', route: '/reader/favorites' },
  { icon: '💰', label: '我的罚款', route: '/reader/fines' },
  { icon: '🔔', label: '我的通知', route: '/reader/notifications' },
]

// 顶栏页面标题映射（最长前缀匹配）
const titleMap: Record<string, string> = {
  '/reader': '当前借阅',
  '/reader/history': '借阅历史',
  '/reader/reservations': '我的预约',
  '/reader/favorites': '我的收藏',
  '/reader/fines': '我的罚款',
  '/reader/notifications': '我的通知',
}

const pageTitle = computed(() => {
  let best = '/reader'
  for (const key of Object.keys(titleMap)) {
    if (route.path.startsWith(key) && key.length > best.length) best = key
  }
  return titleMap[best] || '个人中心'
})

onMounted(async () => {
  if (!localStorage.getItem('readerNo')) {
    try {
      const profile = await getMyProfile()
      localStorage.setItem('readerNo', profile.readerNo || '')
      localStorage.setItem('readerType', profile.readerTypeName || '读者')
      localStorage.setItem('realName', profile.realName || realName.value)
      readerNo.value = profile.readerNo || ''
      readerType.value = profile.readerTypeName || '读者'
      realName.value = profile.realName || realName.value
      userInitials.value = (realName.value || '?').charAt(0)
    } catch { /* use defaults */ }
  } else {
    readerNo.value = localStorage.getItem('readerNo') || ''
    readerType.value = localStorage.getItem('readerType') || '读者'
  }
  loadUnreadCount()
})

function isActive(item: { route: string }): boolean {
  if (item.route === '/reader') return route.path === '/reader'
  return route.path.startsWith(item.route)
}

function getInitials(name: string): string {
  return (name || '?').charAt(0)
}

// ===== Notification Bell =====
async function loadUnreadCount() {
  try {
    const { getUnreadCount } = await import('../api/notifications')
    unreadCount.value = await getUnreadCount()
  } catch { unreadCount.value = 0 }
}

async function toggleNotifDropdown() {
  notifDropdownOpen.value = !notifDropdownOpen.value
  if (notifDropdownOpen.value && recentNotifs.value.length === 0) {
    notifLoading.value = true
    try {
      const result = await getNotifications(1, 5)
      recentNotifs.value = result.records || []
    } catch { recentNotifs.value = [] }
    finally { notifLoading.value = false }
  }
}

async function handleMarkRead(id: number) {
  try {
    await markNotifRead(id)
    const n = recentNotifs.value.find(n => n.id === id)
    if (n) n.readFlag = true
    loadUnreadCount()
  } catch { /* ignore */ }
}

async function handleMarkAllRead() {
  try {
    await markAllNotifRead()
    recentNotifs.value.forEach(n => n.readFlag = true)
    unreadCount.value = 0
  } catch { /* ignore */ }
}

function goToNotifPage() {
  notifDropdownOpen.value = false
  router.push('/reader/notifications')
}

function notifIcon(type: string): string {
  const icons: Record<string, string> = {
    overdue_due: '🔴', due_soon: '🟡', arrival: '🟢',
    cancel: '⚪', fine: '💰', system: '🔵',
  }
  return icons[type] || '🔔'
}

// Click outside to close the notif dropdown
function handleClickOutside(e: MouseEvent) {
  const target = e.target as HTMLElement
  if (!target.closest('.notif-bell-area')) {
    notifDropdownOpen.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})
onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<template>
  <div class="reader-layout">
    <!-- Nav Bar -->
    <nav class="nav">
      <span class="nav__logo" @click="router.push('/home')"><AppLogo /> LibraryOS</span>
      <div class="nav__links">
        <span class="nav__link" @click="router.push('/home')">首页</span>
        <span class="nav__link" @click="router.push({ path: '/home', query: { scrollTo: 'categories' } })">分类</span>
        <span class="nav__link" @click="router.push('/books')">浏览</span>
        <span class="nav__link nav__link--active">个人中心</span>
      </div>
      <div class="nav__user">
        <!-- Bell Icon -->
        <div class="notif-bell-area" @click.stop>
          <div class="bell-wrap" @click="toggleNotifDropdown">
            <AppIcon name="note" :size="22" />
            <span v-if="unreadCount > 0" class="bell-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
          </div>

          <!-- Dropdown Panel -->
          <transition name="fade">
            <div v-if="notifDropdownOpen" class="notif-dropdown">
              <div class="notif-dropdown__header">
                <span class="notif-dropdown__title"><AppIcon name="note" :size="15" /> 通知</span>
                <span v-if="unreadCount > 0" class="notif-dropdown__markall" @click="handleMarkAllRead">全部已读</span>
              </div>
              <div class="notif-dropdown__divider"></div>

              <div v-if="notifLoading" class="notif-dropdown__empty">加载中...</div>
              <div v-else-if="recentNotifs.length === 0" class="notif-dropdown__empty">暂无通知</div>

              <div v-for="n in recentNotifs" :key="n.id" class="notif-dropdown__item" @click="handleMarkRead(n.id)">
                <span class="notif-item-icon">{{ notifIcon(n.type) }}</span>
                <div class="notif-item-content">
                  <div class="notif-item-top">
                    <span v-if="!n.readFlag" class="notif-item-dot"></span>
                    <span class="notif-item-title">{{ n.title }}</span>
                    <span class="notif-item-time">{{ n.createTime?.slice(5, 16) }}</span>
                  </div>
                  <p class="notif-item-desc">{{ n.content }}</p>
                </div>
              </div>

              <div class="notif-dropdown__divider"></div>
              <div class="notif-dropdown__footer" @click="goToNotifPage">查看全部通知 →</div>
            </div>
          </transition>
        </div>

        <span class="nav__username">{{ realName }}</span>
        <UserMenu :initials="getInitials(realName)" />
      </div>
    </nav>

    <!-- Main -->
    <main class="main">
      <!-- Sidebar -->
      <aside class="sidebar">
        <div class="profile-card" @click="router.push('/reader')">
          <div class="profile-avatar">{{ getInitials(realName) }}</div>
          <h2 class="profile-name">{{ realName }}</h2>
          <p class="profile-no">{{ readerNo || '—' }}</p>
          <div class="profile-badge">{{ readerType }}</div>
        </div>

        <div class="quick-links">
          <div v-for="item in sidebarLinks" :key="item.label"
            :class="['quick-link', { 'quick-link--active': isActive(item) }]"
            @click="router.push(item.route)">
            <span class="quick-link__icon">
              <AppIcon v-if="item.svg" :name="item.svg" :size="16" />
              <template v-else>{{ item.icon }}</template>
            </span>
            <span class="quick-link__label">{{ item.label }}</span>
          </div>
        </div>
      </aside>

      <div class="content">
        <div class="content-title">{{ pageTitle }}</div>
        <router-view />
      </div>
    </main>
  </div>
</template>

<style scoped>
.reader-layout { width: 100%; height: 100vh; overflow: hidden; display: flex; flex-direction: column; background: var(--bg-page, #E4E7F0); }

.nav { display: flex; align-items: center; gap: 32px; padding: 16px 40px; background: var(--bg-page, #E4E7F0); height: 68px; flex-shrink: 0; margin-top: 12px; }
.nav__logo { font-family: var(--font-sans, Inter); font-size: 20px; font-weight: 700; color: var(--text-primary, #1A1F36); cursor: pointer; }
.nav__links { display: flex; gap: 24px; flex: 1; }
.nav__link { font-family: var(--font-sans, Inter); font-size: 14px; color: var(--text-secondary, #5A6478); cursor: pointer; transition: color 0.15s; }
.nav__link:hover, .nav__link--active { color: var(--accent, #6366F1); font-weight: 600; }
.nav__user { display: flex; align-items: center; gap: 10px; position: relative; }
.nav__username { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: #333A4C; }

/* ===== Notification Bell ===== */
.notif-bell-area { position: relative; }
.bell-wrap { position: relative; cursor: pointer; padding: 6px; border-radius: 10px; transition: background 0.15s; display: flex; align-items: center; }
.bell-wrap:hover { background: var(--bg-secondary, #F3F5FA); }
.bell-badge { position: absolute; top: 0; right: -4px; min-width: 16px; height: 16px; border-radius: 999px; background: var(--danger, #F87171); color: var(--text-inverse, #FFF); font-family: var(--font-sans, Inter); font-size: 10px; font-weight: 700; display: flex; align-items: center; justify-content: center; padding: 0 4px; line-height: 1; }

/* Dropdown */
.notif-dropdown { position: absolute; top: calc(100% + 8px); right: 0; width: 380px; background: var(--bg-primary, #FFF); border-radius: var(--card-radius, 18px); box-shadow: var(--shadow-pop, 0 8px 24px rgba(31,38,66,0.12)); z-index: 1000; display: flex; flex-direction: column; max-height: 480px; overflow-y: auto; }
.notif-dropdown__header { display: flex; justify-content: space-between; align-items: center; padding: 16px 16px 12px; }
.notif-dropdown__title { font-family: var(--font-sans, Inter); font-size: 16px; font-weight: 600; color: var(--text-primary, #1A1F36); display: inline-flex; align-items: center; gap: 6px; }
.notif-dropdown__markall { font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 500; color: var(--accent, #6366F1); cursor: pointer; }
.notif-dropdown__markall:hover { opacity: 0.8; }
.notif-dropdown__divider { height: 1px; background: var(--border, #E0E4EE); margin: 0; }
.notif-dropdown__empty { padding: 32px 16px; text-align: center; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-muted, #8A93A6); }
.notif-dropdown__item { display: flex; gap: 10px; padding: 12px 16px; cursor: pointer; transition: background 0.1s; align-items: flex-start; }
.notif-dropdown__item:hover { background: var(--bg-secondary, #F3F5FA); }
.notif-dropdown__footer { padding: 12px 16px; text-align: center; font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--accent, #6366F1); cursor: pointer; }
.notif-dropdown__footer:hover { opacity: 0.8; }

.notif-item-icon { font-size: 14px; line-height: 1.3; flex-shrink: 0; }
.notif-item-content { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.notif-item-top { display: flex; align-items: center; gap: 6px; }
.notif-item-dot { width: 8px; height: 8px; border-radius: 999px; background: var(--danger, #F87171); flex-shrink: 0; }
.notif-item-title { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 600; color: var(--text-primary, #1A1F36); flex: 1; }
.notif-item-time { font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted, #8A93A6); flex-shrink: 0; }
.notif-item-desc { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-secondary, #5A6478); margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.fade-enter-active, .fade-leave-active { transition: opacity 0.15s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

/* ===== Main ===== */
.main { display: flex; gap: 32px; padding: 40px 80px; flex: 1; overflow-y: auto; }
.sidebar { width: 280px; display: flex; flex-direction: column; gap: 16px; flex-shrink: 0; }
.profile-card { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 24px; background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius, 16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; cursor: pointer; transition: transform 0.15s; }
.profile-card:hover { transform: translateY(-2px); }
.profile-avatar { width: 72px; height: 72px; border-radius: 999px; background: var(--accent-light, #E0E7FF); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans, Inter); font-size: 28px; font-weight: 600; color: var(--accent, #6366F1); }
.profile-name { font-family: var(--font-sans, Inter); font-size: 18px; font-weight: 600; color: var(--text-primary, #1A1F36); margin: 0; }
.profile-no { font-family: var(--font-mono, 'Geist Mono', monospace); font-size: 12px; color: var(--text-muted, #8A93A6); margin: 0; }
.profile-badge { padding: 6px 14px; border-radius: 999px; background: var(--accent-light, #E0E7FF); font-family: var(--font-sans, Inter); font-size: 12px; font-weight: 500; color: var(--accent, #6366F1); }
.quick-links { display: flex; flex-direction: column; gap: 4px; padding: 12px; background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%); border-radius: var(--card-radius, 16px); border: 1px solid var(--card-border, #F7FAFF); box-shadow: none; }
.quick-link { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 10px; cursor: pointer; transition: background 0.15s; }
.quick-link:hover { background: var(--bg-secondary, #F3F5FA); }
.quick-link--active { background: var(--accent-light, #E0E7FF); }
.quick-link__icon { font-family: var(--font-sans, Inter); font-size: 16px; color: var(--text-secondary, #6B7280); width: 20px; text-align: center; }
.quick-link__label { font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-secondary, #6B7280); }
.quick-link--active .quick-link__label { color: var(--accent, #6366F1); font-weight: 600; }
.content { flex: 1; display: flex; flex-direction: column; gap: 24px; min-width: 0; }
.content-title { font-family: var(--font-sans, Inter); font-size: 22px; font-weight: 700; color: var(--text-primary, #1A1F36); }</style>
