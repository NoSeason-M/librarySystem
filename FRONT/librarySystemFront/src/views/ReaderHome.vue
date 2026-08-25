<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getHotBooks, getNewArrivals, getCategoryTree, searchBooks } from '../api/books'
import { listRecommendations } from '../api/recommendations'
import type { BookItem } from '../api/books'
import NotifBell from '../components/NotifBell.vue'
import AppLogo from '../components/AppLogo.vue'
import UserMenu from '../components/UserMenu.vue'
import AppSearchBox from '../components/AppSearchBox.vue'

const router = useRouter()
const route = useRoute()

// Nav
const realName = ref(localStorage.getItem('realName') || 'Reader')
const userInitials = ref(realName.value.charAt(0).toUpperCase())

// Search
const keyword = ref('')
const bookSuggestions = ref<any[]>([])
const suggestLoading = ref(false)
let searchTimer: ReturnType<typeof setTimeout> | null = null
const activeFilter = ref('all')
const filters = [
  { key: 'all', label: '全部' },
  { key: 'available', label: '可借' },
]

// Categories from API
interface CategoryItem {
  id: number
  name: string
  emoji: string
  children?: CategoryItem[]
}
const categories = ref<CategoryItem[]>([])

// Emoji map for top-level categories
const categoryEmojis: Record<string, string> = {
  '马克思主义、列宁主义、毛泽东思想、邓小平理论': '📕',
  '哲学、宗教': '💭',
  '社会科学总论': '📊',
  '政治、法律': '⚖️',
  '军事': '⚔️',
  '经济': '💰',
  '文化、科学、教育、体育': '📚',
  '语言、文字': '🔤',
  '文学': '📖',
  '艺术': '🎨',
  '历史、地理': '🏛️',
  '自然科学总论': '🔬',
  '数理科学和化学': '🧮',
  '天文学、地球科学': '🌍',
  '生物科学': '🧬',
  '医药、卫生': '🏥',
  '农业科学': '🌾',
  '工业技术': '⚙️',
  '交通运输': '🚗',
  '航空、航天': '🚀',
  '环境科学、安全科学': '🌿',
  '综合性图书': '📚',
}

const defaultEmojis = ['📕', '💭', '📊', '⚖️', '⚔️', '💰', '📚', '🔤', '📖', '🎨', '🏛️', '🔬', '🧮', '🌍', '🧬', '🏥', '🌾', '⚙️', '🚗', '🚀', '🌿', '📚']

// Books
const hotBooks = ref<BookItem[]>([])
const newBooks = ref<BookItem[]>([])
const recommendBooks = ref<any[]>([])
const loading = ref(true)

onMounted(async () => {
  try {
    const [hot, newArrivals, catTree, recommended] = await Promise.all([
      getHotBooks(4).catch(() => []),
      getNewArrivals(30, 4).catch(() => []),
      getCategoryTree().catch(() => []),
      listRecommendations().catch(() => []),
    ])
    hotBooks.value = hot.length > 0 ? hot : getDemoBooks()
    newBooks.value = newArrivals
    recommendBooks.value = recommended
    categories.value = buildCategoryList(catTree)
  } catch {
    hotBooks.value = getDemoBooks()
    categories.value = getDemoCategories()
  } finally {
    loading.value = false
  }

  // 从其他页点「分类」跳回时定位到分类区块。
  // 等 loading 关闭后的 DOM 更新 flush 完成再滚动，避免目标位置计算过早导致不生效；
  // 清理 URL 查询参数延迟到滚动动画启动之后，避免干扰平滑滚动。
  if (route.query.scrollTo === 'categories') {
    await nextTick()
    scrollToCategories()
    setTimeout(() => {
      if (route.path === '/home' && route.query.scrollTo === 'categories') {
        router.replace({ query: { ...route.query, scrollTo: undefined } })
      }
    }, 1500)
  }
})

function buildCategoryList(tree: any[]): CategoryItem[] {
  return tree.map((c, i) => ({
    id: c.id,
    name: c.name,
    emoji: categoryEmojis[c.name] || defaultEmojis[i % defaultEmojis.length] || '📚',
    children: c.children,
  }))
}

