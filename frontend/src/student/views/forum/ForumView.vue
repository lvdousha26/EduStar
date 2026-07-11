<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotSquare, View, Plus, Search, Collection, Reading, Share, QuestionFilled, More } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const router = useRouter()

const posts = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = reactive({ pageNo: 1, pageSize: 10 })
const filters = reactive({ keyword: '', category: '', sort: 'latest' })

const categories = [
  { label: '全部', value: '', icon: Collection, color: '#6366f1' },
  { label: '学习交流', value: 'study', icon: Reading, color: '#3b82f6' },
  { label: '经验分享', value: 'share', icon: Share, color: '#10b981' },
  { label: '问题求助', value: 'question', icon: QuestionFilled, color: '#f59e0b' },
  { label: '其他', value: 'general', icon: More, color: '#8b5cf6' },
]

const categoryTagMap = {
  study: { label: '学习交流', class: 'tag-study' },
  share: { label: '经验分享', class: 'tag-share' },
  question: { label: '问题求助', class: 'tag-question' },
  general: { label: '其他', class: 'tag-general' },
}

const activeIndex = ref(0)
const sliderStyle = ref({})

function updateSlider(index) {
  activeIndex.value = index
  nextTick(() => {
    const bar = document.querySelector('.category-bar')
    const tab = bar?.querySelectorAll('.category-tab')[index]
    if (tab) {
      const barRect = bar.getBoundingClientRect()
      const tabRect = tab.getBoundingClientRect()
      const color = categories[index].color
      sliderStyle.value = {
        width: tabRect.width + 'px',
        transform: `translateX(${tabRect.left - barRect.left}px)`,
        borderColor: color,
      }
    }
  })
}

function selectCategory(value, index) {
  filters.category = value
  pagination.pageNo = 1
  updateSlider(index)
  fetchPosts()
}

const visible = ref(false)
onMounted(() => {
  requestAnimationFrame(() => { visible.value = true })
  updateSlider(0)
  fetchPosts()
})

async function fetchPosts() {
  loading.value = true
  try {
    const params = { pageNo: pagination.pageNo, pageSize: pagination.pageSize, sort: filters.sort }
    if (filters.keyword) params.keyword = filters.keyword
    if (filters.category) params.category = filters.category
    const res = await request.get('/forum/posts', { params })
    posts.value = res.data.records || []
    total.value = res.data.total || 0
  } catch {
    // 错误已在拦截器中处理
  } finally {
    loading.value = false
  }
}

function handleSearch() { pagination.pageNo = 1; fetchPosts() }
function handlePageChange(page) { pagination.pageNo = page; fetchPosts() }
function goToDetail(id) { router.push(`/student/forum/${id}`) }
function goToCreate() { router.push('/student/forum/create') }
function formatTime(time) { if (!time) return ''; return time.replace('T', ' ').substring(0, 16) }
</script>

