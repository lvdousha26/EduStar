<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Star, Clock, User, Collection, Trophy, Reading, Folder } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const route = useRoute()
const router = useRouter()

const courseId = computed(() => route.params.id)
const course = ref(null)
const chapters = ref([])
const hasChallenges = ref(false)
const loading = ref(true)

async function fetchCourseDetail() {
  loading.value = true
  try {
    const [courseRes, chaptersRes, hasRes] = await Promise.all([
      request.get(`/courses/${courseId.value}`),
      request.get(`/courses/${courseId.value}/chapters`),
      request.get(`/courses/${courseId.value}/has-challenges`)
    ])
    course.value = courseRes.data
    chapters.value = chaptersRes.data || []
    hasChallenges.value = hasRes.data === true
  } catch {
    router.push('/student/courses')
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push('/student/courses')
}

function goToChallenges() {
  router.push(`/student/challenges?courseId=${courseId.value}`)
}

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
  return colorPool[(id || 0) % colorPool.length]
}

onMounted(fetchCourseDetail)
</script>

<template>
  <div v-loading="loading" class="course-detail">
    <!-- 返回按钮 -->
    <div class="back-bar">
      <el-button text :icon="ArrowLeft" @click="goBack">返回课程列表</el-button>
    </div>

    <template v-if="course">
      <!-- 课程头部信息 -->
      <div class="course-hero glass-card">
        <div class="hero-cover" :style="{ background: getCoverColor(course.id) }">
          <el-icon :size="56" color="rgba(255,255,255,0.7)"><Reading /></el-icon>
        </div>
        <div class="hero-info">
          <h1 class="hero-title">{{ course.name }}</h1>
          <div class="hero-meta">
            <span><el-icon><User /></el-icon> {{ course.realName || '未知教师' }}</span>
            <span><el-icon><Star /></el-icon> {{ course.credits }}学分</span>
            <span><el-icon><Clock /></el-icon> {{ course.hours }}课时</span>
            <span><el-icon><Collection /></el-icon> {{ course.studentCount || 0 }}人在学</span>
          </div>
          <div v-if="course.tags" class="hero-tags">
            <el-tag v-for="tag in course.tags.split(',').filter(Boolean)" :key="tag"
              size="small" round effect="plain" type="primary">
              {{ tag.trim() }}
            </el-tag>
          </div>
        </div>
      </div>

      <div class="detail-body">
        <!-- 左侧主内容 -->
        <div class="detail-main">
          <!-- 课程介绍 -->
          <section class="glass-card section-card">
            <h3 class="section-title">课程介绍</h3>
            <p class="description">{{ course.description || '暂无课程介绍' }}</p>
          </section>

          <!-- 课程目录 -->
          <section class="glass-card section-card">
            <h3 class="section-title">课程目录</h3>
            <div v-if="chapters.length > 0" class="chapter-list">
              <div v-for="(ch, i) in chapters" :key="ch.id" class="chapter-item">
                <span class="chapter-icon"><el-icon><Folder /></el-icon></span>
                <span class="chapter-name">{{ ch.chapterName }}</span>
              </div>
            </div>
            <p v-else class="placeholder-text">暂无课程章节</p>
          </section>
        </div>

        <!-- 右侧边栏 -->
        <div class="detail-sidebar">
          <!-- 课程信息卡片 -->
          <div class="glass-card sidebar-card">
            <h4 class="sidebar-title">课程信息</h4>
            <div class="info-list">
              <div class="info-row">
                <span class="info-label">学分</span>
                <span class="info-value">{{ course.credits || 0 }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">课时</span>
                <span class="info-value">{{ course.hours || 0 }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">学习人数</span>
                <span class="info-value">{{ course.studentCount || 0 }}</span>
              </div>
              <div class="info-row">
                <span class="info-label">创建时间</span>
                <span class="info-value">{{ course.createTime || '-' }}</span>
              </div>
            </div>
          </div>

          <!-- 配套闯关 -->
          <div class="glass-card sidebar-card">
            <h4 class="sidebar-title">
              <el-icon><Trophy /></el-icon> 配套闯关
            </h4>
            <template v-if="hasChallenges">
              <p class="challenge-desc">通过游戏化闯关巩固课程知识</p>
              <el-button type="primary" style="width: 100%" @click="goToChallenges">
                前往闯关学习
              </el-button>
            </template>
            <p v-else class="no-challenge">目前暂无相关练习</p>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.course-detail {
  padding: 20px 32px;
  max-width: 1100px;
  margin: 0 auto;
}

.back-bar {
  margin-bottom: 16px;
}

/* 课程头部 */
.course-hero {
  display: flex;
  padding: 0;
  overflow: hidden;
  margin-bottom: 24px;
}

.hero-cover {
  width: 220px;
  min-height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.hero-info {
  padding: 24px 28px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  flex: 1;
}

.hero-title {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin: 0 0 12px 0;
}

.hero-meta {
  display: flex;
  gap: 20px;
  align-items: center;
  flex-wrap: wrap;
  font-size: 14px;
  color: var(--color-text-secondary);
  margin-bottom: 12px;
}

.hero-meta span {
  display: flex;
  align-items: center;
  gap: 4px;
}

.hero-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

/* 主体布局 */
.detail-body {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 24px;
  align-items: start;
}

.detail-main {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 区块卡片 */
.section-card {
  padding: 24px;
  border-radius: var(--radius-card);
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 14px 0;
  padding-bottom: 10px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
}

.description {
  font-size: 15px;
  line-height: 1.8;
  color: var(--color-text-secondary);
  margin: 0;
  white-space: pre-wrap;
}

.chapter-list {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.chapter-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 8px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
  font-size: 14px;
  color: var(--color-text-primary);
  transition: background 0.2s;
}

.chapter-item:last-child { border-bottom: none; }
.chapter-item:hover { background: rgba(0, 0, 0, 0.02); border-radius: 6px; }

.chapter-icon {
  color: var(--color-primary);
  font-size: 16px;
  flex-shrink: 0;
}

.chapter-name {
  font-weight: 500;
}

.placeholder-text {
  color: var(--color-text-secondary);
  font-size: 14px;
  margin: 0;
}

/* 侧边栏 */
.sidebar-card {
  padding: 20px;
  border-radius: var(--radius-card);
  margin-bottom: 16px;
}

.sidebar-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 14px 0;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 6px;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
}

.info-label {
  color: var(--color-text-secondary);
}

.info-value {
  color: var(--color-text-primary);
  font-weight: 500;
}

.challenge-desc {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin: 0 0 12px 0;
}

.no-challenge {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin: 0;
  text-align: center;
  padding: 8px 0;
}

@media (max-width: 768px) {
  .course-hero { flex-direction: column; }
  .hero-cover { width: 100%; min-height: 140px; }
  .detail-body { grid-template-columns: 1fr; }
}
</style>
