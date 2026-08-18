<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import AppLogo from '../components/AppLogo.vue'
import NotifBell from '../components/NotifBell.vue'
import { doLogout } from '../api/auth'

const router = useRouter()
const route = useRoute()
const realName = ref(localStorage.getItem('realName') || 'Admin')
const userInitials = ref(realName.value.charAt(0).toUpperCase())

// User menu (avatar dropdown)
const showUserMenu = ref(false)

function toggleUserMenu() {
  showUserMenu.value = !showUserMenu.value
}

function closeUserMenu() {
  showUserMenu.value = false
}

function handleClickOutside(e: MouseEvent) {
  const target = e.target as HTMLElement
  if (!target.closest('.user-menu')) {
    closeUserMenu()
  }
}

async function handleLogout() {
  await doLogout()
  router.push('/login')
}

onMounted(() => document.addEventListener('click', handleClickOutside))
onUnmounted(() => document.removeEventListener('click', handleClickOutside))

// Get user roles from localStorage
const userRoles = computed(() => {
  try { return JSON.parse(localStorage.getItem('roles') || '[]') as string[] }
  catch { return [] }
})

function hasRole(roles: string[]): boolean {
  return roles.some(r => userRoles.value.includes(r))
}

interface NavItem {
  icon: string; label: string; route?: string; roles: string[]
}

const allNavItems: NavItem[] = [
  { icon: '📊', label: '工作台', route: '/admin', roles: ['ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER'] },
  { icon: '📖', label: '借还管理', route: '/admin/borrow-return', roles: ['ROLE_ADMIN', 'ROLE_LIBRARIAN'] },
  { icon: '📚', label: '图书管理', route: '/admin/books', roles: ['ROLE_ADMIN', 'ROLE_CATALOGER'] },
  { icon: '👥', label: '读者管理', route: '/admin/readers', roles: ['ROLE_ADMIN', 'ROLE_LIBRARIAN'] },
  { icon: '📈', label: '统计分析', route: '/admin/statistics', roles: ['ROLE_ADMIN', 'ROLE_LIBRARIAN', 'ROLE_CATALOGER'] },
  { icon: '💰', label: '罚款管理', route: '/admin/fines', roles: ['ROLE_ADMIN', 'ROLE_LIBRARIAN'] },
  { icon: '⚙️', label: '系统设置', route: '/admin/settings', roles: ['ROLE_ADMIN'] },
]

const adminNav = computed(() => allNavItems.filter(item => hasRole(item.roles)))

function navigateTo(item: NavItem) {
  if (item.route) router.push(item.route)
}

function isActive(item: NavItem): boolean {
  if (!item.route) return false
  if (item.route === '/admin') return route.path === '/admin'
  return route.path.startsWith(item.route)
}

// 顶栏页面标题映射（最长前缀匹配）
const titleMap: Record<string, string> = {
  '/admin': '工作台',
  '/admin/books': '图书管理',
  '/admin/books/location': '馆藏地点管理',
  '/admin/books/publisher': '出版社管理',
  '/admin/borrow-return': '借还管理',
  '/admin/fines': '罚款管理',
  '/admin/readers': '读者管理',
  '/admin/statistics': '统计分析',
  '/admin/borrow/reserve': '预约管理',
  '/admin/settings': '系统设置',
  '/admin/settings/users': '用户管理',
  '/admin/settings/roles': '角色管理',
  '/admin/settings/menus': '菜单管理',
  '/admin/settings/config': '系统参数',
  '/admin/settings/dicts': '数据字典',
  '/admin/settings/logs': '操作日志',
  '/admin/settings/announcements': '公告管理',
  '/admin/settings/backup': '数据备份',
}

const pageTitle = computed(() => {
  let best = '/admin'
  for (const key of Object.keys(titleMap)) {
    if (route.path.startsWith(key) && key.length > best.length) best = key
  }
  return titleMap[best] || '工作台'
})
</script>

