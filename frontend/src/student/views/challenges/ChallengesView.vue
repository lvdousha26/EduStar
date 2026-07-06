<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Money, Clock, Medal, Star, Lock, VideoPlay, Folder } from '@element-plus/icons-vue'
import { useAiStore } from '@/stores/ai'
import request from '@/shared/utils/request'

const router = useRouter()
const route = useRoute()
const aiStore = useAiStore()
const loading = ref(false)
const mapData = ref(null)
const assets = ref(null)
const selectedCourse = ref(null)

const courses = ref([])

async function fetchCourses() {
  try {
    const res = await request.get('/courses/with-challenges')
    courses.value = res.data || []
    // 优先从 URL 参数读取 courseId
    const queryCourseId = route.query.courseId ? Number(route.query.courseId) : null
    const exists = courses.value.some(c => c.id === queryCourseId)
    if (exists) {
      selectedCourse.value = queryCourseId
    } else if (courses.value.length > 0) {
      selectedCourse.value = courses.value[0].id
    }
  } catch { /* ignore */ }
}

async function fetchAssets() {
  try {
    const res = await request.get('/challenges/assets')
    assets.value = res.data
  } catch { /* ignore */ }
}

async function fetchMap() {
  loading.value = true
  try {
    const res = await request.get('/challenges/map', { params: { courseId: selectedCourse.value } })
    mapData.value = res.data
  } catch {
    ElMessage.error('获取关卡地图失败')
  } finally {
    loading.value = false
  }
}

function goLevel(levelId) {
  router.push(`/student/challenges/${levelId}`)
}

function levelClass(node) {
  return {
    'level-node': true,
    'completed': node.status === 'COMPLETED',
    'unlocked': node.status === 'UNLOCKED',
    'locked': node.status === 'LOCKED',
  }
}

function handleAiHelp() {
  aiStore.inputContext = 'explain'
  aiStore.openPanel('chat', '')
  aiStore.sendMessage('我在闯关答题中遇到了困难，请给我一些解题思路引导，不要直接给出答案。')
}

onMounted(async () => {
  fetchAssets()
  await fetchCourses()
  fetchMap()
})

watch(selectedCourse, () => {
  if (selectedCourse.value) fetchMap()
})
</script>

<template>
  <div class="page-container">
    <!-- 资产面板 -->
    <div class="glass-card asset-bar" v-if="assets">
      <div class="asset-item">
        <el-icon :size="22"><Money /></el-icon>
        <span class="asset-value">{{ assets.totalCoins }}</span>
        <span class="asset-label">金币</span>
      </div>
      <div class="asset-item">
        <el-icon :size="22"><Clock /></el-icon>
        <span class="asset-value">{{ assets.continuousDays }}天</span>
        <span class="asset-label">连续学习</span>
      </div>
      <div class="asset-item">
        <el-icon :size="22"><Medal /></el-icon>
        <span class="asset-value">{{ assets.totalLevelsPassed }}关</span>
        <span class="asset-label">已通关</span>
      </div>
      <div class="asset-item">
        <el-icon :size="22"><Star /></el-icon>
        <span class="asset-value">{{ assets.totalStars }}</span>
        <span class="asset-label">总星级</span>
      </div>
    </div>

    <!-- 课程选择 -->
    <div class="glass-card course-selector">
      <span class="selector-label">选择课程：</span>
      <el-select v-model="selectedCourse" @change="fetchMap" style="width: 200px">
        <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
    </div>

    <!-- 关卡地图 -->
    <div v-loading="loading" class="level-map">
      <div v-if="mapData && mapData.chapters && mapData.chapters.length > 0">
        <div v-for="chapter in mapData.chapters" :key="chapter.chapterId" class="glass-card chapter-section">
          <h3 class="chapter-title">
            <el-icon :size="18"><Folder /></el-icon>
            {{ chapter.chapterName }}
          </h3>
          <div class="level-nodes">
            <div
              v-for="node in chapter.levels"
              :key="node.levelId"
              :class="levelClass(node)"
              @click="node.status !== 'LOCKED' && goLevel(node.levelId)"
            >
              <div class="node-icon">
                <el-icon v-if="node.status === 'LOCKED'" :size="26"><Lock /></el-icon>
                <el-icon v-else-if="node.status === 'COMPLETED'" :size="26"><Star /></el-icon>
                <el-icon v-else :size="26"><VideoPlay /></el-icon>
              </div>
              <div class="node-name">{{ node.levelName }}</div>
              <div class="node-meta">
                <span v-if="node.status === 'COMPLETED'">{{ node.stars }}/3 星</span>
                <span v-else-if="node.status === 'UNLOCKED'">+{{ node.coinReward }} 金币</span>
                <span v-else>需先通关前置关卡</span>
              </div>
              <div class="node-questions">{{ node.totalQuestions }} 题</div>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="empty-state">
        <p>暂无关卡数据，请联系教师创建</p>
      </div>
    </div>

    <!-- AI 求助按钮 -->
    <div style="position: fixed; bottom: 100px; right: 24px; z-index: 99;">
      <el-tooltip content="AI 求助">
        <el-button type="warning" circle size="large" @click="handleAiHelp">
          <el-icon :size="22"><ChatDotRound /></el-icon>
        </el-button>
      </el-tooltip>
    </div>
  </div>
