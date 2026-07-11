<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  User, Edit, Camera, Clock, Plus, Star, Delete, Collection,
  Coin, Histogram, Medal, Finished, Cpu, ChatLineRound
} from '@element-plus/icons-vue'
import LearningHeatmap from '@/shared/components/LearningHeatmap.vue'
import request from '@/shared/utils/request'
import { useAuthStore } from '@/stores/auth'
const auth = useAuthStore()
import { MusicPlayer } from 'vue3-music-player'
import 'vue3-music-player/index.css'

const route = useRoute()
const router = useRouter()

const loading = ref(false)

const profile = ref({
  userId: null,
  username: '',
  realName: '',
  email: '',
  phone: '',
  major: '',
  avatarUrl: '',
  coverImageUrl: '',
  signature: '',
  status: 1,
  statusName: '',
  roles: [],
  classInfo: null,
  learningStats: {
    totalCoins: 0,
    continuousDays: 0,
    maxContinuousDays: 0,
    passedLevels: 0,
    completedHomeworks: 0,
    aiUnlocked: false,
    forumPosts: 0,
  },
  createdTime: '',
  lastLoginTime: '',
})

const editingNickname = ref(false)
const editingSignature = ref(false)
const nicknameDraft = ref('')
const signatureDraft = ref('')
const nicknameSaving = ref(false)
const signatureSaving = ref(false)
const activities = ref([])
const heatmapValues = ref([])

// 收藏
const favorites = ref([])
const favType = ref('course')
const favLoading = ref(false)

// 浏览记录
const historyRecords = ref([])
const histType = ref('')
const histLoading = ref(false)

const activeTab = ref('home')
const tabs = [
  { key: 'home', label: '主页' },
  { key: 'feed', label: '动态' },
  { key: 'favorites', label: '收藏' },
  { key: 'records', label: '学习记录' },
]

watch(() => route.query.tab, (val) => {
  if (val && tabs.some(t => t.key === val)) {
    activeTab.value = val
  }
}, { immediate: true })

function switchTab(key) {
  activeTab.value = key
  router.replace({ query: { tab: key } })
}

async function fetchProfile() {
  loading.value = true
  try {
    const res = await request.get('/user-center/profile')
    profile.value = res.data
    const stats = res.data.learningStats || {}
    activities.value = [
      { content: `完成 ${stats.passedLevels} 个闯关关卡`, time: '' },
      { content: `提交 ${stats.completedHomeworks} 份作业`, time: '' },
      { content: `发布 ${stats.forumPosts} 篇论坛帖子`, time: '' },
      { content: `累计获得 ${stats.totalCoins} 金币`, time: '' },
      { content: `AI 助手${stats.aiUnlocked ? '已' : '未'}解锁`, time: '' },
    ].filter(a => !a.content.startsWith('完成 0') && !a.content.startsWith('提交 0') && !a.content.startsWith('发布 0'))
    heatmapValues.value = stats.heatmapData || []
  } finally {
    loading.value = false
  }
}

async function fetchFavorites() {
  favLoading.value = true
  try {
    const res = await request.get('/user-center/favorites', { params: { type: favType.value || undefined } })
    favorites.value = res.data || []
  } catch { /* 静默处理 */ }
  finally { favLoading.value = false }
}

async function removeFavorite(item) {
  try {
    await request.delete(`/user-center/favorites/${item.favoriteId}`)
    favorites.value = favorites.value.filter(f => f.favoriteId !== item.favoriteId)
    ElMessage.success('已取消收藏')
  } catch { /* 请求拦截器已处理 */ }
}

async function fetchHistory() {
  histLoading.value = true
  try {
    const res = await request.get('/user-center/history', { params: { type: histType.value || undefined } })
    historyRecords.value = res.data || []
  } catch { /* 静默处理 */ }
  finally { histLoading.value = false }
}

function goToTarget(item) {
  if (item.targetType === 'course') {
    router.push(`/student/course/${item.targetId}`)
  } else if (item.targetType === 'forum_post') {
    router.push(`/student/forum/${item.targetId}`)
  }
}

