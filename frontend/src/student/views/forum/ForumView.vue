<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotSquare, View, Plus } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const router = useRouter()

const posts = ref([])
const loading = ref(false)
const total = ref(0)
const pagination = reactive({ pageNo: 1, pageSize: 10 })
const filters = reactive({ keyword: '', category: '', sort: 'latest' })

const categoryOptions = [
  { label: '全部', value: '' },
  { label: '学习交流', value: 'study' },
  { label: '经验分享', value: 'share' },
  { label: '问题求助', value: 'question' },
  { label: '其他', value: 'general' },
]

const categoryTagMap = {
  study: { type: 'primary', label: '学习交流' },
  share: { type: 'success', label: '经验分享' },
  question: { type: 'warning', label: '问题求助' },
  general: { type: 'info', label: '其他' },
}

async function fetchPosts() {
  loading.value = true
  try {
    const res = await request.get('/forum/posts', { params: {
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
      keyword: filters.keyword || undefined,
      category: filters.category || undefined,
      sort: filters.sort,
    }})
    posts.value = res.data.records
    total.value = res.data.total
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

onMounted(() => {
  fetchPosts()
})
</script>

<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">学习论坛</h2>
      <el-button class="publish-btn" :icon="Plus" @click="goToCreate">发布帖子</el-button>
    </div>

    <div class="filter-bar">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索标题..."
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="filters.category" placeholder="分类" clearable style="width: 140px" @change="handleSearch">
        <el-option v-for="opt in categoryOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
      </el-select>
      <div class="sort-tabs">
        <span :class="['sort-tab', { active: filters.sort === 'latest' }]" @click="filters.sort = 'latest'; handleSearch()">最新</span>
        <span :class="['sort-tab', { active: filters.sort === 'hot' }]" @click="filters.sort = 'hot'; handleSearch()">最热</span>
      </div>
      <el-button class="search-btn" @click="handleSearch">搜索</el-button>
    </div>

    <div v-loading="loading" class="post-list">
      <div v-if="posts.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无帖子" />
      </div>

      <div
        v-for="item in posts"
        :key="item.id"
        class="glass-card post-item"
        @click="goToDetail(item.id)"
      >
        <div class="post-header">
          <div class="post-title-row">
            <el-tag v-if="item.isPinned" type="danger" size="small" effect="dark">置顶</el-tag>
            <h3 class="post-title">{{ item.title }}</h3>
          </div>
          <el-tag :type="categoryTagMap[item.category]?.type || 'info'" size="small" effect="plain">
            {{ categoryTagMap[item.category]?.label || item.category }}
          </el-tag>
        </div>
        <div class="post-meta">
          <span class="meta-author">
            <el-avatar :src="item.authorAvatarUrl" :size="20" />
            {{ item.authorName }}
          </span>
          <span class="meta-stats">
            <span class="stat-item">
              <el-icon :size="14"><ChatDotSquare /></el-icon>
              {{ item.commentCount }}
            </span>
            <span class="stat-item">
              <el-icon :size="14"><View /></el-icon>
              {{ item.viewCount }}
            </span>
            <span class="meta-time">{{ item.createTime }}</span>
          </span>
        </div>
      </div>
    </div>

    <div v-if="total > pagination.pageSize" class="pagination-wrapper">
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
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.post-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.empty-state {
  padding: 60px 0;
}

.post-item {
  padding: 20px 24px;
  cursor: pointer;
  transition: all var(--transition-normal);
}

.post-item:hover {
  box-shadow: var(--shadow-card-hover);
}

.post-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.post-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.post-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.post-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.meta-author {
  display: flex;
  align-items: center;
  gap: 6px;
}

.meta-stats {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.meta-time {
  color: var(--color-text-placeholder);
}

.publish-btn,
.search-btn {
  background: #fff;
  border: 1px solid #ddd;
  color: #111;
  border-radius: 0.5rem;
  transition: background var(--transition-fast);
}

.publish-btn:hover,
.search-btn:hover {
  background: #f5f5f5;
  border-color: #ccc;
}

.sort-tabs {
  display: flex;
  gap: 4px;
}

.sort-tab {
  padding: 6px 16px;
  font-size: 13px;
  color: #555;
  border-radius: 0.5rem;
  cursor: pointer;
  transition: background 150ms;
}

.sort-tab:hover {
  background: #eee;
}

.sort-tab.active {
  background: #eee;
  color: #111;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