</template>

<style scoped>
.page-container {
  padding: 24px;
  max-width: 960px;
  margin: 0 auto;
}

.asset-bar {
  display: flex;
  justify-content: space-around;
  padding: 20px 24px;
  margin-bottom: 20px;
}

.asset-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  color: var(--color-text-secondary);
}

.asset-item .el-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 10px;
}

.asset-item:nth-child(1) .el-icon { background: #faf5e8; color: #b8962d; }
.asset-item:nth-child(2) .el-icon { background: #f5eaea; color: #b55a5a; }
.asset-item:nth-child(3) .el-icon { background: #e8edf5; color: #5a7db5; }
.asset-item:nth-child(4) .el-icon { background: #ede8f5; color: #7a5ab5; }

.asset-value { font-size: 20px; font-weight: 700; color: var(--color-text-primary); }
.asset-label { font-size: 12px; }

.course-selector {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  margin-bottom: 20px;
  border: 1px solid #e8e8e8;
  border-radius: 0.75rem;
}
.selector-label { font-weight: 600; }

.chapter-section { padding: 24px; margin-bottom: 20px; }
.chapter-title {
  font-size: 18px;
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-primary);
}

.level-nodes {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}

.level-node {
  width: 140px;
  padding: 20px 12px;
  border-radius: 0.75rem;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s ease;
  border: 2px solid #eee;
  position: relative;
  overflow: hidden;
}

.level-node.completed {
  background: #faf9f5;
  border-color: #d4c8a0;
}

.level-node.unlocked {
  background: #f5f7fa;
  border-color: #a0b4d4;
}

.level-node.unlocked:hover {
  background: #edf0f5;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.level-node.completed:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.level-node.locked {
  background: #fafafa;
  border-color: #eee;
  cursor: not-allowed;
  opacity: 0.55;
}

.node-icon { margin-bottom: 8px; color: #888; }
.level-node.completed .node-icon { color: #b8962d; }
.level-node.unlocked .node-icon { color: #5a7db5; }
.node-name { font-weight: 600; font-size: 14px; margin-bottom: 4px; color: #111; }
.node-meta { font-size: 12px; color: #888; }
.level-node.completed .node-meta { color: #8b7a4a; }
.level-node.unlocked .node-meta { color: #5a6d8b; }
.node-questions { font-size: 11px; color: #999; margin-top: 2px; }

.empty-state { text-align: center; padding: 60px 0; color: var(--color-text-secondary); }
</style>
