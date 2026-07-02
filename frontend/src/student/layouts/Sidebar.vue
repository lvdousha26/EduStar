<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { UserFilled } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const isPinned = ref(false)
const isHovered = ref(false)

const isExpanded = computed(() => isPinned.value || isHovered.value)

const menuItems = [
  { path: '/student/home', icon: 'HomeFilled', label: '首页' },
  { path: '/student/courses', icon: 'Reading', label: '课程中心' },
  { path: '/student/challenges', icon: 'VideoGame', label: '闯关学习' },
  { path: '/student/messages', icon: 'ChatDotRound', label: '消息中心' },
  { path: '/student/homeworks', icon: 'Document', label: '我的作业' },
  { path: '/student/grades', icon: 'DataAnalysis', label: '我的成绩' },
  { path: '/student/notices', icon: 'Bell', label: '校园公告' },
  { path: '/student/forum', icon: 'Collection', label: '学习论坛' },
  { path: '/student/heatmap', icon: 'TrendCharts', label: '学习热力图' },
  { path: '/student/orders', icon: 'Wallet', label: '我的订单' },
  { type: 'divider' },
  { path: '/student/profile', icon: 'User', label: '个人中心' },
]

function isActive(path) {
  return route.path === path || route.path.startsWith(path) && route.path.charAt(path.length) === '/'
}

function navigateTo(path) {
  router.push(path)
}

function togglePin() {
  isPinned.value = !isPinned.value
}
</script>

<template>
  <nav
    class="sidebar"
    :class="{ expanded: isExpanded }"
    @mouseenter="isHovered = true"
    @mouseleave="isHovered = false"
  >
    <div class="sidebar-top">
      <div class="logo-area" @click="navigateTo('/student/home')">
        <span class="logo-icon">📚</span>
        <span v-show="isExpanded" class="logo-text">智慧教育</span>
      </div>
      <div class="pin-btn" @click="togglePin">
        <el-icon v-if="isPinned" :size="16"><StarFilled /></el-icon>
        <el-icon v-else :size="16"><Star /></el-icon>
      </div>
    </div>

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
          <span v-show="isExpanded" class="menu-label">{{ item.label }}</span>
          <el-badge
            v-if="item.badge && !isExpanded"
            :value="item.badge"
            class="menu-badge-collapsed"
          />
          <el-badge
            v-if="item.badge && isExpanded"
            :value="item.badge"
            class="menu-badge-expanded"
          />
        </li>
      </template>
    </ul>

    <div class="sidebar-bottom">
      <div class="user-area">
        <el-avatar :size="32" :icon="UserFilled" />
        <span v-show="isExpanded" class="user-name">学生用户</span>
        <el-icon v-show="isExpanded" :size="14" class="settings-icon"><Setting /></el-icon>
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

.sidebar-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 14px;
  height: 60px;
}

.logo-area {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  white-space: nowrap;
  overflow: hidden;
}

.logo-icon {
  font-size: 24px;
  flex-shrink: 0;
}

.logo-text {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.pin-btn {
  cursor: pointer;
  color: var(--color-text-secondary);
  flex-shrink: 0;
  padding: 4px;
  border-radius: 4px;
  transition: color var(--transition-fast);
}

.pin-btn:hover {
  color: var(--color-primary);
}

.menu-list {
  flex: 1;
  list-style: none;
  padding: 8px 0;
  overflow-y: auto;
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
  padding: 0 20px;
  cursor: pointer;
  color: var(--color-text-regular);
  white-space: nowrap;
  position: relative;
  transition: background var(--transition-fast), color var(--transition-fast);
}

.menu-item:hover {
  background: rgba(64, 158, 255, 0.06);
  color: var(--color-primary);
}

.menu-item.active {
  color: var(--color-primary);
  background: rgba(64, 158, 255, 0.08);
}

.menu-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 12px;
  bottom: 12px;
  width: 3px;
  background: var(--color-primary);
  border-radius: 0 2px 2px 0;
}

.menu-item .el-icon {
  flex-shrink: 0;
}

.menu-label {
  margin-left: 14px;
  font-size: 14px;
}

.menu-badge-collapsed {
  position: absolute;
  top: 8px;
  right: 12px;
}

.menu-badge-expanded {
  margin-left: 8px;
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
}

.user-name {
  font-size: 13px;
  color: var(--color-text-regular);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
}

.settings-icon {
  color: var(--color-text-secondary);
  flex-shrink: 0;
}
</style>