<template>
  <div :class="['forum-page', { visible }]">
    <div class="forum-header">
      <div class="header-left">
        <h2 class="forum-title">学习论坛</h2>
        <span v-if="total" class="post-count">共 {{ total }} 篇帖子</span>
      </div>
      <el-button class="publish-btn" :icon="Plus" @click="goToCreate">发布帖子</el-button>
    </div>

    <div class="category-bar">
      <div class="slider" :style="sliderStyle" />
      <div
        v-for="(cat, index) in categories"
        :key="cat.value"
        :data-cat="cat.value"
        :class="['category-tab', { active: filters.category === cat.value }]"
        @click="selectCategory(cat.value, index)"
      >
        <span class="cat-icon" :style="{ background: cat.color }">
          <el-icon :size="18" color="#fff"><component :is="cat.icon" /></el-icon>
        </span>
        <span class="cat-label">{{ cat.label }}</span>
      </div>
    </div>

    <div class="filter-bar glass-card">
      <el-input v-model="filters.keyword" placeholder="搜索帖子标题..." clearable :prefix-icon="Search" class="search-input" @keyup.enter="handleSearch" @clear="handleSearch" />
      <div class="sort-group">
        <span :class="['sort-btn', { active: filters.sort === 'latest' }]" @click="filters.sort = 'latest'; handleSearch()">最新</span>
        <span :class="['sort-btn', { active: filters.sort === 'hot' }]" @click="filters.sort = 'hot'; handleSearch()">最热</span>
      </div>
    </div>

    <div v-loading="loading" class="post-list">
      <div v-if="posts.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无帖子，快来发布第一篇吧" />
      </div>
      <div v-for="item in posts" :key="item.id" class="post-card glass-card" @click="goToDetail(item.id)">
        <div class="post-top">
          <div class="post-badges">
            <span v-if="item.isPinned" class="pinned-badge">置顶</span>
            <span v-if="item.category" :class="['category-badge', categoryTagMap[item.category]?.class || 'tag-general']">{{ categoryTagMap[item.category]?.label || item.category }}</span>
          </div>
          <h3 class="post-title">{{ item.title }}</h3>
        </div>
        <div class="post-bottom">
          <div class="post-author">
            <el-avatar :src="item.authorAvatarUrl" :size="24" />
            <span class="author-name">{{ item.authorName }}</span>
          </div>
          <div class="post-stats">
            <span class="stat"><el-icon :size="14"><ChatDotSquare /></el-icon>{{ item.commentCount }}</span>
            <span class="stat"><el-icon :size="14"><View /></el-icon>{{ item.viewCount }}</span>
            <span class="post-time">{{ formatTime(item.createTime) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div v-if="total > pagination.pageSize" class="pagination-wrap">
      <el-pagination v-model:current-page="pagination.pageNo" :page-size="pagination.pageSize" :total="total" layout="total, prev, pager, next" @current-change="handlePageChange" />
    </div>
  </div>
</template>

<style scoped>
.forum-page {
  padding: 28px 32px;
  max-width: 960px;
  margin: 0 auto;
  opacity: 0;
  transform: translateY(12px);
  transition: opacity 0.5s ease, transform 0.5s ease;
}
.forum-page.visible {
  opacity: 1;
  transform: translateY(0);
}

.forum-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}
.header-left { display: flex; align-items: baseline; gap: 14px; }
.forum-title { font-size: 24px; font-weight: 700; color: var(--color-text-primary); margin: 0; letter-spacing: -0.3px; }
.post-count { font-size: 13px; color: var(--color-text-secondary); }
.publish-btn { background: var(--color-primary); border: none; color: #fff; border-radius: 0.5rem; font-weight: 500; padding: 9px 22px; font-size: 14px; }
.publish-btn:hover { opacity: 0.88; color: #fff; }

/* 分类栏 + 滑块 */
.category-bar {
  position: relative;
  display: flex;
  gap: 8px;
  padding: 8px;
  margin-bottom: 20px;
  border-radius: 14px;
  flex-wrap: wrap;
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(0, 0, 0, 0.04);
}
.slider {
  position: absolute;
  top: 8px;
  height: calc(100% - 16px);
  background: #fff;
  border: 2px solid #6366f1;
  border-radius: 10px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1), transform 0.3s cubic-bezier(0.4, 0, 0.2, 1), border-color 0.3s ease;
  z-index: 0;
  pointer-events: none;
}
.category-tab {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 20px;
  border-radius: 10px;
  cursor: pointer;
  white-space: nowrap;
  flex: 1;
  min-width: 100px;
  justify-content: center;
  background: transparent;
}
.cat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  flex-shrink: 0;
}
.cat-label { font-size: 14px; font-weight: 500; color: var(--color-text-primary); }

/* 搜索排序 */
.filter-bar { display: flex; align-items: center; gap: 16px; padding: 14px 18px; margin-bottom: 16px; border-radius: var(--radius-card); backdrop-filter: var(--blur); -webkit-backdrop-filter: var(--blur); }
.search-input { flex: 1; max-width: 340px; }
.sort-group { display: flex; gap: 2px; margin-left: auto; background: var(--bg-page); border-radius: 8px; padding: 3px; }
.sort-btn { padding: 6px 16px; font-size: 13px; color: var(--color-text-secondary); border-radius: 6px; cursor: pointer; }
.sort-btn.active { background: #fff; color: var(--color-text-primary); font-weight: 500; }

/* 帖子列表 */
.post-list { display: flex; flex-direction: column; gap: 10px; }
.empty-state { padding: 80px 0; }
.post-card { padding: 20px 24px; cursor: pointer; border-radius: var(--radius-card); backdrop-filter: var(--blur); -webkit-backdrop-filter: var(--blur); }
.post-top { margin-bottom: 14px; }
.post-badges { display: flex; gap: 6px; margin-bottom: 10px; }
.pinned-badge { display: inline-flex; align-items: center; padding: 2px 10px; font-size: 11px; font-weight: 600; color: #fff; background: var(--color-danger); border-radius: 5px; }
.category-badge { display: inline-flex; align-items: center; padding: 3px 12px; font-size: 11px; border-radius: 5px; font-weight: 500; }
.tag-study { background: #eff6ff; color: #3b82f6; }
.tag-share { background: #ecfdf5; color: #10b981; }
.tag-question { background: #fffbeb; color: #f59e0b; }
.tag-general { background: #f5f3ff; color: #8b5cf6; }
.post-title { font-size: 16px; font-weight: 600; color: var(--color-text-primary); margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; line-height: 1.4; }
.post-bottom { display: flex; align-items: center; justify-content: space-between; }
.post-author { display: flex; align-items: center; gap: 10px; }
.author-name { font-size: 13px; color: var(--color-text-secondary); font-weight: 500; }
.post-stats { display: flex; align-items: center; gap: 16px; font-size: 13px; color: var(--color-text-placeholder); }
.stat { display: flex; align-items: center; gap: 4px; }
.post-time { font-size: 12px; color: var(--color-text-placeholder); }
.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }

/* 帖子卡片可点击，hover变灰；筛选栏保持原色 */
.post-card:hover { transform: none !important; box-shadow: var(--shadow-card) !important; background: #f5f5f5; }
.filter-bar:hover { transform: none !important; box-shadow: var(--shadow-card) !important; }
</style>
