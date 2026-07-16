<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import LearningHeatmap from '@/shared/components/LearningHeatmap.vue'
import EduStarLogo from '@/shared/components/EduStarLogo.vue'
import {
  StarFilled, Clock, Unlock,
  Promotion, Search,
  Lock, Document, Bell, Coin, Histogram, Medal, Cpu, Timer
} from '@element-plus/icons-vue'
import StatCard from '@/shared/components/StatCard.vue'
import CourseCard from '@/shared/components/CourseCard.vue'
import HomeBanner from '@/student/components/HomeBanner.vue'
import request from '@/shared/utils/request'
import { dashboardMock } from '@/shared/mock/visualizationMock'

const router = useRouter()
const homeMock = dashboardMock.home

onMounted(() => {
  fetchNotices(); fetchAssets(); fetchPendingLevels()
  fetchRecommendCourses(); fetchTrendCourses(); fetchHeatmap()
  fetchPendingHomeworks(); fetchTeachers(); fetchAiStatus()
})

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
    const unlocked = []; const locked = []
    for (const ch of chapters) {
      for (const lv of ch.levels || []) {
        if (lv.status === 'UNLOCKED') unlocked.push(lv)
        else if (lv.status === 'LOCKED') locked.push(lv)
      }
    }
    pendingLevels.value = [...unlocked, ...locked].slice(0, 5)
  } catch {
    pendingLevels.value = []
  } finally {
    pendingLoading.value = false
  }
}

// --- 区块3: 推荐Tab ---
const activeRecommendTab = ref('最受欢迎')
const recommendCourses = ref([])
const recommendLoading = ref(false)

const sortMap = { '最受欢迎': 'popular', '最近上新': 'newest', '与你匹配': 'rating' }

function mapCourses(apiCourses) {
  return (apiCourses || []).map((c, i) => ({
    id: c.id,
    title: c.name,
    teacher: c.realName || '未知教师',
    rating: c.rating || 4.5,
    tags: (c.tags || '').split(',').filter(Boolean),
    coverColor: colorPool[i % colorPool.length],
    coverImage: c.coverImage || null,
  }))
}