function formatHistoryTime(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return month + '-' + day + ' ' + hours + ':' + minutes
}

// 切换收藏子类型
watch(favType, () => { fetchFavorites() })
watch(histType, () => { fetchHistory() })

function startEditNickname() {
  nicknameDraft.value = profile.value.realName || ''
  editingNickname.value = true
}

async function saveNickname() {
  if (nicknameSaving.value || !editingNickname.value) return
  const val = nicknameDraft.value.trim()
  if (!val || val.length < 2) {
    ElMessage.warning('昵称至少需要2个字符')
    return
  }
  nicknameSaving.value = true
  try {
    await request.put('/user-center/profile', {
      realName: val,
      phone: profile.value.phone,
      major: profile.value.major,
      signature: profile.value.signature,
    })
    profile.value.realName = val
    auth.user.realName = val
    editingNickname.value = false
    ElMessage.success('昵称已更新')
  } catch { /* 请求拦截器已处理 */ }
  finally {
    nicknameSaving.value = false
  }
}

function cancelEditNickname() {
  editingNickname.value = false
}

function startEditSignature() {
  signatureDraft.value = profile.value.signature || ''
  editingSignature.value = true
}

async function saveSignature() {
  if (signatureSaving.value || !editingSignature.value) return
  const val = signatureDraft.value.trim()
  if (val.length > 100) {
    ElMessage.warning('个性签名最多100个字符')
    return
  }
  signatureSaving.value = true
  try {
    await request.put('/user-center/profile', {
      realName: profile.value.realName,
      phone: profile.value.phone,
      major: profile.value.major,
      signature: val,
    })
    profile.value.signature = val
    if (auth.user) auth.user.signature = val
    editingSignature.value = false
    ElMessage.success('签名已更新')
  } catch { /* 请求拦截器已处理 */ }
  finally {
    signatureSaving.value = false
  }
}

function cancelEditSignature() {
  editingSignature.value = false
}

const avatarInput = ref(null)
const coverInput = ref(null)
const avatarUploading = ref(false)

async function handleAvatarChange(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('头像大小不能超过2MB')
    return
  }
  avatarUploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('businessType', 'avatar')
    const uploadRes = await request.post('/files/upload', formData)
    const fileId = uploadRes.data.id
    const res = await request.put('/user-center/avatar', { avatarFileId: fileId })
    profile.value.avatarUrl = res.data.avatarUrl
    if (auth.user) auth.user.avatarUrl = res.data.avatarUrl
    ElMessage.success('头像修改成功')
  } catch { /* 请求拦截器已处理 */ }
  finally {
    avatarUploading.value = false
    event.target.value = ''
  }
}

const coverUploading = ref(false)

async function resetAvatar() {
  try {
    await request.delete('/user-center/avatar')
    profile.value.avatarUrl = ''
    if (auth.user) auth.user.avatarUrl = ''
    ElMessage.success('已恢复默认头像')
  } catch { /* 请求拦截器已处理 */ }
}

async function resetCover() {
  try {
    await request.delete('/user-center/cover-image')
    profile.value.coverImageUrl = ''
    ElMessage.success('已恢复默认背景')
  } catch { /* 请求拦截器已处理 */ }
}

async function handleCoverChange(event) {
  const file = event.target.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('背景图大小不能超过5MB')
    return
  }
  coverUploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('businessType', 'cover')
    const uploadRes = await request.post('/files/upload', formData)
    const fileId = uploadRes.data.id
    const res = await request.put('/user-center/cover-image', { coverFileId: fileId })
    profile.value.coverImageUrl = res.data.coverImageUrl
    ElMessage.success('背景图修改成功')
  } catch { /* 请求拦截器已处理 */ }
  finally {
    coverUploading.value = false
    event.target.value = ''
  }
}