function getDemoBooks(): BookItem[] {
  return [
    { id: 1, isbn: '', title: 'The Great Gatsby', author: 'F. Scott Fitzgerald', coverUrl: null, publishDate: null, price: null, totalCopies: 5, availableCopies: 4, borrowCount: 128, rating: 4.5, summary: null, categoryName: null },
    { id: 2, isbn: '', title: 'To Kill a Mockingbird', author: 'Harper Lee', coverUrl: null, publishDate: null, price: null, totalCopies: 5, availableCopies: 2, borrowCount: 95, rating: 4.8, summary: null, categoryName: null },
    { id: 3, isbn: '', title: '1984', author: 'George Orwell', coverUrl: null, publishDate: null, price: null, totalCopies: 3, availableCopies: 0, borrowCount: 210, rating: 4.6, summary: null, categoryName: null },
    { id: 4, isbn: '', title: 'Pride and Prejudice', author: 'Jane Austen', coverUrl: null, publishDate: null, price: null, totalCopies: 4, availableCopies: 3, borrowCount: 67, rating: 4.7, summary: null, categoryName: null },
  ]
}

function getDemoCategories(): CategoryItem[] {
  return [
    { id: 9, name: '文学', emoji: '📖' },
    { id: 2, name: '哲学、宗教', emoji: '💭' },
    { id: 6, name: '经济', emoji: '💰' },
    { id: 18, name: '工业技术', emoji: '⚙️' },
    { id: 7, name: '文化、科学、教育、体育', emoji: '📚' },
    { id: 8, name: '语言、文字', emoji: '🔤' },
    { id: 10, name: '艺术', emoji: '🎨' },
    { id: 11, name: '历史、地理', emoji: '🏛️' },
  ]
}

function doSearch() {
  router.push({ path: '/books', query: { keyword: keyword.value } })
}

function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  const kw = keyword.value.trim()
  if (!kw) { bookSuggestions.value = []; return }
  suggestLoading.value = true
  searchTimer = setTimeout(async () => {
    try {
      const r = await searchBooks({ keyword: kw, page: 1, size: 6 })
      bookSuggestions.value = r.records || []
    } catch { bookSuggestions.value = [] } finally { suggestLoading.value = false }
  }, 300)
}

function selectBookSuggestion(b: any) {
  if (searchTimer) clearTimeout(searchTimer)
  goToDetail(b.id)
}

watch(keyword, () => onSearchInput())

onUnmounted(() => { if (searchTimer) clearTimeout(searchTimer) })

function goToCategory(catId: number) {
  router.push({ path: '/books', query: { categoryId: catId } })
}

function goToDetail(bookId: number) {
  router.push(`/books/${bookId}`)
}

function goToDashboard() {
  router.push('/reader')
}

function scrollToCategories() {
  document.querySelector('.categories-section')?.scrollIntoView({ behavior: 'smooth' })
}

function goToCategories() {
  if (route.path === '/home') {
    scrollToCategories()
  } else {
    router.push({ path: '/home', query: { scrollTo: 'categories' } })
  }
}

function goToSearch() {
  router.push({ path: '/books' })
}

function goToSearchByFilter(filter: string) {
  if (filter === 'available') {
    router.push({ path: '/books', query: { availableOnly: 'true' } })
  } else {
    router.push({ path: '/books' })
  }
}
</script>

