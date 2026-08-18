<script setup lang="ts">
import { ref, watch } from 'vue'

defineOptions({ name: 'AppSearchBox' })

const props = withDefaults(defineProps<{
  modelValue: string
  suggestions?: any[]
  loading?: boolean
  placeholder?: string
  emptyText?: string
  variant?: 'light' | 'white'
  buttonText?: string
  suggestLabel?: (item: any) => string
  suggestSub?: (item: any) => string
}>(), {
  suggestions: () => [],
  loading: false,
  placeholder: '搜索...',
  emptyText: '未找到相关结果',
  variant: 'light',
  buttonText: '搜索',
})

function itemLabel(item: any): string {
  if (props.suggestLabel) return props.suggestLabel(item)
  return item?.label ?? item?.title ?? item?.name ?? String(item)
}
function itemSub(item: any): string {
  return props.suggestSub ? props.suggestSub(item) : ''
}

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'search'): void
  (e: 'select', item: any): void
  (e: 'focus'): void
  (e: 'blur'): void
}>()

const focused = ref(false)
const showSuggest = ref(false)
// 用户点击某个联想项后置为 true，抑制下拉框再次弹出；再次输入时重置
const selected = ref(false)

function refreshShow() {
  const hasInput = props.modelValue.trim().length > 0
  const hasContent = props.suggestions.length > 0 || props.loading
  showSuggest.value = !selected.value && focused.value && hasInput && hasContent
}

watch([() => props.modelValue, () => props.loading, () => props.suggestions.length], refreshShow)

function onInput(e: Event) {
  selected.value = false
  emit('update:modelValue', (e.target as HTMLInputElement).value)
  focused.value = true
  refreshShow()
}

function onSelect(item: any) {
  selected.value = true
  showSuggest.value = false
  emit('select', item)
}

function onFocus() {
  focused.value = true
  emit('focus')
  refreshShow()
}

function onBlur() {
  focused.value = false
  emit('blur')
  // delay so a mousedown on a suggestion fires its select first
  setTimeout(() => { showSuggest.value = false }, 200)
}

function onEnter() {
  if (showSuggest.value) showSuggest.value = false
  emit('search')
}

function onSearchClick() {
  if (showSuggest.value) showSuggest.value = false
  emit('search')
}
</script>

<template>
  <div class="app-search-box" :class="`app-search-box--${variant}`">
    <div class="app-search-box__bar">
      <span class="app-search-box__icon">🔍</span>
      <input
        :value="modelValue"
        type="text"
        :placeholder="placeholder"
        @input="onInput"
        @focus="onFocus"
        @blur="onBlur"
        @keyup.enter="onEnter"
      />
      <button class="app-search-box__btn" type="button" @click="onSearchClick">{{ buttonText }}</button>
      <slot />
    </div>
    <div v-if="showSuggest" class="app-search-box__dropdown">
      <div v-if="loading" class="app-search-box__tip">搜索中...</div>
      <template v-else-if="suggestions.length > 0">
        <slot name="suggestions" :items="suggestions">
          <div
            v-for="item in suggestions"
            :key="item.id ?? itemLabel(item)"
            class="app-search-box__item"
            @mousedown.prevent="onSelect(item)"
          >
            <span class="app-search-box__item-title">{{ itemLabel(item) }}</span>
            <span v-if="itemSub(item)" class="app-search-box__item-sub">{{ itemSub(item) }}</span>
          </div>
        </slot>
      </template>
      <div v-else class="app-search-box__tip">{{ emptyText }}</div>
    </div>
  </div>
</template>

<style scoped>
.app-search-box { position: relative; width: 100%; }

.app-search-box__bar {
  display: flex; align-items: center; gap: 8px;
  padding: 4px 6px 4px 16px;
  border-radius: 999px;
  background: var(--bg-secondary, #F3F5FA);
  border: 1.5px solid var(--border, #E0E4EE);
  transition: border-color 0.2s;
}
.app-search-box--white .app-search-box__bar {
  background: var(--bg-primary, #FFF);
}
.app-search-box__bar:focus-within { border-color: var(--accent, #6366F1); }

.app-search-box__icon { font-size: 16px; color: var(--text-muted, #8A93A6); flex-shrink: 0; line-height: 1; }

.app-search-box__bar input {
  flex: 1; height: 34px; min-width: 0;
  background: transparent; border: none; outline: none;
  font-family: var(--font-sans, Inter); font-size: 14px; color: var(--text-primary, #1A1F36);
}
.app-search-box__bar input::placeholder { color: var(--text-muted, #8A93A6); }

.app-search-box__btn {
  padding: 9px 20px; border-radius: 999px;
  background: var(--accent, #6366F1); color: var(--text-inverse, #FFF);
  font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 600;
  border: none; cursor: pointer; white-space: nowrap; flex-shrink: 0;
  transition: opacity 0.15s;
}
.app-search-box__btn:hover { opacity: 0.9; }

.app-search-box__dropdown {
  position: absolute; top: calc(100% + 6px); left: 0; right: 0;
  background: var(--bg-primary, #FFF);
  border-radius: 12px; border: 1px solid var(--border, #E0E4EE);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  z-index: 200; max-height: 260px; overflow-y: auto; padding: 4px;
}

.app-search-box__item { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 9px 12px; border-radius: 8px; cursor: pointer; transition: background 0.1s; }
.app-search-box__item:hover { background: var(--accent-light, #E0E7FF); }
.app-search-box__item-title { font-family: var(--font-sans, Inter); font-size: 13px; font-weight: 500; color: var(--text-primary, #1A1F36); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.app-search-box__item-sub { font-family: var(--font-sans, Inter); font-size: 11px; color: var(--text-muted, #8A93A6); flex-shrink: 0; }

.app-search-box__tip { padding: 12px; font-size: 12px; color: var(--text-muted, #8A93A6); text-align: center; }
</style>