const maskedEmail = computed(() => {
  const email = profile.value.email
  if (!email || !email.includes('@')) return email || '-'
  const [name, domain] = email.split('@')
  if (name.length <= 4) return name + '@' + domain
  return name.slice(0, 3) + '****' + '@' + domain
})

const roleLabel = computed(() => {
  return profile.value.roles?.map(r => r.roleName).join('、') || '-'
})

const statsCards = computed(() => {
  const s = profile.value.learningStats
  return [
    { icon: Coin, label: '累计金币', value: s.totalCoins, color: '#e6a23c' },
    { icon: Histogram, label: '连续学习', value: s.continuousDays, unit: '天', color: '#67c23a' },
    { icon: Medal, label: '通关关卡', value: s.passedLevels, unit: '关', color: '#409eff' },
    { icon: Finished, label: '完成作业', value: s.completedHomeworks, unit: '次', color: '#8e44ad' },
    { icon: Cpu, label: 'AI已解锁', value: s.aiUnlocked ? '已解锁' : '未解锁', color: '#2ecc71' },
    { icon: ChatLineRound, label: '论坛发帖', value: s.forumPosts, unit: '篇', color: '#e040fb' },
  ]
})

const feedText = ref('')
const feedSubmitting = ref(false)
const feeds = ref([])

async function postFeed() {
  if (!feedText.value.trim()) {
    ElMessage.warning('请输入动态内容')
    return
  }
  feedSubmitting.value = true
  try {
    feeds.value.unshift({
      content: feedText.value,
      createdAt: new Date().toLocaleString('zh-CN'),
    })
    feedText.value = ''
    ElMessage.success('发布成功')
  } finally {
    feedSubmitting.value = false
  }
}

onMounted(() => {
  fetchProfile()
})

// --- 音乐播放器 ---
const playerPosition = computed(() => ({
  x: (window.innerWidth - 320) / 2,
  y: window.innerHeight - 64 - 24,
}))

const playlist = [
  {
    id: 1,
    title: '竹取飞翔',
    artist: '上海爱丽丝幻乐团',
    cover: '/music/zhugu-fly-cover.jpg',
    src: '/music/zhugu-fly.mp3',
  },
  {
    id: 2,
    title: 'From The Start',
    artist: 'Laufey & Spencer Stewart',
    cover: '/music/5bfa842eb9da689faebfadf1787cad09.png',
    src: '/music/From The Start-Laufey&Spencer Stewart.mp3',
  },
  {
    id: 3,
    title: 'Gymnopedie No.1',
    artist: 'Erik Satie',
    cover: '/music/6d03c42cb7afbfe66aacedbf57e44ebf.png',
    src: '/music/Gymnopedie No.1-Erik Satie.mp3',
  },
]
</script>

