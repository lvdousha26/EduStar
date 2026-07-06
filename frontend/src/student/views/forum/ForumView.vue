<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotSquare, View, Plus, Search } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const router = useRouter()

const posts = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = reactive({ pageNo: 1, pageSize: 10 })
const filters = reactive({ keyword: '', category: '', sort: 'latest' })

const categories = [
  { label: '全部', value: '', icon: 'Collection' },
  { label: '学习交流', value: 'study', icon: 'Reading' },
  { label: '经验分享', value: 'share', icon: 'Share' },
  { label: '问题求助', value: 'question', icon: 'QuestionFilled' },
  { label: '其他', value: 'general', icon: 'More' },
]

const categoryTagMap = {
  study: { type: '', label: '学习交流', class: 'tag-study' },
  share: { type: '', label: '经验分享', class: 'tag-share' },
  question: { type: '', label: '问题求助', class: 'tag-question' },
  general: { type: '', label: '其他', class: 'tag-general' },
}

function selectCategory(value) {
  filters.category = value
  pagination.pageNo = 1
  fetchPosts()
}

async function fetchPosts() {
  loading.value = true
  try {
    const params = {
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
      sort: filters.sort,
    }
    if (filters.keyword) params.keyword = filters.keyword
    if (filters.category) params.category = filters.category

    const res = await request.get('/forum/posts', { params })
    posts.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNo = 1
  fetchPosts()
}

function handlePageChange(page) {
  pagination.pageNo = page
  fetchPosts()
}

function goToDetail(id) {
  router.push(`/student/forum/${id}`)
}

function goToCreate() {
  router.push('/student/forum/create')
}

function formatTime(time) {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 16)
}

onMounted(() => {
  fetchPosts()
})
</script>

<template>
  <div class="forum-page">
    <!-- 顶部标题栏 -->
    <div class="forum-header">
      <div class="header-left">
        <h2 class="forum-title">学习论坛</h2>
        <span v-if="total" class="post-count">共 {{ total }} 篇帖子</span>
      </div>
      <el-button class="publish-btn" :icon="Plus" @click="goToCreate">发布帖子</el-button>
    </div>

    <!-- 分类标签栏 -->
    <div class="category-bar">
      <span
        v-for="cat in categories"
        :key="cat.value"
        :class="['category-tab', { active: filters.category === cat.value }]"
        @click="selectCategory(cat.value)"
      >
        <el-icon :size="16"><component :is="cat.icon" /></el-icon>
        <span>{{ cat.label }}</span>
      </span>
    </div>

    <!-- 搜索与排序 -->
    <div class="filter-bar glass-card">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索帖子标题..."
        clearable
        :prefix-icon="Search"
        class="search-input"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <div class="sort-group">
        <span
          :class="['sort-btn', { active: filters.sort === 'latest' }]"
          @click="filters.sort = 'latest'; handleSearch()"
        >最新</span>
        <span
          :class="['sort-btn', { active: filters.sort === 'hot' }]"
          @click="filters.sort = 'hot'; handleSearch()"
        >最热</span>
      </div>
    </div>

    <!-- 帖子列表 -->
    <div v-loading="loading" class="post-list">
      <div v-if="posts.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无帖子，快来发布第一篇吧" />
      </div>

      <div
        v-for="item in posts"
        :key="item.id"
        class="post-card glass-card"
        @click="goToDetail(item.id)"
      >
        <div class="post-top">
          <div class="post-title-row">
            <span v-if="item.isPinned" class="pinned-badge">置顶</span>
            <span
              v-if="item.category"
              :class="['category-badge', categoryTagMap[item.category]?.class || 'tag-general']"
            >
              {{ categoryTagMap[item.category]?.label || item.category }}
            </span>
            <h3 class="post-title">{{ item.title }}</h3>
          </div>
        </div>

        <div class="post-bottom">
          <div class="post-author">
            <el-avatar :src="item.authorAvatarUrl" :size="22" />
            <span class="author-name">{{ item.authorName }}</span>
          </div>
          <div class="post-stats">
            <span class="stat">
              <el-icon :size="14"><ChatDotSquare /></el-icon>
              {{ item.commentCount }}
            </span>
            <span class="stat">
              <el-icon :size="14"><View /></el-icon>
              {{ item.viewCount }}
            </span>
            <span class="post-time">{{ formatTime(item.createTime) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div v-if="total > pagination.pageSize" class="pagination-wrap">
      <el-pagination
        v-model:current-page="pagination.pageNo"
        :page-size="pagination.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<style scoped>
.forum-page {
  padding: 24px 28px;
  max-width: 960px;
  margin: 0 auto;
}

/* 顶部 */
.forum-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.forum-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0;
}

.post-count {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.publish-btn {
  background: var(--color-primary);
  border: none;
  color: #fff;
  border-radius: 0.5rem;
  font-weight: 500;
  padding: 8px 20px;
  transition: opacity var(--transition-fast);
}

.publish-btn:hover {
  opacity: 0.85;
  color: #fff;
}

/* 分类标签栏 */
.category-bar {
  display: flex;
  gap: 4px;
  margin-bottom: 16px;
  padding: 4px;
  background: var(--bg-page);
  border-radius: 10px;
}

.category-tab {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  font-size: 14px;
  color: var(--color-text-secondary);
  border-radius: 8px;
  cursor: pointer;
  transition: all var(--transition-fast);
  white-space: nowrap;
}

.category-tab:hover {
  background: #fff;
  color: var(--color-text-primary);
}

.category-tab.active {
  background: #fff;
  color: var(--color-text-primary);
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
}

/* 搜索排序栏 */
.filter-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px;
  margin-bottom: 16px;
  border-radius: var(--radius-card);
}

.search-input {
  flex: 1;
  max-width: 320px;
}

.sort-group {
  display: flex;
  gap: 2px;
  margin-left: auto;
}

.sort-btn {
  padding: 6px 14px;
  font-size: 13px;
  color: var(--color-text-secondary);
  border-radius: 6px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.sort-btn:hover {
  background: var(--bg-page);
}

.sort-btn.active {
  background: var(--bg-page);
  color: var(--color-text-primary);
  font-weight: 500;
}

/* 帖子列表 */
.post-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.empty-state {
  padding: 80px 0;
}

.post-card {
  padding: 18px 22px;
  cursor: pointer;
  border-radius: var(--radius-card);
}

.post-top {
  margin-bottom: 12px;
}

.post-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.pinned-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  background: var(--color-danger);
  border-radius: 4px;
  flex-shrink: 0;
}

.category-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 10px;
  font-size: 11px;
  border-radius: 4px;
  flex-shrink: 0;
  font-weight: 500;
}

.tag-study { background: #e8f4fd; color: #409eff; }
.tag-share { background: #eafaee; color: #67c23a; }
.tag-question { background: #fef0e6; color: #e6a23c; }
.tag-general { background: #f0f0f0; color: #909399; }

.post-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.post-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.post-author {
  display: flex;
  align-items: center;
  gap: 8px;
}

.author-name {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.post-stats {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 13px;
  color: var(--color-text-placeholder);
}

.stat {
  display: flex;
  align-items: center;
  gap: 4px;
}

.post-time {
  font-size: 12px;
  color: var(--color-text-placeholder);
}

/* 分页 */
.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}
</style>
