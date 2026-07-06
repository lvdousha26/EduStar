<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { UserFilled } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const isHovered = ref(false)
const messageBadge = ref(0)

const isExpanded = computed(() => isHovered.value)

const menuItems = computed(() => [
  { path: '/student/home', icon: 'House', label: '首页' },
  { path: '/student/courses', icon: 'Reading', label: '课程中心' },
  { path: '/student/join-class', icon: 'CirclePlus', label: '加入班级' },
  { path: '/student/challenges', icon: 'GoldMedal', label: '闯关学习' },
  { path: '/student/lab', icon: 'Cpu', label: '算法演示' },
  { path: '/student/oj', icon: 'Monitor', label: '在线评测' },
  { path: '/student/messages', icon: 'ChatDotRound', label: '消息中心', badge: messageBadge.value },
  { path: '/student/homeworks', icon: 'Document', label: '我的作业' },
  { path: '/student/grades', icon: 'DataAnalysis', label: '我的成绩' },
  { path: '/student/notices', icon: 'Bell', label: '校园公告' },
  { path: '/student/forum', icon: 'Collection', label: '学习论坛' },
  { path: '/student/heatmap', icon: 'PieChart', label: '学习数据' },
  { path: '/student/orders', icon: 'Wallet', label: '我的订单' },
  { type: 'divider' },
  { path: '/student/profile', icon: 'User', label: '个人中心' },
])

let pollTimer = null

async function fetchUnreadCount() {
  try {
    const res = await request.get('/messages/unread-count')
    messageBadge.value = res.data?.total || 0
  } catch {
    // 未登录或接口不可用时静默处理
  }
}

onMounted(() => {
  fetchUnreadCount()
  pollTimer = setInterval(fetchUnreadCount, 10000)
})

onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
})

function isActive(path) {
  return route.path === path || route.path.startsWith(path) && route.path.charAt(path.length) === '/'
}

function navigateTo(path) {
  router.push(path)
}

async function handleLogout() {
  await auth.logout()
}

</script>

<template>
  <nav
    class="sidebar"
    :class="{ expanded: isExpanded }"
    @mouseenter="isHovered = true"
    @mouseleave="isHovered = false"
  >

    <ul class="menu-list">
      <template v-for="(item, index) in menuItems" :key="index">
        <li v-if="item.type === 'divider'" class="menu-divider" />
        <li
          v-if="item.type !== 'divider'"
          class="menu-item"
          :class="{ active: isActive(item.path) }"
          @click="navigateTo(item.path)"
        >
          <el-tooltip
            :content="item.label"
            :disabled="isExpanded"
            placement="right"
            :show-after="300"
          >
            <el-icon :size="22">
              <component :is="item.icon" />
            </el-icon>
          </el-tooltip>
          <span class="menu-label">{{ item.label }}</span>
          <el-badge
            v-if="item.badge && !isExpanded"
            :value="item.badge"
            class="menu-badge-collapsed"
          />
          <el-badge
            v-if="item.badge"
            :value="item.badge"
            class="menu-badge-expanded"
          />
        </li>
      </template>

      <li class="menu-divider" />
      <li class="menu-item logout-item" @click="handleLogout">
        <el-tooltip content="退出登录" :disabled="isExpanded" placement="right" :show-after="300">
          <el-icon :size="22"><SwitchButton /></el-icon>
        </el-tooltip>
        <span class="menu-label">退出登录</span>
      </li>
    </ul>

    <div class="sidebar-bottom">
      <div class="user-area" @click="navigateTo('/student/profile')">
        <el-avatar :size="32" :src="auth.user?.avatarUrl">
          <el-icon><UserFilled /></el-icon>
        </el-avatar>
        <span class="user-name">{{ auth.user?.realName || '学生用户' }}</span>
        <el-icon :size="14" class="settings-icon"><Setting /></el-icon>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  width: var(--sidebar-collapsed);
  background: var(--bg-card);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
  border-radius: 0 8px 8px 0;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.04);
  z-index: 100;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: width var(--transition-normal);
}

.sidebar.expanded {
  width: var(--sidebar-expanded);
}

.menu-list {
  flex: 1;
  list-style: none;
  padding: 8px 0;
  overflow: hidden;
}

.menu-divider {
  height: 1px;
  background: var(--color-border);
  margin: 8px 16px;
}

.menu-item {
  display: flex;
  align-items: center;
  height: 48px;
  padding: 0;
  margin: 2px 8px;
  cursor: pointer;
  color: #555;
  white-space: nowrap;
  position: relative;
  border-radius: 0.5rem;
  transition: background var(--transition-fast), color var(--transition-fast);
}

.menu-item .el-icon {
  width: 48px;
  display: flex;
  justify-content: center;
  flex-shrink: 0;
  color: #666;
  transition: color var(--transition-fast);
}

.menu-item:hover {
  background: #f5f5f5;
  color: #000;
}

.menu-item:hover .el-icon {
  color: #111;
}

.menu-item.active {
  background: #f5f5f5;
}

.menu-label {
  margin-left: 14px;
  font-size: 14px;
  white-space: nowrap;
  opacity: 0;
  transition: opacity 0.2s 0.1s ease;
}

.sidebar.expanded .menu-label {
  opacity: 1;
}

.menu-badge-collapsed {
  position: absolute;
  top: 8px;
  right: 12px;
}

.menu-badge-expanded {
  margin-left: 8px;
  opacity: 0;
  transition: opacity 0.2s 0.1s ease;
}

.sidebar.expanded .menu-badge-expanded {
  opacity: 1;
}

.sidebar-bottom {
  padding: 12px 16px;
  border-top: 1px solid var(--color-border);
}

.user-area {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  white-space: nowrap;
  overflow: hidden;
  color: #555;
  transition: color var(--transition-fast);
}

.user-area:hover {
  color: #000;
}

.user-name {
  font-size: 13px;
  color: var(--color-text-regular);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  opacity: 0;
  transition: opacity 0.2s 0.1s ease;
}

.sidebar.expanded .user-name {
  opacity: 1;
}

.settings-icon {
  color: var(--color-text-secondary);
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.2s 0.1s ease;
}

.sidebar.expanded .settings-icon {
  opacity: 1;
}

.logout-item .el-icon {
  color: #666;
}

.logout-item:hover .el-icon {
  color: var(--color-danger);
}

.logout-item .menu-label {
  color: #666;
}

.logout-item:hover .menu-label {
  color: var(--color-danger);
}
</style>
