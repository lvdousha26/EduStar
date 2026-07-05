<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import LearningHeatmap from '@/shared/components/LearningHeatmap.vue'
import EduStarLogo from '@/shared/components/EduStarLogo.vue'
import {
  StarFilled, Clock, Unlock,
  Promotion, ArrowRight, ArrowLeft, Search,
  Lock, Document, Bell, Coin, Histogram, Medal, Cpu, Timer
} from '@element-plus/icons-vue'
import StatCard from '@/shared/components/StatCard.vue'
import CourseCard from '@/shared/components/CourseCard.vue'
import request from '@/shared/utils/request'

const router = useRouter()

// --- 区块1: Banner ---
const banners = [
  {
    id: 1, title: '开启你的编程之旅', subtitle: '从零开始学习 Python、数据结构、算法',
    bg: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    btn: '免费开始学习', link: '/student/courses',
  },
  {
    id: 2, title: 'AI 赋能智慧学习', subtitle: 'DeepSeek 大模型驱动的个性化助学体验',
    bg: 'linear-gradient(135deg, #11998e 0%, #38ef7d 100%)',
    btn: '了解 AI 助手', link: '/student/home',
  },
  {
    id: 3, title: '游戏化闯关挑战', subtitle: '闯关答题、金币激励、关卡解锁',
    bg: 'linear-gradient(135deg, #fc4a1a 0%, #f7b733 100%)',
    btn: '开始闯关', link: '/student/challenges',
  },
]
const displayBanners = computed(() => {
  const last = banners[banners.length - 1]
  const first = banners[0]
  return [last, ...banners, first]
})

const noTransition = ref(false)
const trackPosition = ref(1) // 初始为第一张真实幻灯片（displayBanners[1]）
const bannerIndex = computed(() => {
  if (trackPosition.value === 0) return banners.length - 1
  if (trackPosition.value === displayBanners.value.length - 1) return 0
  return trackPosition.value - 1
})

let bannerTimer = null
let snapTimer = null

function snapBanner() {
  if (trackPosition.value === 0) {
    noTransition.value = true
    trackPosition.value = banners.length
    requestAnimationFrame(() => { noTransition.value = false })
  } else if (trackPosition.value === displayBanners.value.length - 1) {
    noTransition.value = true
    trackPosition.value = 1
    requestAnimationFrame(() => { noTransition.value = false })
  }
  snapTimer = null
}

function resetAutoPlay() {
  clearInterval(bannerTimer)
  bannerTimer = setInterval(nextBanner, 5000)
}

function nextBanner() {
  if (snapTimer) return
  trackPosition.value++
  snapTimer = setTimeout(snapBanner, 850)
}
function prevBanner() {
  if (snapTimer) return
  trackPosition.value--
  snapTimer = setTimeout(snapBanner, 850)
}
function goBanner(i) {
  clearTimeout(snapTimer)
  snapTimer = null
  resetAutoPlay()
  noTransition.value = true
  trackPosition.value = i + 1
  requestAnimationFrame(() => { noTransition.value = false })
}

onMounted(() => { bannerTimer = setInterval(nextBanner, 5000); fetchNotices(); fetchAssets(); fetchPendingLevels(); fetchRecommendCourses(); fetchTrendCourses() })
onUnmounted(() => { clearInterval(bannerTimer); clearTimeout(snapTimer) })

// --- 区块2: 统计数据 ---
const userAssets = ref(null)

async function fetchAssets() {
  try {
    const res = await request.get('/challenges/assets')
    userAssets.value = res.data
  } catch {
    userAssets.value = null
  }
}

// --- 区块6: 待闯关提醒 ---
const pendingLevels = ref([])
const pendingLoading = ref(false)

async function fetchPendingLevels() {
  pendingLoading.value = true
  try {
    const res = await request.get('/challenges/map', { params: { courseId: 1 } })
    const chapters = res.data?.chapters || []
    const unlocked = []
    for (const ch of chapters) {
      for (const lv of ch.levels || []) {
        if (lv.status === 'UNLOCKED') unlocked.push(lv)
      }
    }
    pendingLevels.value = unlocked.slice(0, 5)
  } catch {
    pendingLevels.value = []
  } finally {
    pendingLoading.value = false
  }
}

