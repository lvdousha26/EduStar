<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Star, Clock, User, Collection, Trophy, Reading, Folder, VideoPlay, Document } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const route = useRoute()
const router = useRouter()

const courseId = computed(() => route.params.id)
const course = ref(null)
const chapters = ref([])
const hasChallenges = ref(false)
const loading = ref(true)
const expandedChapters = ref({})
const isFavorited = ref(false)
const favToggling = ref(false)

function toggleChapter(ch) {
  if (expandedChapters.value[ch.id]) {
    delete expandedChapters.value[ch.id]
    expandedChapters.value = { ...expandedChapters.value }
  } else {
    expandedChapters.value = { ...expandedChapters.value, [ch.id]: true }
  }
}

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
    // 记录浏览
    request.post('/user-center/history/record', {
      targetType: 'course',
      targetId: Number(courseId.value),
    }, { silent: true }).catch(() => {})
    // 查询收藏状态
    request.get('/user-center/favorites/check', {
      params: { targetType: 'course', targetId: courseId.value },
    }).then(res => { isFavorited.value = res.data?.favorited || false }).catch(() => {})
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

async function toggleFavorite() {
  if (favToggling.value) return
  favToggling.value = true
  try {
    const res = await request.post('/user-center/favorites/toggle', {
      targetType: 'course',
      targetId: Number(courseId.value),
    })
    isFavorited.value = res.data?.favorited || false
  } catch { /* 静默处理 */ }
  finally { favToggling.value = false }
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
        <div class="hero-cover" :style="course.coverImage ? {} : { background: getCoverColor(course.id) }">
          <img v-if="course.coverImage" :src="course.coverImage" class="hero-cover-img" />
          <el-icon v-else :size="56" color="rgba(255,255,255,0.7)"><Reading /></el-icon>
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
          <el-button
            class="fav-btn"
            :class="{ 'is-fav': isFavorited }"
            :loading="favToggling"
            :icon="Star"
            size="small"
            round
            @click.stop="toggleFavorite"
          >
            {{ isFavorited ? '已收藏' : '收藏' }}
          </el-button>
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
              <div v-for="(ch, i) in chapters" :key="ch.id" class="chapter-block">
                <div class="chapter-item"
                  :class="{ expandable: ch.content || ch.videoUrl }"
                  @click="toggleChapter(ch)">
                  <span class="chapter-icon">
                    <el-icon v-if="ch.videoUrl"><VideoPlay /></el-icon>
                    <el-icon v-else-if="ch.content"><Document /></el-icon>
                    <el-icon v-else><Folder /></el-icon>
                  </span>
                  <span class="chapter-name">{{ ch.chapterName }}</span>
                  <span class="chapter-tags">
                    <span v-if="ch.content" class="tag-text">图文</span>
                    <span v-if="ch.videoUrl" class="tag-video">视频</span>
                  </span>
                  <span v-if="ch.content || ch.videoUrl" class="expand-arrow">
                    {{ expandedChapters[ch.id] ? '收起' : '展开' }}
                  </span>
                </div>

                <!-- 展开的内容 -->
                <div v-if="expandedChapters[ch.id]" class="chapter-detail">
                  <div v-if="ch.content" class="chapter-content">{{ ch.content }}</div>
                  <div v-if="ch.videoUrl" class="video-section">
                    <video :src="ch.videoUrl" controls
                      style="width: 100%; border-radius: 8px; max-height: 400px;">
                    </video>
                  </div>
                </div>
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
  overflow: hidden;
}

.hero-cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  position: absolute;
  top: 0; left: 0;
}

.hero-frost {
  position: absolute;
  inset: 0;
  background: rgba(255,255,255,0.25);
  backdrop-filter: blur(4px);
  -webkit-backdrop-filter: blur(4px);
}

.hero-cover {
  position: relative;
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

.chapter-block { border-bottom: 1px solid rgba(0,0,0,0.04); }
.chapter-block:last-child { border-bottom: none; }

.chapter-item {
  display: flex; align-items: center; gap: 10px; padding: 12px 8px;
  font-size: 14px; color: var(--color-text-primary); border-radius: 6px;
}
.chapter-item.expandable { cursor: pointer; }
.chapter-item.expandable:hover { background: rgba(0,0,0,0.02); }

.chapter-tags { display: flex; gap: 4px; }
.tag-text { font-size: 11px; color: #409eff; background: #ecf5ff; padding: 1px 8px; border-radius: 10px; }
.tag-video { font-size: 11px; color: #67c23a; background: #f0f9eb; padding: 1px 8px; border-radius: 10px; }
.expand-arrow { font-size: 12px; color: var(--color-text-secondary); margin-left: auto; flex-shrink: 0; }

.chapter-detail { padding: 0 8px 16px 8px; }
.chapter-content { font-size: 14px; line-height: 1.8; color: var(--color-text-secondary);
  padding: 12px 0; white-space: pre-wrap; }
.video-section { margin-top: 8px; }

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

.fav-btn {
  margin-top: 8px;
  transition: all 0.2s ease;
}

.fav-btn.is-fav {
  color: #e6a23c;
  border-color: #e6a23c;
}
</style>
