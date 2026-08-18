<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

const settingsCards = [
  { icon: 'U', title: '用户管理', desc: '创建、编辑和管理系统用户', color: '#6366F1', route: '/admin/settings/users', tags: ['创建', '编辑', '启用'] },
  { icon: 'R', title: '角色管理', desc: '配置角色和权限树', color: '#FBBF24', route: '/admin/settings/roles', tags: ['创建', '权限'] },
  { icon: 'M', title: '菜单管理', desc: '管理导航菜单和权限点', color: '#6366F1', route: '/admin/settings/menus', tags: ['添加', '编辑', '树形'] },
  { icon: 'C', title: '系统参数', desc: '配置借阅规则和系统设置', color: '#8A93A6', route: '/admin/settings/config', tags: ['编辑参数'] },
  { icon: 'D', title: '数据字典', desc: '管理字典条目和分类', color: '#34D399', route: '/admin/settings/dicts', tags: ['添加', '编辑'] },
  { icon: 'L', title: '操作日志', desc: '查看系统审计轨迹（只追加）', color: '#F87171', route: '/admin/settings/logs', tags: ['查看', '筛选'] },
  { icon: 'A', title: '公告管理', desc: '发布公告和通知', color: '#FBBF24', route: '/admin/settings/announcements', tags: ['创建', '发布', '置顶'] },
  { icon: 'B', title: '数据备份', desc: '手动备份、下载和恢复', color: '#6366F1', route: '/admin/settings/backup', tags: ['立即备份', '下载'] },
]

function goTo(card: any) {
  router.push(card.route)
}
</script>

<template>
  <div class="admin-settings">

    <main class="main">
      <div class="card-grid">
        <!-- Row 1 -->
        <div class="card-row">
          <div v-for="card in settingsCards.slice(0, 3)" :key="card.title" class="settings-card" @click="goTo(card)">
            <span class="card-icon" :style="{ color: card.color }">{{ card.icon }}</span>
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
            <div class="card-tags">
              <span v-for="tag in card.tags" :key="tag" class="card-tag">{{ tag }}</span>
            </div>
          </div>
        </div>
        <!-- Row 2 -->
        <div class="card-row">
          <div v-for="card in settingsCards.slice(3, 6)" :key="card.title" class="settings-card" @click="goTo(card)">
            <span class="card-icon" :style="{ color: card.color }">{{ card.icon }}</span>
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
            <div class="card-tags">
              <span v-for="tag in card.tags" :key="tag" class="card-tag">{{ tag }}</span>
            </div>
          </div>
        </div>
        <!-- Row 3 -->
        <div class="card-row">
          <div v-for="card in settingsCards.slice(6, 8)" :key="card.title" class="settings-card settings-card--half" @click="goTo(card)">
            <span class="card-icon" :style="{ color: card.color }">{{ card.icon }}</span>
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
            <div class="card-tags">
              <span v-for="tag in card.tags" :key="tag" class="card-tag">{{ tag }}</span>
            </div>
          </div>
          <div class="settings-card--empty"></div>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.admin-settings { display: flex; min-height: 100vh; flex: 1; width: 100%; background: var(--bg-page, #F3F5FA); }

.main { flex: 1; padding: 32px 40px; display: flex; flex-direction: column; gap: 24px; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.header__title { font-family: var(--font-sans, Inter); font-size: 24px; font-weight: 700; color: var(--text-primary, #1A1F36); margin: 0; }

.card-grid { display: flex; flex-direction: column; gap: 20px; }
.card-row { display: flex; gap: 20px; }

.settings-card {
  flex: 1;
  padding: 20px;
  background: linear-gradient(180deg, var(--card-bg-top, #E2E5EC) 0%, var(--card-bg-bottom, #EDEFF5) 100%);
  border-radius: var(--card-radius, 16px);
  border: 1px solid var(--card-border, #F7FAFF); box-shadow: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
  cursor: pointer;
  transition: box-shadow 0.15s, transform 0.15s;
  min-height: 140px;
}
.settings-card:hover {
  box-shadow: 0 4px 16px rgba(0,0,0,0.06);
  transform: translateY(-2px);
}
.settings-card--half { flex: 1; max-width: calc(50% - 10px); }
.settings-card--empty { flex: 1; max-width: calc(50% - 10px); }

.card-icon { font-family: var(--font-sans, Inter); font-size: 28px; font-weight: 700; height: 32px; }
.card-title { font-family: var(--font-sans, Inter); font-size: 15px; font-weight: 600; color: var(--text-primary, #1A1F36); margin: 0; }
.card-desc { font-family: var(--font-sans, Inter); font-size: 12px; color: var(--text-muted, #8A93A6); margin: 0; line-height: 1.4; }
.card-tags { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 4px; }
.card-tag { padding: 3px 8px; border-radius: 999px; background: var(--bg-secondary, #F3F5FA); font-family: var(--font-sans, Inter); font-size: 10px; font-weight: 500; color: var(--text-secondary, #5A6478); }</style>