// --- 区块3: 推荐Tab ---
const recommendTabs = ['最受欢迎', '最近上新', '与你匹配']
const activeRecommendTab = ref('最受欢迎')
const recommendCourses = ref([])
const recommendLoading = ref(false)

const colorPool = [
  'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
  'linear-gradient(135deg, #11998e 0%, #38ef7d 100%)',
  'linear-gradient(135deg, #fc4a1a 0%, #f7b733 100%)',
  'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
  'linear-gradient(135deg, #e040fb 0%, #ff6e40 100%)',
  'linear-gradient(135deg, #00bfa5 0%, #546e7a 100%)',
  'linear-gradient(135deg, #2e7d32 0%, #1565c0 100%)',
  'linear-gradient(135deg, #e65100 0%, #ff6d00 100%)',
  'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
  'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
  'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
  'linear-gradient(135deg, #fccb90 0%, #d57eeb 100%)',
]

function mapCourses(apiCourses) {
  return (apiCourses || []).map((c, i) => ({
    id: c.id,
    title: c.name,
    teacher: c.realName || '未知教师',
    rating: c.rating || 4.5,
    tags: (c.tags || '').split(',').filter(Boolean),
    coverColor: colorPool[i % colorPool.length],
  }))
}

async function fetchRecommendCourses() {
  recommendLoading.value = true
  try {
    const res = await request.get('/courses')
    const mapped = mapCourses(res.data || [])
    // 根据 tab 排序
    if (activeRecommendTab.value === '最近上新') {
      mapped.sort((a, b) => b.id - a.id)
    }
    recommendCourses.value = mapped.slice(0, 8)
  } catch {
    recommendCourses.value = []
  } finally {
    recommendLoading.value = false
  }
}

function goToCourse(id) {
  if (id) router.push(`/student/course/${id}`)
}

watch(activeRecommendTab, () => {
  fetchRecommendCourses()
})


// --- 区块4: 热门分类 ---
const categories = [
  { icon: 'Monitor', label: '编程', color: '#409eff' },
  { icon: 'Cpu', label: 'AI', color: '#67c23a' },
  { icon: 'DataBoard', label: '数据', color: '#e6a23c' },
  { icon: 'Finished', label: '数学', color: '#f56c6c' },
  { icon: 'Connection', label: '网络', color: '#909399' },
  { icon: 'Brush', label: '设计', color: '#8e44ad' },
  { icon: 'Notebook', label: '英语', color: '#2ecc71' },
]

// --- 区块5: 学习趋势 ---
const trendTabs = ['数据结构', 'AI热门', '编程实战']
const activeTrendTab = ref('数据结构')
const trendCourses = ref([])
const trendLoading = ref(false)

const trendKeywordMap = {
  '数据结构': '数据结构',
  'AI热门': 'AI',
  '编程实战': '编程',
}

async function fetchTrendCourses() {
  trendLoading.value = true
  try {
    const keyword = trendKeywordMap[activeTrendTab.value] || activeTrendTab.value
    const res = await request.get('/courses', { params: { keyword } })
    trendCourses.value = mapCourses(res.data || []).slice(0, 3)
  } catch {
    trendCourses.value = []
  } finally {
    trendLoading.value = false
  }
}

watch(activeTrendTab, () => {
  fetchTrendCourses()
})

// --- 区块8: 热力图 ---
function fmt(y, m, d) { return `${y}-${String(m + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}` }

const today = new Date()
const thisYear = today.getFullYear()
const thisMonth = today.getMonth()
const HEAT_MOCK = [
  3, 4, 2, 1, 0, 2, 3, 4, 3, 4,
  1, 0, 2, 4, 3, 4, 0, 1, 3, 4,
  2, 0, 4, 3, 2, 1, 0, 4, 3, 2,
  0,
]
const heatValues = Array.from({ length: 31 }, (_, i) => ({
  date: fmt(thisYear, thisMonth, i + 1),
  count: HEAT_MOCK[i] ?? 0,
}))


// --- 区块9: 最新公告 ---
const latestNotices = ref([])
const noticesLoading = ref(false)

async function fetchNotices() {
  noticesLoading.value = true
  try {
    const res = await request.get('/announcements', { params: { pageNo: 1, pageSize: 3 } })
    latestNotices.value = res.data.records || []
  } catch {
    latestNotices.value = []
  } finally {
    noticesLoading.value = false
  }
}
</script>

