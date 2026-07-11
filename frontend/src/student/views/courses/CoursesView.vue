<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Search, Refresh, Clock, Star } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const courses = ref([])
const keyword = ref('')
const activeTag = ref('')

async function fetchCourses() {
  loading.value = true
  try {
    const params = {}
    if (keyword.value) params.keyword = keyword.value
    if (activeTag.value) params.tag = activeTag.value
    const res = await request.get('/courses', { params })
    courses.value = res.data || []
  } catch {
    // 错误已在拦截器中处理
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  fetchCourses()
}

function handleReset() {
  keyword.value = ''
  fetchCourses()
}

function goToDetail(id) {
  router.push(`/student/course/${id}`)
}

// 封面渐变色池（无封面图时随机使用）
const colorPool = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
  'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
  'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
  'linear-gradient(135deg, #fccb90 0%, #d57eeb 100%)',
  'linear-gradient(135deg, #96fbc4 0%, #f9f586 100%)',
]

function getCoverColor(id) {
  return colorPool[id % colorPool.length]
}

onMounted(() => {
  const tagParam = route.query.tag
  if (tagParam) {
    activeTag.value = tagParam
    keyword.value = tagParam
  }
  fetchCourses()
})
</script>

<template>
  <div class="courses-page">
    <!-- 顶部标题 + 搜索 -->
    <div class="page-header">
      <div class="header-left">
        <h2>课程中心</h2>
        <p class="subtitle">探索丰富课程，开启学习之旅</p>
      </div>
      <div class="search-bar">
        <el-input v-model="keyword" placeholder="搜索课程名称、标签、教师..." clearable
          size="large" style="width: 360px" @keyup.enter="handleSearch">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" size="large" :icon="Search" @click="handleSearch">搜索</el-button>
        <el-button size="large" :icon="Refresh" @click="handleReset">重置</el-button>
      </div>
    </div>

    <!-- 课程卡片网格 -->
    <div v-loading="loading" class="courses-grid">
      <div v-for="course in courses" :key="course.id" class="course-card glass-card"
        @click="goToDetail(course.id)">
        <div class="card-cover" :style="course.coverImage ? {} : { background: getCoverColor(course.id) }">
          <img v-if="course.coverImage" :src="course.coverImage" class="cover-img" />
          <el-icon v-else :size="40" color="rgba(255,255,255,0.75)"><Reading /></el-icon>
        </div>
        <div class="card-body">
          <h4 class="card-title">{{ course.name }}</h4>
          <p class="card-meta">
            <el-icon :size="14"><User /></el-icon>
            <span>{{ course.realName || '未知教师' }}</span>
          </p>
          <div class="card-info">
            <span class="info-item">
              <el-icon :size="14"><Star /></el-icon> {{ course.credits }}学分
            </span>
            <span class="info-item">
              <el-icon :size="14"><Clock /></el-icon> {{ course.hours }}课时
            </span>
          </div>
          <div v-if="course.tags" class="card-tags">
            <span v-for="tag in course.tags.split(',').filter(Boolean).slice(0, 3)"
              :key="tag" class="tag">#{{ tag.trim() }}</span>
          </div>
        </div>
        <div class="card-footer">
          <el-button type="primary" size="small" round>开始学习</el-button>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="!loading && courses.length === 0" class="empty-state">
        <el-empty description="暂无课程" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.courses-page {
  padding: 24px 32px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 28px;
  flex-wrap: wrap;
  gap: 16px;
}

.header-left h2 {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 6px 0;
}

.header-left .subtitle {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
}

.search-bar {
  display: flex;
  gap: 10px;
  align-items: center;
}

.courses-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(270px, 1fr));
  gap: 20px;
  min-height: 200px;
}

.course-card {
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.course-card:hover {
  transform: translateY(-6px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.12);
  background: #f5f5f5;
}

.card-cover {
  position: relative;
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px 14px 0 0;
  overflow: hidden;
}

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.frost-overlay {
  position: absolute;
  inset: 0;
  background: rgba(255,255,255,0.25);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
}

.card-body {
  background: #fff;
  padding: 16px 18px;
  flex: 1;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 8px 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--color-text-secondary);
  margin: 0 0 10px 0;
}

.card-info {
  display: flex;
  gap: 16px;
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 10px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 4px;
}

.card-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.tag {
  font-size: 11px;
  color: var(--color-primary);
  background: rgba(64, 158, 255, 0.08);
  padding: 2px 8px;
  border-radius: 4px;
}

.card-footer {
  padding: 0 18px 16px;
}

.empty-state {
  grid-column: 1 / -1;
  display: flex;
  justify-content: center;
  padding: 60px 0;
}
</style>