<template>
  <div v-loading="loading" class="profile-page">

    <div
      class="cover-section"
      :style="profile.coverImageUrl
        ? { backgroundImage: `url(${profile.coverImageUrl})` }
        : { background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)' }"
    >
      <div class="cover-mask">
        <div class="cover-actions">
          <label class="cover-upload-btn" :class="{ uploading: coverUploading }" @click="coverInput?.click()">
            <el-icon :size="16"><Camera /></el-icon>
            <span>{{ coverUploading ? '上传中...' : '更换封面' }}</span>
            <input
              ref="coverInput"
              type="file"
              accept="image/jpeg,image/png"
              class="visually-hidden"
              @change="handleCoverChange"
            >
          </label>
          <button
            v-if="profile.coverImageUrl"
            class="cover-reset-btn"
            @click="resetCover"
          >
            <el-icon :size="14"><Delete /></el-icon>
            <span>重置</span>
          </button>
        </div>

        <div class="profile-header">
          <div class="avatar-section">
            <div class="avatar-wrapper" :class="{ uploading: avatarUploading }">
              <img
                v-if="profile.avatarUrl"
                :src="profile.avatarUrl"
                alt="头像"
                class="avatar-img"
              >
              <el-icon v-else :size="44" class="avatar-placeholder"><User /></el-icon>
              <span class="avatar-overlay">
                <span class="avatar-overlay-btn" @click.stop="avatarInput?.click()">
                  <el-icon :size="18"><Camera /></el-icon>
                </span>
                <span
                  v-if="profile.avatarUrl"
                  class="avatar-overlay-btn"
                  @click.stop="resetAvatar"
                >
                  <el-icon :size="18"><Delete /></el-icon>
                </span>
              </span>
              <input
                ref="avatarInput"
                type="file"
                accept="image/jpeg,image/png"
                class="visually-hidden"
                @change="handleAvatarChange"
              >
            </div>
          </div>

          <div class="name-area">
            <div class="nickname-row">
              <template v-if="editingNickname">
                <input
                  v-model="nicknameDraft"
                  class="inline-input"
                  maxlength="20"
                  @keyup.enter="saveNickname"
                  @keyup.escape="cancelEditNickname"
                  @blur="saveNickname"
                >
              </template>
              <template v-else>
                <h1 class="nickname">{{ profile.realName || '未设置昵称' }}</h1>
                <el-icon class="edit-icon" :size="16" @click="startEditNickname"><Edit /></el-icon>
              </template>
            </div>

            <div class="signature-row">
              <template v-if="editingSignature">
                <input
                  v-model="signatureDraft"
                  class="inline-input signature-input"
                  maxlength="100"
                  placeholder="写一句个性签名..."
                  @keyup.enter="saveSignature"
                  @keyup.escape="cancelEditSignature"
                  @blur="saveSignature"
                >
              </template>
              <template v-else>
                <p class="signature-text">{{ profile.signature || '写一句个性签名...' }}</p>
                <el-icon class="edit-icon" :size="14" @click="startEditSignature"><Edit /></el-icon>
              </template>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="tab-bar">
      <span
        v-for="tab in tabs"
        :key="tab.key"
        class="tab-item"
        :class="{ active: activeTab === tab.key }"
        @click="switchTab(tab.key)"
      >{{ tab.label }}</span>
    </div>

    <div v-if="activeTab === 'home'" class="tab-content">
      <div class="profile-columns">
        <div class="left-column">
          <div class="glass-card info-card">
            <h3 class="card-title">用户信息</h3>
            <div class="info-item">
              <span class="info-label">用户编号</span>
              <span class="info-value">{{ profile.userId || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">用户类型</span>
              <span class="info-value">{{ roleLabel }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">注册时间</span>
              <span class="info-value">{{ profile.createdTime || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">专业</span>
              <span class="info-value">{{ profile.major || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">邮箱</span>
              <span class="info-value">{{ maskedEmail }}</span>
            </div>
          </div>

          <div class="glass-card stats-card">
            <h3 class="card-title">学习统计</h3>
            <div class="stats-grid">
              <div v-for="(s, i) in statsCards" :key="i" class="stats-item">
                <div class="stats-icon" :style="{ backgroundColor: s.color }">
                  <el-icon :size="20"><component :is="s.icon" /></el-icon>
                </div>
                <div class="stats-body">
                  <span class="stats-label">{{ s.label }}</span>
                  <span class="stats-value">
                    {{ s.value }}<small v-if="s.unit">{{ s.unit }}</small>
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="right-column">
          <LearningHeatmap :values="heatmapValues" title="学习热力图（本月）" />

          <div class="glass-card activity-card">
            <h3 class="card-title">
              <el-icon :size="18"><Clock /></el-icon>
              近期学习动态
            </h3>
            <div v-if="activities.length > 0" class="activity-list">
              <div v-for="(act, i) in activities" :key="i" class="activity-item">
                <span class="activity-dot" />
                <span class="activity-text">{{ act.content }}</span>
                <span class="activity-time">{{ act.time }}</span>
              </div>
            </div>
            <p v-else class="empty-hint">暂无学习动态</p>
          </div>
        </div>
      </div>
    </div>

    <div v-if="activeTab === 'feed'" class="tab-content">
      <div class="feed-container">
        <div class="glass-card feed-post-box">
          <el-input
            v-model="feedText"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="分享你的学习心得..."
          />
          <div class="feed-post-actions">
            <span class="feed-hint">支持纯文本，最多500字</span>
            <el-button class="publish-feed-btn" :loading="feedSubmitting" @click="postFeed">
              <el-icon :size="16"><Plus /></el-icon>
              发布动态
            </el-button>
          </div>
        </div>

        <div v-if="feeds.length > 0" class="feed-list">
          <div v-for="(feed, i) in feeds" :key="i" class="glass-card feed-item">
            <p class="feed-content">{{ feed.content }}</p>
            <span class="feed-time">{{ feed.createdAt }}</span>
          </div>
        </div>
        <div v-else class="glass-card empty-state-card">
          <p class="empty-hint">还没有发布过动态</p>
        </div>
      </div>
    </div>

    <div v-if="activeTab === 'favorites'" class="tab-content">
      <div class="fav-container">
        <div class="fav-tabs">
          <span
            class="fav-tab-item"
            :class="{ active: favType === 'course' }"
            @click="favType = 'course'"
          >课程收藏</span>
          <span
            class="fav-tab-item"
            :class="{ active: favType === 'forum_post' }"
            @click="favType = 'forum_post'"
          >帖子收藏</span>
        </div>
        <div v-loading="favLoading" class="fav-list">
          <div v-if="favorites.length === 0 && !favLoading" class="glass-card empty-state-card">
            <p class="empty-hint">暂无收藏</p>
          </div>
          <div
            v-for="item in favorites"
            :key="item.favoriteId"
            class="glass-card fav-item"
            @click="goToTarget(item)"
          >
            <div class="fav-item-left">
              <el-icon :size="20" color="#e6a23c"><Star /></el-icon>
              <div class="fav-item-info">
                <span class="fav-item-title">{{ item.title }}</span>
                <span v-if="item.subtitle" class="fav-item-sub">{{ item.subtitle }}</span>
              </div>
            </div>
            <el-button
              class="fav-remove-btn"
              :icon="Delete"
              circle
              size="small"
              @click.stop="removeFavorite(item)"
            />
          </div>
        </div>
      </div>
    </div>

    <div v-if="activeTab === 'records'" class="tab-content">
      <div class="records-container">
        <div class="fav-tabs">
          <span
            class="fav-tab-item"
            :class="{ active: histType === '' }"
            @click="histType = ''"
          >全部记录</span>
          <span
            class="fav-tab-item"
            :class="{ active: histType === 'course' }"
            @click="histType = 'course'"
          >课程浏览</span>
          <span
            class="fav-tab-item"
            :class="{ active: histType === 'forum_post' }"
            @click="histType = 'forum_post'"
          >帖子浏览</span>
        </div>
        <div v-loading="histLoading" class="history-list">
          <div v-if="historyRecords.length === 0 && !histLoading" class="glass-card empty-state-card">
            <p class="empty-hint">暂无浏览记录</p>
          </div>
          <div
            v-for="item in historyRecords"
            :key="item.recordId"
            class="glass-card history-item"
            @click="goToTarget(item)"
          >
            <div class="history-item-left">
              <el-icon :size="20" :color="item.targetType === 'course' ? '#409eff' : '#67c23a'">
                <Collection />
              </el-icon>
              <div class="history-item-info">
                <span class="history-item-title">{{ item.title }}</span>
                <span class="history-item-meta">
                  {{ item.targetType === 'course' ? '课程' : '论坛帖子' }}
                  <template v-if="item.subtitle"> · {{ item.subtitle }}</template>
                </span>
              </div>
            </div>
            <span class="history-item-time">{{ formatHistoryTime(item.viewTime) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 音乐播放器 - 居中 -->
    <MusicPlayer
      :playlist="playlist"
      :initial-position="playerPosition"
      :initial-expanded="false"
      :auto-play="false"
      theme="purple"
    />

  </div>
</template>

<style scoped>
/* 视觉隐藏但保持可交互，使用 opacity+position 方案避免浏览器阻止文件选择器 */
.visually-hidden {
  position: absolute;
  width: 0.1px;
  height: 0.1px;
  opacity: 0;
  overflow: hidden;
}

.profile-page {
  min-height: 100vh;
}

/* ========== 入场动画 ========== */

.cover-section {
  animation: coverReveal 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
  will-change: opacity;
}

.profile-header {
  animation: headerSlideUp 0.55s 0.15s cubic-bezier(0.22, 1, 0.36, 1) both;
  will-change: transform, opacity;
}

.tab-bar {
  animation: headerSlideUp 0.45s 0.3s cubic-bezier(0.22, 1, 0.36, 1) both;
  will-change: transform, opacity;
}

.tab-content {
  animation: headerSlideUp 0.4s 0.4s cubic-bezier(0.22, 1, 0.36, 1) both;
  will-change: transform, opacity;
}

@keyframes coverReveal {
  from { opacity: 0; }
  to   { opacity: 1; }
}

@keyframes headerSlideUp {
  from {
    opacity: 0;
    transform: translateY(24px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.cover-section {
  position: relative;
  height: 340px;
  background-size: cover;
  background-position: center;
  border-radius: 0 0 8px 8px;
  overflow: hidden;
}

.cover-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(0,0,0,0.1) 0%, rgba(0,0,0,0.4) 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  padding-bottom: 32px;
}

.profile-header {
  display: flex;
  align-items: center;
  gap: 24px;
}

.cover-upload-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  background: rgba(255,255,255,0.2);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border-radius: 6px;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.cover-section:hover .cover-upload-btn,
.cover-section:hover .cover-reset-btn {
  opacity: 1;
}

.cover-upload-btn.uploading {
  opacity: 1;
  cursor: not-allowed;
}

.cover-actions {
  position: absolute;
  top: 16px;
  right: 24px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.cover-reset-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 10px;
  background: rgba(255,255,255,0.15);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  border: none;
  border-radius: 6px;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.cover-section:hover .cover-reset-btn {
  opacity: 1;
}

.cover-reset-btn:hover {
  background: rgba(255,255,255,0.3);
}

.avatar-section {
  /* 由 profile-header flex 容器居中对齐，不再需要绝对定位 */
}

.avatar-wrapper {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  border: 4px solid #fff;
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
  overflow: hidden;
  cursor: pointer;
  background: var(--bg-page);
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-placeholder {
  color: var(--color-text-secondary);
}

.avatar-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: rgba(0,0,0,0.3);
  color: #fff;
  opacity: 0;
  transition: opacity var(--transition-fast);
  border-radius: 50%;
}

.avatar-overlay-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: rgba(255,255,255,0.2);
  cursor: pointer;
  transition: background var(--transition-fast);
}

.avatar-overlay-btn:hover {
  background: rgba(255,255,255,0.4);
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.name-area {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}

.nickname-row,
.signature-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.nickname {
  font-size: 26px;
  font-weight: 700;
  color: #fff;
  margin: 0;
  letter-spacing: 1px;
  text-shadow: 0 2px 6px rgba(0,0,0,0.25);
}

.signature-text {
  font-size: 16px;
  color: rgba(255,255,255,0.9);
  margin: 0;
}

.edit-icon {
  color: rgba(255,255,255,0.8);
  cursor: pointer;
  opacity: 0;
  transition: opacity var(--transition-fast);
  flex-shrink: 0;
}

.nickname-row:hover .edit-icon,
.signature-row:hover .edit-icon {
  opacity: 1;
}

.inline-input {
  background: rgba(255,255,255,0.9);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 6px 12px;
  font-size: 26px;
  font-weight: 700;
  color: var(--color-text-primary);
  width: 220px;
  text-align: left;
  outline: none;
}

.signature-input {
  font-size: 16px;
  font-weight: 400;
  width: 280px;
}

.tab-bar {
  display: flex;
  justify-content: center;
  gap: 4px;
  padding: 16px 24px 0;
  background: var(--bg-page);
}

.tab-item {
  padding: 10px 28px;
  font-size: 15px;
  color: #666;
  cursor: pointer;
  border-radius: 0.5rem;
  transition: background 150ms, color var(--transition-fast);
}

.tab-item:hover {
  background: #f5f5f5;
  color: #111;
}

.tab-item.active {
  color: #111;
  font-weight: 600;
  background: #f5f5f5;
}

.tab-content {
  padding: 24px;
}

.profile-columns {
  display: flex;
  gap: 24px;
}

.left-column {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.right-column {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 16px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.info-card {
  padding: 20px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid var(--color-border);
}

.info-item:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.info-value {
  font-size: 14px;
  color: var(--color-text-primary);
}

.stats-card {
  padding: 20px;
}

.stats-grid {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stats-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
}

.stats-icon {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #666;
  color: #fff;
  flex-shrink: 0;
}

.stats-body {
  display: flex;
  justify-content: space-between;
  flex: 1;
  min-width: 0;
}

.stats-label {
  font-size: 14px;
  color: var(--color-text-regular);
}

.stats-value {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.stats-value small {
  font-size: 12px;
  font-weight: 400;
  color: var(--color-text-secondary);
  margin-left: 2px;
}

.activity-card {
  padding: 20px;
}

.activity-list {
  display: flex;
  flex-direction: column;
}

.activity-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid var(--color-border);
}

.activity-item:last-child {
  border-bottom: none;
}

.activity-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #111;
  flex-shrink: 0;
}

.activity-text {
  flex: 1;
  font-size: 14px;
  color: var(--color-text-regular);
}

.activity-time {
  font-size: 12px;
  color: var(--color-text-secondary);
  flex-shrink: 0;
}

.empty-hint {
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 14px;
  padding: 32px 0;
  margin: 0;
}

.empty-state-card {
  padding: 40px 24px;
  text-align: center;
}

.feed-container {
  max-width: 1000px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.feed-post-box {
  padding: 20px;
}

.feed-post-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}

.feed-hint {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.publish-feed-btn {
  background: #fff;
  border: 1px solid #ddd;
  color: #555;
  border-radius: 0.5rem;
  transition: background var(--transition-fast), color var(--transition-fast), border-color var(--transition-fast);
}

.publish-feed-btn:hover {
  background: #f5f5f5;
  border-color: #999;
  color: #000;
}

.feed-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.feed-item {
  padding: 20px;
}

.feed-content {
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-text-regular);
  margin: 0 0 10px;
  white-space: pre-wrap;
  word-break: break-word;
}

.feed-time {
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* ========== 收藏 ========== */

.fav-container,
.records-container {
  max-width: 800px;
  margin: 0 auto;
}

.fav-tabs {
  display: flex;
  justify-content: center;
  gap: 4px;
  margin-bottom: 20px;
}

.fav-tab-item {
  padding: 8px 24px;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  border-radius: 0.5rem;
  transition: background 0.15s, color 0.2s ease;
}

.fav-tab-item:hover {
  background: #f5f5f5;
  color: #111;
}

.fav-tab-item.active {
  color: #111;
  font-weight: 600;
  background: #f5f5f5;
}

.fav-list,
.history-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.fav-item,
.history-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  cursor: pointer;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.fav-item:hover,
.history-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0,0,0,0.1);
}

.fav-item-left,
.history-item-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 0;
}

.fav-item-info,
.history-item-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.fav-item-title,
.history-item-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--color-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.fav-item-sub,
.history-item-meta {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.fav-remove-btn {
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.fav-item:hover .fav-remove-btn {
  opacity: 1;
}

.history-item-time {
  font-size: 12px;
  color: var(--color-text-secondary);
  flex-shrink: 0;
  margin-left: 16px;
}
</style>

