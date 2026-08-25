<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import AppLogo from './AppLogo.vue'

const emit = defineEmits<{ done: [] }>()

// 顺滑缩放入场：品牌内容在中央亮出后，整体缩放并飞向左上角登录页的 logo 处（落地成小 logo + 系统名）
const brandEl = ref<HTMLElement | null>(null)
const landTransform = ref('')
const landed = ref(false)

let t1: number | undefined
let t2: number | undefined

function landAtCorner() {
  const b = brandEl.value
  const target = document.querySelector<HTMLElement>('.login-page .left-panel .logo')
  if (b && target) {
    const t = target.getBoundingClientRect()
    const s = b.getBoundingClientRect()
    const scale = t.width / s.width
    const tx = t.left - s.left
    const ty = t.top - s.top
    landTransform.value = `translate(${tx}px, ${ty}px) scale(${scale})`
  } else {
    // 兜底：找不到目标时缩到左上角附近
    landTransform.value = 'translate(-36vw, -34vh) scale(0.28)'
  }
  landed.value = true
}

onMounted(() => {
  t1 = window.setTimeout(landAtCorner, 1800)
  t2 = window.setTimeout(() => emit('done'), 2750)
})
onBeforeUnmount(() => {
  window.clearTimeout(t1)
  window.clearTimeout(t2)
})
</script>

<template>
  <div class="zoom-entrance" :class="{ 'zoom-entrance--land': landed }">
    <div class="zoom-content">
      <!-- Logo + 系统名（与登录页左上角同构的横排） -->
      <div ref="brandEl" class="zoom-brand">
        <span class="zoom-logo">
          <AppLogo :size="88" />
          <span class="zoom-ring"></span>
        </span>
        <h1 class="zoom-title-mask"><span class="zoom-title">LibraryOS</span></h1>
      </div>

      <p class="zoom-subtitle">图书管理系统</p>
    </div>
  </div>
</template>

<style scoped>
.zoom-entrance {
  position: fixed;
  inset: 0;
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.zoom-entrance--land { pointer-events: none; }

/* 背景层单独淡出（渐变→透明无法直接过渡，用 opacity 包一层） */
.zoom-entrance::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, #e9e9e9 0%, #ffffff 100%);
  transition: opacity 0.8s ease;
}
.zoom-entrance--land::before { opacity: 0; }

.zoom-content {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 26px;
}

/* ===== 品牌行（logo + 系统名）===== */
.zoom-brand {
  display: flex;
  align-items: center;
  gap: 20px;
  color: #1a1a2e;
  transform-origin: top left;
  transition: transform 0.85s cubic-bezier(0.65, 0, 0.35, 1);
  will-change: transform;
}

.zoom-logo {
  position: relative;
  display: flex;
  opacity: 0;
  transform: scale(0.4);
  animation: logoPop 0.7s cubic-bezier(0.34, 1.56, 0.64, 1) 0.2s forwards;
}
@keyframes logoPop {
  to { opacity: 1; transform: scale(1); }
}

.zoom-ring {
  position: absolute;
  inset: 0;
  margin: auto;
  width: 126px;
  height: 126px;
  border-radius: 50%;
  border: 2px solid rgba(26, 26, 46, 0.4);
  animation: ringPulse 1.8s ease-out 0.5s infinite;
  transition: opacity 0.4s ease;
  pointer-events: none;
}
.zoom-entrance--land .zoom-ring { animation: none; opacity: 0; }
@keyframes ringPulse {
  from { transform: scale(0.72); opacity: 0.9; }
  to { transform: scale(1.7); opacity: 0; }
}

/* 标题遮罩上滑 */
.zoom-title-mask {
  margin: 0;
  padding: 6px 0;
  overflow: hidden;
}
.zoom-title {
  display: block;
  font-family: var(--font-sans, Inter, -apple-system, BlinkMacSystemFont, sans-serif);
  font-size: 56px;
  font-weight: 800;
  letter-spacing: 0.04em;
  transform: translateY(110%);
  animation: titleUp 0.8s cubic-bezier(0.22, 1, 0.36, 1) 0.45s forwards;
}
@keyframes titleUp {
  to { transform: translateY(0); }
}

/* 副标题（落地前淡出） */
.zoom-subtitle {
  margin: 0;
  font-family: var(--font-sans, Inter, -apple-system, BlinkMacSystemFont, sans-serif);
  font-size: 19px;
  font-weight: 600;
  letter-spacing: 0.5em;
  text-indent: 0.5em;
  color: #5a6478;
  opacity: 0;
  animation: subFade 0.5s ease-out 0.95s forwards;
  transition: opacity 0.35s ease;
}
.zoom-entrance--land .zoom-subtitle { animation: none; opacity: 0; }
@keyframes subFade {
  to { opacity: 1; }
}
</style>