<template>
  <div class="home-page">

    <!-- 顶部 Logo -->
    <div class="home-logo">
      <EduStarLogo :size="36" style="color: #409eff;" />
      <span class="home-logo-text">EduStar</span>
    </div>

    <!-- 区块1: Banner 轮播 -->
    <section class="banner-section">
      <div class="banner-track" :class="{ 'no-transition': noTransition }" :style="{ transform: `translateX(-${trackPosition * 100}%)` }">
        <div
          v-for="(b, i) in displayBanners" :key="`${b.id}-${i}`"
          class="banner-slide" :style="{ background: b.bg }"
        >
          <div class="banner-content">
            <h1 class="banner-title">{{ b.title }}</h1>
            <p class="banner-sub">{{ b.subtitle }}</p>
            <el-button
              class="banner-btn"
              type="default"
              size="large" round
              @click="router.push(b.link)"
            >
              {{ b.btn }} <el-icon style="margin-left:4px"><ArrowRight /></el-icon>
            </el-button>
          </div>
        </div>
      </div>
      <!-- 箭头 -->
      <button class="banner-arrow left" @click="prevBanner"><el-icon :size="20"><ArrowLeft /></el-icon></button>
      <button class="banner-arrow right" @click="nextBanner"><el-icon :size="20"><ArrowRight /></el-icon></button>
      <!-- 圆点 -->
      <div class="banner-dots">
        <span
          v-for="(b, i) in banners" :key="b.id"
          :class="['dot', { active: i === bannerIndex }]"
          @click="goBanner(i)"
        />
      </div>
    </section>

    <!-- 区块2: 统计卡片行 -->
    <section class="stats-section">
      <StatCard :icon="Coin" label="累计金币" :value="userAssets?.totalCoins ?? 0" color="#e6a23c" />
      <StatCard :icon="Histogram" label="连续学习" :value="userAssets?.continuousDays ?? 0" unit="天" color="#f56c6c" />
      <StatCard :icon="Medal" label="通关关卡" :value="userAssets?.totalLevelsPassed ?? 0" color="#409eff" />
      <StatCard :icon="Cpu" label="AI已解锁" value="已解锁" color="#67c23a" />
      <StatCard :icon="Timer" label="本月时长" value="28" unit="h" color="#8e44ad" />
    </section>

    <!-- 区块3: 为你推荐 -->
    <section class="section">
      <div class="section-header">
        <h3 class="section-title">为你推荐</h3>
        <div class="tab-row">
          <span
            v-for="tab in recommendTabs" :key="tab"
            :class="['tab-item', { active: activeRecommendTab === tab }]"
            @click="activeRecommendTab = tab"
          >{{ tab }}</span>
        </div>
      </div>
      <div class="scroll-row" v-loading="recommendLoading">
        <div class="scroll-track" v-if="recommendCourses.length > 0">
          <CourseCard
            v-for="course in recommendCourses" :key="course.id"
            v-bind="course" @click="goToCourse(course.id)"
          />
          <CourseCard
            v-for="course in recommendCourses" :key="course.id + '-dup'"
            v-bind="course" @click="goToCourse(course.id)"
          />
        </div>
        <el-empty v-else description="暂无推荐课程" :image-size="60" />
      </div>
    </section>

    <!-- 区块4: 热门分类 -->
    <section class="section">
      <h3 class="section-title">热门分类</h3>
      <div class="category-grid">
        <div
          v-for="cat in categories" :key="cat.label"
          class="glass-card category-item"
        >
          <el-icon :size="28" :color="cat.color"><component :is="cat.icon" /></el-icon>
          <span class="category-label">{{ cat.label }}</span>
        </div>
      </div>
    </section>

    <!-- 区块5: 学习趋势 -->
    <section class="section">
      <div class="section-header">
        <h3 class="section-title">学习趋势</h3>
        <div class="tab-row">
          <span
            v-for="tab in trendTabs" :key="tab"
            :class="['tab-item', { active: activeTrendTab === tab }]"
            @click="activeTrendTab = tab"
          >{{ tab }}</span>
        </div>
      </div>
      <div class="trend-grid" v-loading="trendLoading">
        <CourseCard
          v-for="course in trendCourses" :key="course.id"
          v-bind="course" compact @click="goToCourse(course.id)"
        />
        <el-empty v-if="!trendLoading && trendCourses.length === 0" description="暂无课程" :image-size="60" />
      </div>
    </section>

    <!-- 区块6: 待闯关 + 待提交 -->
    <section class="two-col">
      <div class="glass-card two-col-card">
        <h4 class="card-heading">待闯关提醒</h4>
        <div class="task-list" v-loading="pendingLoading">
          <template v-if="pendingLevels.length > 0">
            <div v-for="level in pendingLevels" :key="level.levelId" class="task-item">
              <span class="task-icon unlock"><el-icon><Unlock /></el-icon></span>
              <div class="task-info">
                <p class="task-name">{{ level.levelName }}</p>
                <span class="task-status unlock-text">可挑战 · +{{ level.coinReward }}金币</span>
              </div>
              <el-button size="small" type="primary" plain @click="router.push(`/student/challenges/${level.levelId}`)">去闯关</el-button>
            </div>
          </template>
          <p v-else class="task-empty">暂无待闯关关卡</p>
        </div>
      </div>
      <div class="glass-card two-col-card">
        <h4 class="card-heading">待提交作业</h4>
        <div class="task-list">
          <div class="task-item">
            <span class="task-icon"><el-icon><Document /></el-icon></span>
            <div class="task-info">
              <p class="task-name">数据结构练习</p>
              <span class="task-deadline">截止：01-20</span>
            </div>
            <el-button size="small" type="warning" plain>提交</el-button>
          </div>
          <div class="task-item">
            <span class="task-icon"><el-icon><Document /></el-icon></span>
            <div class="task-info">
              <p class="task-name">算法实验报告</p>
              <span class="task-deadline">截止：01-25</span>
            </div>
            <el-button size="small" type="warning" plain>提交</el-button>
          </div>
        </div>
      </div>
    </section>

    <!-- 区块7: Logo墙 -->
    <section class="section">
      <h3 class="section-title">合作教师 & 机构</h3>
      <div class="logo-wall">
        <div class="glass-card logo-item">张教授</div>
        <div class="glass-card logo-item">李老师</div>
        <div class="glass-card logo-item">王教授</div>
        <div class="glass-card logo-item">赵教授</div>
      </div>
    </section>

    <!-- 区块8: 热力图预览 -->
    <section class="section">
      <div class="section-header">
        <h3 class="section-title">{{ thisMonth + 1 }}月学习热力图</h3>
        <a class="link-more" @click="router.push('/student/heatmap')">查看完整热力图 →</a>
      </div>
      <LearningHeatmap :values="heatValues" />
    </section>

    <!-- 区块9: 最新公告 -->
    <section class="section">
      <h3 class="section-title">最新公告</h3>
      <div class="glass-card notice-list" v-loading="noticesLoading">
        <template v-if="latestNotices.length > 0">
          <div
            v-for="item in latestNotices"
            :key="item.id"
            class="notice-item"
          >
            <span class="notice-date">{{ item.createTime?.slice(5, 10) || '-' }}</span>
            <span class="notice-text">
              <el-icon><Bell /></el-icon>{{ item.title }}
            </span>
          </div>
        </template>
        <p v-else class="notice-empty">暂无公告</p>
      </div>
    </section>

    <!-- 区块10: 页脚 -->
    <footer class="site-footer">
      <p>&copy; 2026 EduStar | 关于我们 | 帮助中心 | 用户协议</p>
    </footer>

  </div>