async function fetchRecommendCourses() {
  recommendLoading.value = true
  try {
    const sort = sortMap[activeRecommendTab.value] || 'popular'
    const res = await request.get('/courses', { params: { sort, pageSize: 8 } })
    recommendCourses.value = mapCourses(res.data || [])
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
const recommendTabs = homeMock.recommendTabs
const trendTabs = homeMock.trendTabs
const categories = homeMock.categories
const colorPool = homeMock.colorPool



// --- 区块5: 学习趋势 ---
const activeTrendTab = ref('数据结构')
const trendCourses = ref([])
const trendLoading = ref(false)

const trendKeywordMap = {
  '数据结构': '数据结构',
  'AI热门': 'AI',
  '编程实战': '编程',
}

let trendLoadingTimer = null

async function fetchTrendCourses() {
  clearTimeout(trendLoadingTimer)
  trendLoadingTimer = setTimeout(() => { trendLoading.value = true }, 200)
  try {
    const keyword = trendKeywordMap[activeTrendTab.value] || activeTrendTab.value
    const res = await request.get('/courses', { params: { keyword } })
    let courses = mapCourses(res.data || [])
    // 关键词搜索无结果时回退到热门课程
    if (courses.length === 0) {
      const fallback = await request.get('/courses', { params: { sort: 'popular', pageSize: 3 } })
      courses = mapCourses(fallback.data || [])
    }
    trendCourses.value = courses.slice(0, 3)
  } catch {
    trendCourses.value = []
  } finally {
    clearTimeout(trendLoadingTimer)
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
const heatValues = ref([])
const heatLoading = ref(false)

async function fetchHeatmap() {
  heatLoading.value = true
  try {
    const res = await request.get('/student/heatmap', {
      params: { month: thisMonth + 1, year: thisYear },
      silent: true,
    })
    heatValues.value = (res.data?.values || []).map(v => ({
      date: v.date,
      count: v.count ?? 0,
    }))
  } catch {
    heatValues.value = []
  } finally {
    heatLoading.value = false
  }
}


// --- 本月学习时长（从热力图数据计算） ---
const monthlyHours = computed(() => {
  if (!heatValues.value.length) return 0
  const totalMin = heatValues.value.reduce((sum, v) => sum + (v.count || 0), 0)
  return (totalMin / 60).toFixed(1)
})

// --- 区块7: 待提交作业 ---
const pendingHomeworks = ref([])
const homeworksLoading = ref(false)

async function fetchPendingHomeworks() {
  homeworksLoading.value = true
  try {
    const res = await request.get('/student/homeworks')
    const now = new Date()
    pendingHomeworks.value = (res.data || [])
      .filter(hw => !hw.submitted && new Date(hw.deadline) > now)
      .sort((a, b) => new Date(a.deadline) - new Date(b.deadline))
      .slice(0, 5)
  } catch {
    pendingHomeworks.value = []
  } finally {
    homeworksLoading.value = false
  }
}

// --- AI 解锁状态 ---
const aiUnlocked = ref(false)

async function fetchAiStatus() {
  try {
    const res = await request.get('/ai/payment/status')
    aiUnlocked.value = res.data?.unlocked === true
  } catch {
    aiUnlocked.value = false
  }
}

// --- 合作教师（从课程数据提取） ---
const cooperativeTeachers = ref([])

async function fetchTeachers() {
  try {
    const res = await request.get('/courses', { params: { pageSize: 50 } })
    const courses = res.data || []
    const seen = new Set()
    const teachers = []
    for (const c of courses) {
      const name = c.realName
      if (name && !seen.has(name)) {
        seen.add(name)
        teachers.push({ name, id: c.teacherId })
      }
    }
    cooperativeTeachers.value = teachers.slice(0, 8)
  } catch {
    cooperativeTeachers.value = []
  }
}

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
    <HomeBanner />

    <!-- 区块2: 统计卡片行 -->
    <section class="stats-section">
      <StatCard :icon="Coin" label="累计金币" :value="userAssets?.totalCoins ?? 0" color="#e6a23c" />
      <StatCard :icon="Histogram" label="连续学习" :value="userAssets?.continuousDays ?? 0" unit="天" color="#f56c6c" />
      <StatCard :icon="Medal" label="通关关卡" :value="userAssets?.totalLevelsPassed ?? 0" color="#409eff" />
      <StatCard :icon="Cpu" label="AI助手" :value="aiUnlocked ? '已解锁' : '未解锁'" :color="aiUnlocked ? '#67c23a' : '#909399'" />
      <StatCard :icon="Timer" label="本月时长" :value="monthlyHours" unit="h" color="#8e44ad" />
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
          @click="router.push(`/student/courses?tag=${encodeURIComponent(cat.label)}`)"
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
              <span class="task-icon" :class="level.status === 'UNLOCKED' ? 'unlock' : 'lock'">
                <el-icon><component :is="level.status === 'UNLOCKED' ? Unlock : Lock" /></el-icon>
              </span>
              <div class="task-info">
                <p class="task-name">{{ level.levelName }}</p>
                <span class="task-status" :class="level.status === 'UNLOCKED' ? 'unlock-text' : 'lock-text'">
                  {{ level.status === 'UNLOCKED' ? `可挑战 · +${level.coinReward}金币` : '待解锁' }}
                </span>
              </div>
              <el-button v-if="level.status === 'UNLOCKED'" size="small" type="primary" plain @click="router.push(`/student/challenges/${level.levelId}`)">去闯关</el-button>
              <el-button v-else size="small" plain disabled>未解锁</el-button>
            </div>
          </template>
          <p v-else class="task-empty">暂无待闯关关卡</p>
        </div>
      </div>
      <div class="glass-card two-col-card">
        <h4 class="card-heading">待提交作业</h4>
        <div class="task-list" v-loading="homeworksLoading">
          <template v-if="pendingHomeworks.length > 0">
            <div v-for="hw in pendingHomeworks" :key="hw.id" class="task-item">
              <span class="task-icon"><el-icon><Document /></el-icon></span>
              <div class="task-info">
                <p class="task-name">{{ hw.title }}</p>
                <span class="task-deadline">截止：{{ hw.deadline?.slice(5, 10) || '-' }}</span>
              </div>
              <el-button size="small" type="warning" plain @click="router.push(`/student/homeworks?open=${hw.id}`)">提交</el-button>
            </div>
          </template>
          <p v-else class="task-empty">暂无待提交作业</p>
        </div>
      </div>
    </section>

    <!-- 区块7: Logo墙 -->
    <section class="section">
      <h3 class="section-title">合作教师 & 机构</h3>
      <div class="logo-wall">
        <template v-if="cooperativeTeachers.length > 0">
          <div v-for="t in cooperativeTeachers" :key="t.id" class="glass-card logo-item">{{ t.name }}</div>
        </template>
        <template v-else>
          <div class="glass-card logo-item">张教授</div>
          <div class="glass-card logo-item">李老师</div>
          <div class="glass-card logo-item">王教授</div>
          <div class="glass-card logo-item">赵教授</div>
        </template>
      </div>
    </section>

    <!-- 区块8: 热力图预览 -->
    <section class="section">
      <div class="section-header">
        <h3 class="section-title">{{ thisMonth + 1 }}月学习热力图</h3>
        <a class="link-more" @click="router.push('/student/heatmap')">查看完整热力图 →</a>
      </div>
      <LearningHeatmap :values="heatValues" v-loading="heatLoading" />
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
  color: #111;
}

.home-logo-text {
  font-size: 22px;
  font-weight: 700;
  color: #111;
  letter-spacing: -0.5px;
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
  color: #111;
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
  color: #555;
  border-radius: 0.5rem;
  cursor: pointer;
  transition: background 150ms, color var(--transition-fast);
}

.tab-item:hover { background: #eee; color: #111; }

.tab-item.active {
  background: #eee;
  color: #111;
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
  transition: color var(--transition-fast);
}

.category-item:hover {
  position: relative;
  z-index: 1;
  color: #000;
}

.category-label {
  font-size: 13px;
  color: #333;
  font-weight: 500;
}

.category-item:hover .category-label {
  color: #000;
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
  color: #111;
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
  border-radius: 0.5rem;
  background: #f5f5f5;
  flex-shrink: 0;
}

.task-icon.unlock { background: #f5f5f5; }
.task-icon.lock { background: #f5f5f5; }

.task-info {
  flex: 1;
  min-width: 0;
}

.task-name {
  font-size: 14px;
  color: #111;
  margin-bottom: 2px;
}

.task-status {
  font-size: 12px;
}

.unlock-text { color: #333; }
.lock-text { color: #666; }

.task-deadline {
  font-size: 12px;
  color: #666;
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
  color: #333;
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
  color: #333;
  cursor: pointer;
  transition: color var(--transition-fast);
}

.link-more:hover {
  color: #000;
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
  border-bottom: 1px solid #eee;
}

.notice-item:last-child { border-bottom: none; }

.notice-date {
  font-size: 12px;
  color: #666;
  font-variant-numeric: tabular-nums;
  min-width: 42px;
}

.notice-text {
  font-size: 14px;
  color: #333;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.notice-empty {
  text-align: center;
  color: #666;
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
  color: #666;
}
</style>
