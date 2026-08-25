import { createRouter, createWebHistory, START_LOCATION } from 'vue-router'
import { noteFirstNav } from '../lib/brandEntrance'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/login' },
    { path: '/login', name: 'Login', component: () => import('../views/Login.vue') },
    { path: '/register', name: 'Register', component: () => import('../views/Register.vue') },
    { path: '/books', name: 'BookSearch', component: () => import('../views/BookSearch.vue'), meta: { requiresAuth: true } },
    { path: '/books/:id', name: 'BookDetail', component: () => import('../views/BookDetail.vue'), meta: { requiresAuth: true } },
    { path: '/home', name: 'ReaderHome', component: () => import('../views/ReaderHome.vue'), meta: { requiresAuth: true } },
    {
      path: '/reader',
      component: () => import('../layouts/ReaderLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        { path: '', name: 'ReaderBorrowing', component: () => import('../views/ReaderBorrowing.vue') },
        { path: 'history', name: 'ReaderHistory', component: () => import('../views/ReaderHistory.vue') },
        { path: 'reservations', name: 'ReaderReservations', component: () => import('../views/ReaderReservations.vue') },
        { path: 'favorites', name: 'ReaderFavorites', component: () => import('../views/ReaderFavorites.vue') },
        { path: 'fines', name: 'ReaderFines', component: () => import('../views/ReaderFines.vue') },
        { path: 'notifications', name: 'ReaderNotifications', component: () => import('../views/ReaderNotifications.vue') },
      ],
    },
    { path: '/reader/settings', name: 'ReaderSettings', component: () => import('../views/ReaderSettings.vue'), meta: { requiresAuth: true } },
    {
      path: '/admin',
      component: () => import('../layouts/AdminLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        { path: '', name: 'AdminDashboard', component: () => import('../views/AdminDashboard.vue') },
        { path: 'books', name: 'AdminBooks', component: () => import('../views/AdminBooks.vue') },
        { path: 'recommendations', name: 'AdminRecommendations', component: () => import('../views/AdminRecommendations.vue') },
        { path: 'borrow-return', name: 'AdminBorrowReturn', component: () => import('../views/AdminBorrowReturn.vue') },
        { path: 'fines', name: 'AdminFines', component: () => import('../views/AdminFines.vue') },
        { path: 'readers', name: 'AdminReaders', component: () => import('../views/AdminReaders.vue') },
        { path: 'statistics', name: 'AdminStatistics', component: () => import('../views/AdminStatistics.vue') },
        { path: 'borrow/reserve', name: 'AdminReservations', component: () => import('../views/AdminReservations.vue') },
        { path: 'books/location', name: 'AdminLocations', component: () => import('../views/AdminLocations.vue') },
        { path: 'books/publisher', name: 'AdminPublishers', component: () => import('../views/AdminPublishers.vue') },
        { path: 'settings', name: 'AdminSettings', component: () => import('../views/AdminSettings.vue') },
        { path: 'settings/users', name: 'AdminSettingsUsers', component: () => import('../views/AdminSettingsUsers.vue') },
        { path: 'settings/roles', name: 'AdminSettingsRoles', component: () => import('../views/AdminSettingsRoles.vue') },
        { path: 'settings/menus', name: 'AdminSettingsMenus', component: () => import('../views/AdminSettingsMenus.vue') },
        { path: 'settings/config', name: 'AdminSettingsConfig', component: () => import('../views/AdminSettingsConfig.vue') },
        { path: 'settings/dicts', name: 'AdminSettingsDicts', component: () => import('../views/AdminSettingsDicts.vue') },
        { path: 'settings/logs', name: 'AdminSettingsLogs', component: () => import('../views/AdminSettingsLogs.vue') },
        { path: 'settings/announcements', name: 'AdminSettingsAnnouncements', component: () => import('../views/AdminSettingsAnnouncements.vue') },
        { path: 'settings/backup', name: 'AdminSettingsBackup', component: () => import('../views/AdminSettingsBackup.vue') },
      ],
    },
  ],
})

router.beforeEach(async (to, from) => {
  // 记录本页会话的首次路由：决定登录页品牌入场动画是否播放（整页刷新会重新求值，SPA 跳转保留）
  if (from === START_LOCATION) noteFirstNav(to.path)

  const token = localStorage.getItem('accessToken')
  if (to.meta.requiresAuth && !token) return '/login'

  // 旧会话自愈：登录早于"权限码/菜单授权"功能的会话，localStorage 里缺 permissions/menus 键，
  // 会导致 v-perm 按钮全部消失、侧边栏模块隐藏异常。导航前用 /auth/me 一起回填。
  if (token && (localStorage.getItem('permissions') === null || localStorage.getItem('menus') === null)) {
    try {
      const { meApi } = await import('../api/auth')
      const data = await meApi()
      if (data?.roles) localStorage.setItem('roles', JSON.stringify(data.roles))
      if (data?.permissions) localStorage.setItem('permissions', JSON.stringify(data.permissions))
      if (data?.menus) localStorage.setItem('menus', JSON.stringify(data.menus))
    } catch {
      // 401 由 axios 拦截器处理（自动刷新/跳登录）；其他失败保持缺省，hasPerm/hasMenu 放行兜底。
    }
  }
  return true
})

export default router
