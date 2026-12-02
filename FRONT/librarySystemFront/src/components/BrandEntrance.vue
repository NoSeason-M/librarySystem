<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'

const emit = defineEmits<{ done: [] }>()

// 全屏播放 public/logo-enter.mp4（约 3.9s），播完由父组件淡出本层。
// ended 不触发（解码异常/加载慢）时用兜底定时器结束，避免卡死在入场层。
const videoEl = ref<HTMLVideoElement | null>(null)

let fallback: number | undefined

function onEnded() {
  window.clearTimeout(fallback)
  emit('done')
}

function onError() {
  window.clearTimeout(fallback)
  emit('done')
}

onMounted(() => {
  // autoplay 属性 + 显式 play() 双保险（某些省电/低电量模式会忽略 autoplay 提示）
  videoEl.value?.play().catch(() => {})
  fallback = window.setTimeout(() => emit('done'), 4600)
})

onBeforeUnmount(() => window.clearTimeout(fallback))
</script>

<template>
  <div class="video-entrance">
    <video
      ref="videoEl"
      class="video-entrance__video"
      src="/logo-enter.mp4"
      autoplay
      muted
      playsinline
      preload="auto"
      @ended="onEnded"
      @error="onError"
    ></video>
  </div>
</template>

<style scoped>
.video-entrance {
  position: fixed;
  inset: 0;
  z-index: 9999;
  /* 视频加载/间隙期的底色（若视频是浅色主题可改成 #ffffff） */
  background: #0a0a0f;
  overflow: hidden;
  animation: videoEntranceFadeIn 0.4s ease;
}
.video-entrance__video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
@keyframes videoEntranceFadeIn {
  from { opacity: 0; }
  to   { opacity: 1; }
}
</style>