<template>
  <div class="admin-layout">
    <aside class="sidebar">
      <div class="sidebar__logo"><AppLogo color="#1A1F36" /><span class="sidebar__logo-text">LibraryOS</span></div>
      <nav class="sidebar__nav">
        <div
          v-for="item in adminNav"
          :key="item.label"
          :class="['sidebar__item', { 'sidebar__item--active': isActive(item) }]"
          @click="navigateTo(item)"
        >
          <span class="sidebar__item-icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </div>
      </nav>
      <div class="sidebar__footer">LibraryOS · 图书管理系统</div>
    </aside>

    <div class="admin-main">
      <header class="topbar">
        <h1 class="topbar__title">{{ pageTitle }}</h1>
        <div class="topbar__actions">
          <NotifBell />
          <button class="topbar__icon" title="系统设置" @click="router.push('/admin/settings')">⚙️</button>
          <div class="user-menu" @click.stop="toggleUserMenu">
            <div class="topbar__avatar">{{ userInitials }}</div>
            <transition name="fade">
              <div v-if="showUserMenu" class="user-menu__dropdown">
                <div class="user-menu__item" @click="router.push('/admin/settings')">⚙️ 系统设置</div>
                <div class="user-menu__divider"></div>
                <div class="user-menu__item user-menu__item--danger" @click="handleLogout">⏻ 退出登录</div>
              </div>
            </transition>
          </div>
        </div>
      </header>
      <router-view class="admin-content" />
    </div>
  </div>
</template>

<style scoped>
.admin-layout { display: flex; min-height: 100vh; background: var(--bg-page, #E4E7F0); }
.admin-main { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.admin-content { flex: 1; display: flex; min-width: 0; }

.sidebar { width: 240px; background: var(--bg-sidebar, #E0E4EC); display: flex; flex-direction: column; flex-shrink: 0; position: sticky; top: 0; height: 100vh; }
.sidebar__logo { display: flex; align-items: center; gap: 10px; padding: 20px; font-size: 22px; color: var(--text-primary, #1A1F36); }
.sidebar__logo-text { font-family: var(--font-sans, Inter); font-size: 18px; font-weight: 700; }
.sidebar__nav { flex: 1; padding: 12px; display: flex; flex-direction: column; gap: 4px; }
.sidebar__item { display: flex; align-items: center; gap: 12px; padding: 10px 14px; border-radius: 10px; cursor: pointer; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-secondary, #6B7280); transition: background 0.15s, color 0.15s; }
.sidebar__item:hover { background: var(--bg-secondary, #F3F5FA); color: var(--text-primary, #1A1F36); }
.sidebar__item--active { background: #1B1F3C; color: #FFFFFF; font-weight: 600; border-radius: 0 12px 12px 0; }
.sidebar__item-icon { font-size: 16px; width: 20px; text-align: center; }
.sidebar__footer { padding: 16px 20px; border-top: 1px solid var(--border, #D1D5DB); font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted, #8A93A6); }

/* Topbar */
.topbar {
  display: flex; align-items: center; justify-content: space-between;
  height: 84px; flex-shrink: 0; padding: 0 32px;
  background: var(--bg-page, #ECEEF2); border-bottom: none;
  /* 标题固定顶部：页面滚动时始终可见，内容从其下方滑过，不被覆盖 */
  position: sticky; top: 0; z-index: 50;
}
.topbar__title { font-family: var(--font-sans, Inter); font-size: 32px; font-weight: 700; letter-spacing: 0.01em; color: var(--text-primary, #1A1F36); margin: 0; }
.topbar__actions { display: flex; align-items: center; gap: 10px; }
.topbar__icon { width: 38px; height: 38px; border-radius: 12px; border: none; background: transparent; font-size: 17px; color: var(--text-secondary, #5A6478); cursor: pointer; display: flex; align-items: center; justify-content: center; transition: background 0.15s; }
.topbar__icon:hover { background: var(--bg-secondary, #F3F5FA); }
.topbar__avatar { width: 38px; height: 38px; border-radius: 999px; background: var(--accent-light, #E0E7FF); display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 600; color: var(--accent, #6366F1); flex-shrink: 0; cursor: pointer; }

/* User menu (topbar dropdown) */
.user-menu { position: relative; display: flex; align-items: center; cursor: pointer; }
.user-menu__dropdown { position: absolute; top: calc(100% + 12px); right: 0; width: 180px; background: var(--bg-primary, #FFF); border-radius: 14px; box-shadow: var(--shadow-pop, 0 8px 24px rgba(31,38,66,0.12)); padding: 6px; z-index: 100; }
.user-menu__item { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 10px; font-family: var(--font-sans, Inter); font-size: 13px; color: var(--text-primary, #1A1F36); cursor: pointer; transition: background 0.15s; }
.user-menu__item:hover { background: var(--bg-secondary, #F3F5FA); }
.user-menu__item--danger { color: var(--danger, #F87171); }
.user-menu__divider { height: 1px; background: var(--border, #E0E4EE); margin: 4px 0; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.15s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }</style>