</template>

<style scoped>
.home-page {
  max-width: 1280px;
  margin: 0 auto;
  padding: 20px 24px 0;
}

.home-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
}

.home-logo-text {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text-primary);
  letter-spacing: -0.5px;
}

/* === Banner === */
.banner-section {
  position: relative;
  height: 400px;
  border-radius: var(--radius-card);
  overflow: hidden;
  margin-bottom: 24px;
}

.banner-track {
  display: flex;
  height: 100%;
  transition: transform 0.8s cubic-bezier(0.4, 0, 0.2, 1);
}

.banner-track.no-transition {
  transition: none;
}

.banner-slide {
  min-width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 80px;
}

.banner-content {
  max-width: 480px;
}

.banner-title {
  font-size: 32px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 12px;
  letter-spacing: -0.5px;
}

.banner-sub {
  font-size: 16px;
  color: rgba(255,255,255,0.85);
  margin-bottom: 24px;
  line-height: 1.6;
}

.banner-btn {
  box-shadow: 0 4px 15px rgba(0,0,0,0.15);
}

.banner-arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: none;
  background: rgba(255,255,255,0.25);
  backdrop-filter: blur(8px);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.banner-section:hover .banner-arrow { opacity: 1; }
.banner-arrow:hover { background: rgba(255,255,255,0.45); }
.banner-arrow.left { left: 16px; }
.banner-arrow.right { right: 16px; }

