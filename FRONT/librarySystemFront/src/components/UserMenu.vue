<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { doLogout } from '../api/auth'

defineProps<{ initials?: string }>()

defineOptions({ name: 'UserMenu' })

const router = useRouter()
const showMenu = ref(false)

function toggleMenu() {
  showMenu.value = !showMenu.value
}

function closeMenu() {
  showMenu.value = false
}

function handleClickOutside(e: MouseEvent) {
  if (!(e.target as HTMLElement).closest('.user-menu')) {
    closeMenu()
  }
}

async function handleLogout() {
  await doLogout()
  router.push('/login')
}

onMounted(() => document.addEventListener('click', handleClickOutside))
onUnmounted(() => document.removeEventListener('click', handleClickOutside))
</script>

<template>
  <div class="user-menu" @click.stop="toggleMenu">
    <div class="user-menu__avatar">{{ initials || '?' }}</div>

    <transition name="fade">
      <div v-if="showMenu" class="user-menu__dropdown">
        <div class="user-menu__item" @click="router.push('/reader')">👤 个人中心</div>
        <div class="user-menu__divider"></div>
        <div class="user-menu__item user-menu__item--danger" @click="handleLogout">⏻ 退出登录</div>
      </div>
    </transition>
  </div>
</template>

<style scoped>
.user-menu { position: relative; display: flex; align-items: center; cursor: pointer; }
.user-menu__avatar { width: 36px; height: 36px; border-radius: 999px; background: var(--accent-light,#E0E7FF); display: flex; align-items: center; justify-content: center; font-family: var(--font-sans,Inter); font-size: 13px; font-weight: 600; color: var(--accent,#6366F1); flex-shrink: 0; cursor: pointer; }
.user-menu__dropdown { position: absolute; top: calc(100% + 10px); right: 0; width: 180px; background: var(--bg-primary,#FFF); border-radius: var(--card-radius,16px); box-shadow: var(--shadow-pop); padding: 6px; z-index: 1000; }
.user-menu__item { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 8px; font-family: var(--font-sans,Inter); font-size: 13px; color: var(--text-primary,#1A1F36); cursor: pointer; transition: background 0.15s; }
.user-menu__item:hover { background: var(--bg-secondary,#F3F5FA); }
.user-menu__item--danger { color: var(--danger,#F87171); }
.user-menu__divider { height: 1px; background: var(--border,#E0E4EE); margin: 4px 0; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.15s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }</style>