<template>
  <div class="reader-home">
    <!-- Nav Bar -->
    <nav class="nav">
      <span class="nav__logo"><AppLogo /> LibraryOS</span>
      <div class="nav__links">
        <span class="nav__link nav__link--active">首页</span>
        <span class="nav__link" @click="goToCategories">分类</span>
        <span class="nav__link" @click="goToSearch">浏览</span>
        <span class="nav__link" @click="goToDashboard">个人中心</span>
      </div>
      <div class="nav__user">
        <NotifBell />
        <span class="nav__username">{{ realName }}</span>
        <UserMenu :initials="userInitials" />
      </div>
    </nav>

    <!-- Hero Section -->
    <section class="hero">
      <h1 class="hero__title">想找什么书？</h1>
      <p class="hero__sub">从海量馆藏中搜索你心仪的图书</p>

      <!-- Search Bar (pill, typeahead) -->
      <div class="hero-search">
        <AppSearchBox
          v-model="keyword"
          variant="white"
          :suggestions="bookSuggestions"
          :loading="suggestLoading"
          placeholder="按书名、作者或ISBN搜索..."
          empty-text="未找到相关图书"
          :suggest-label="(b: any) => b.title"
          :suggest-sub="(b: any) => b.author + (b.isbn ? ' · ' + b.isbn : '')"
          @select="selectBookSuggestion"
          @search="doSearch"
        />
      </div>

      <!-- Quick Filters -->
      <div class="quick-filters">
        <div
          v-for="f in filters"
          :key="f.key"
          :class="['filter-chip', { 'filter-chip--active': activeFilter === f.key }]"
          @click="activeFilter = f.key; goToSearchByFilter(f.key)"
        >
          {{ f.label }}
        </div>
      </div>
    </section>

    <!-- Categories Section -->
    <section class="categories-section">
      <div class="section-header">
        <h2 class="section-title">按分类浏览</h2>
        <a class="section-viewall" @click="goToSearch">查看全部 →</a>
      </div>
      <div class="category-grid">
        <div
          v-for="cat in categories.slice(0, 8)"
          :key="cat.id"
          class="category-card"
          @click="goToCategory(cat.id)"
        >
          <span class="category-emoji">{{ cat.emoji }}</span>
          <span class="category-label">{{ cat.name.length > 8 ? cat.name.slice(0, 7) + '…' : cat.name }}</span>
        </div>
      </div>
    </section>

    <!-- Recommended Books Section -->
    <section v-if="recommendBooks.length > 0" class="hot-section">
      <div class="section-header">
        <h2 class="section-title">⭐ 馆方推荐</h2>
      </div>

      <div class="book-grid">
        <div v-for="rec in recommendBooks" :key="rec.id" class="book-card" @click="goToDetail(rec.bookInfoId)">
          <div class="book-cover">
            <span class="book-cover-icon">📖</span>
          </div>
          <div class="book-info">
            <h3 class="book-title" :title="rec.title">{{ rec.title }}</h3>
            <p class="book-author" :title="rec.author">{{ rec.author }}</p>
            <div class="book-meta">
              <span class="book-tag book-tag--warning">评分 {{ rec.rating ?? '–' }}</span>
              <span :class="['book-tag', rec.availableCopies > 0 ? 'book-tag--success' : 'book-tag--danger']">
                可借 {{ rec.availableCopies }}/{{ rec.totalCopies }}
              </span>
            </div>
            <p v-if="rec.remark" class="book-remark" :title="rec.remark">{{ rec.remark }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- Hot Books Section -->
    <section class="hot-section">
      <div class="section-header">
        <h2 class="section-title">🔥 本周热门</h2>
        <a class="section-viewall" @click="goToSearch">查看全部 →</a>
      </div>

      <div v-if="loading" class="loading-msg">正在加载图书...</div>

      <div v-if="!loading" class="book-grid">
        <div v-for="book in hotBooks" :key="book.id" class="book-card" @click="goToDetail(book.id)">
          <div class="book-cover">
            <span class="book-cover-icon">📖</span>
          </div>
          <div class="book-info">
            <h3 class="book-title" :title="book.title">{{ book.title }}</h3>
            <p class="book-author" :title="book.author">{{ book.author }}</p>
            <div class="book-meta">
              <span class="book-tag book-tag--warning">评分 {{ book.rating ?? '–' }}</span>
              <span :class="['book-tag', book.availableCopies > 0 ? 'book-tag--success' : 'book-tag--danger']">
                可借 {{ book.availableCopies }}/{{ book.totalCopies }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.reader-home {
  width: 100%;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-page, #F3F5FA);
}

/* ===== Nav Bar ===== */
.nav {
  display: flex;
  align-items: center;
  gap: 32px;
  padding: 16px 40px;
  background: var(--bg-page, #E4E7F0);
  height: 68px;
  flex-shrink: 0;
  /* 顶栏下移留白；滚动时固定在顶部不被内容覆盖 */
  margin-top: 12px;
  position: sticky;
  top: 0;
  z-index: 50;
  /* 与页面同色的色带盖住下移产生的缝隙，内容不会从顶栏上方露出来 */
  box-shadow: 0 -12px 0 0 var(--bg-page);
}

.nav__logo {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary, #1A1F36);
  cursor: pointer;
}

.nav__links {
  display: flex;
  gap: 24px;
  flex: 1;
}

.nav__link {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 14px;
  color: var(--text-secondary, #5A6478);
  cursor: pointer;
  transition: color 0.15s;
}

.nav__link:hover,
.nav__link--active {
  color: var(--accent, #6366F1);
}

.nav__avatar {
  width: 36px;
  height: 36px;
  border-radius: 999px;
  background: var(--accent-light, #E0E7FF);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 13px;
  font-weight: 600;
  color: var(--accent, #6366F1);
  flex-shrink: 0;
  cursor: pointer;
}

.nav__user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.nav__username {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary, #5A6478);
}

/* ===== Hero Section ===== */
.hero {
  background: var(--bg-page, #E4E7F0);
  padding: 60px 80px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero__title {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 36px;
  font-weight: 700;
  color: var(--text-primary, #1A1F36);
  margin: 0;
}

.hero__sub {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 15px;
  color: var(--text-secondary, #5A6478);
  margin: 0;
}

/* Search Bar (pill, typeahead) */
.hero-search { width: 600px; max-width: 100%; }

/* Quick Filters */
.quick-filters {
  display: flex;
  gap: 8px;
}

.filter-chip {
  padding: 10px 16px;
  border-radius: var(--button-radius,999px);
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 13px;
  background: var(--bg-secondary, #F3F5FA);
  border: 1px solid var(--border, #E0E4EE);
  color: var(--text-secondary, #5A6478);
  cursor: pointer;
  transition: all 0.15s;
  user-select: none;
}

.filter-chip--active {
  background: var(--accent, #6366F1);
  border-color: var(--accent, #6366F1);
  color: var(--text-inverse, #FFFFFF);
  font-weight: 500;
}

.filter-chip:hover:not(.filter-chip--active) {
  border-color: var(--accent, #6366F1);
  color: var(--accent, #6366F1);
}

/* ===== Section Common ===== */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.section-title {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 20px;
  font-weight: 600;
  color: var(--text-primary, #1A1F36);
  margin: 0;
}

.section-viewall {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 13px;
  color: var(--accent, #6366F1);
  cursor: pointer;
  transition: opacity 0.15s;
}

.section-viewall:hover { opacity: 0.8; }

.loading-msg {
  padding: 40px;
  text-align: center;
  color: var(--text-muted, #8A93A6);
  font-size: 14px;
}

/* ===== Categories Section ===== */
.categories-section {
  padding: 40px 80px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.category-grid {
  display: flex;
  gap: 12px;
}

.category-card {
  width: 150px;
  height: 104px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 16px;
  background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%);
  border-radius: var(--card-radius, 16px);
  border: 1px solid var(--card-border, #F7FAFF); box-shadow: none;
  cursor: pointer;
  transition: box-shadow 0.15s, transform 0.15s;
}

.category-card:hover {
  box-shadow: 0 4px 12px rgba(0,0,0,0.06);
  transform: translateY(-1px);
}

.category-emoji {
  font-size: 28px;
  line-height: 1;
}

.category-label {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary, #1A1F36);
  text-align: center;
}

/* ===== Hot Books Section ===== */
.hot-section {
  padding: 0 80px 40px 80px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.book-grid {
  display: flex;
  gap: 16px;
}

.book-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
  background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%);
  border-radius: var(--card-radius, 16px);
  border: 1px solid var(--card-border, #F7FAFF); box-shadow: none;
  overflow: hidden;
  cursor: pointer;
  transition: box-shadow 0.15s, transform 0.15s;
  max-width: 308px;
}

.book-card:hover {
  box-shadow: 0 4px 12px rgba(0,0,0,0.08);
  transform: translateY(-2px);
}

.book-cover {
  height: 180px;
  background: var(--accent-light, #E0E7FF);
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px 14px 0 0;
}

.book-cover-icon {
  font-size: 36px;
  line-height: 1;
}

.book-info {
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.book-title {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #1A1F36);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.book-author {
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 12px;
  color: var(--text-secondary, #5A6478);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.book-meta {
  display: flex;
  gap: 12px;
  margin-top: 2px;
  flex-wrap: wrap;
}

.book-tag {
  padding: 3px 8px;
  border-radius: 999px;
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 11px;
  font-weight: 500;
  color: var(--text-inverse, #FFFFFF);
  line-height: 1.3;
}

.book-tag--warning { background: var(--warning, #FBBF24); }
.book-tag--success { background: var(--success, #34D399); }
.book-tag--danger { background: var(--danger, #F87171); }

.book-remark {
  margin: 4px 0 0;
  font-family: var(--font-sans, 'Inter', sans-serif);
  font-size: 11px;
  color: var(--text-muted, #8A93A6);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}</style>