.banner-dots {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(255,255,255,0.5);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.dot.active {
  background: #fff;
  transform: scale(1.3);
}

/* === Stats === */
.stats-section {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

/* === Section 通用 === */
.section {
  margin-bottom: 24px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  position: relative;
  z-index: 1;
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 20px;
  position: relative;
  z-index: 1;
}

.tab-row {
  display: flex;
  gap: 4px;
}

.tab-item {
  padding: 6px 16px;
  font-size: 13px;
  color: var(--color-text-secondary);
  border-radius: 20px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.tab-item:hover { color: var(--color-primary); }

.tab-item.active {
  background: var(--color-primary);
  color: #fff;
}

/* === 横向滚动 === */
.scroll-row {
  overflow: hidden;
  padding: 4px 0 8px;
}

.scroll-track {
  display: flex;
  gap: 16px;
  width: max-content;
  animation: scroll-marquee 60s linear infinite;
}

.scroll-track:hover {
  animation-play-state: paused;
}

.scroll-track > * {
  width: 280px;
  flex-shrink: 0;
}

@keyframes scroll-marquee {
  0% { transform: translateX(0); }
  100% { transform: translateX(-50%); }
}

/* === 分类网格 === */
.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: 14px;
}

.category-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 20px 16px;
  cursor: pointer;
}

.category-item:hover {
  position: relative;
  z-index: 1;
}

.category-label {
  font-size: 13px;
  color: var(--color-text-regular);
  font-weight: 500;
}

/* === 学习趋势网格 === */
.trend-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

@media (max-width: 900px) {
  .trend-grid { grid-template-columns: repeat(2, 1fr); }
}

/* === 双列布局 === */
.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 24px;
}

.two-col-card {
  padding: 20px;
}

.card-heading {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 14px;
}

.task-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.task-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.task-icon {
  font-size: 20px;
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: rgba(0,0,0,0.04);
  flex-shrink: 0;
}

.task-icon.unlock { background: rgba(64,158,255,0.1); }
.task-icon.lock { background: rgba(0,0,0,0.06); }

.task-info {
  flex: 1;
  min-width: 0;
}

.task-name {
  font-size: 14px;
  color: var(--color-text-primary);
  margin-bottom: 2px;
}

.task-status {
  font-size: 12px;
}

.unlock-text { color: var(--color-primary); }
.lock-text { color: var(--color-text-secondary); }

.task-deadline {
  font-size: 12px;
  color: var(--color-warning);
}

.task-empty {
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 13px;
  padding: 16px 0;
  margin: 0;
}

/* === Logo墙 === */
.logo-wall {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 16px;
}

.logo-item {
  padding: 20px 32px;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-secondary);
  white-space: nowrap;
  cursor: default;
  text-align: center;
}

.logo-item:hover {
  transform: none;
  box-shadow: var(--shadow-card);
}

/* === 热力图 === */
.link-more {
  font-size: 13px;
  color: var(--color-primary);
  cursor: pointer;
}

/* === 公告 === */
.notice-list {
  padding: 4px 20px;
}

.notice-list:hover {
  transform: none;
  box-shadow: var(--shadow-card);
}

.notice-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 0;
  border-bottom: 1px solid rgba(0,0,0,0.04);
}

.notice-item:last-child { border-bottom: none; }

.notice-date {
  font-size: 12px;
  color: var(--color-text-secondary);
  font-variant-numeric: tabular-nums;
  min-width: 42px;
}

.notice-text {
  font-size: 14px;
  color: var(--color-text-primary);
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.notice-empty {
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 14px;
  padding: 24px 0;
  margin: 0;
}

/* === 页脚 === */
.site-footer {
  padding: 32px 0;
  text-align: center;
}

.site-footer p {
  font-size: 13px;
  color: var(--color-text-secondary);
}
</style>
