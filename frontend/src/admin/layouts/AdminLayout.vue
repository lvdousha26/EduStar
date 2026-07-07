<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { UserFilled, ArrowDown } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const activeMenu = computed(() => route.path)

const navItems = [
  { path: '/admin/dashboard', label: '数据面板' },
  { path: '/admin/classes', label: '班级管理' },
  { path: '/admin/courses', label: '课程管理' },
  { path: '/admin/questions', label: 'OJ管理' },
  { path: '/admin/homeworks', label: '作业管理' },
  { path: '/admin/banners', label: 'Banner管理' },
  { path: '/admin/challenges', label: '闯关题库' },
  { path: '/admin/announcements', label: '公告管理' },
  { path: '/admin/orders', label: '订单管理' },
  { path: '/admin/forums', label: '论坛管理' },
]

function handleSelect(path) {
  router.push(path)
}

const scrolled = ref(false)

function onScroll(e) {
  if (window.scrollY > 10) {
    scrolled.value = true
    return
  }
  if (e && e.target && e.target !== document && e.target !== window) {
    scrolled.value = e.target.scrollTop > 10
    return
  }
  scrolled.value = false
}

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  document.addEventListener('scroll', onScroll, { passive: true, capture: true })
  onScroll()
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  document.removeEventListener('scroll', onScroll, { capture: true })
})
</script>

<template>
  <div class="admin-layout">
    <header class="admin-header" :class="{ 'is-scrolled': scrolled }">
      <div class="header-inner">
        <div class="header-left">
          <span class="header-logo">EduStar · 管理端</span>
        </div>
        <div class="header-nav">
          <el-menu
            :default-active="activeMenu"
            mode="horizontal"
            :ellipsis="false"
            @select="handleSelect"
          >
            <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
              {{ item.label }}
            </el-menu-item>
          </el-menu>
        </div>
        <div class="header-right">
          <el-dropdown trigger="click">
            <span class="user-dropdown">
              <el-avatar :size="28" :icon="UserFilled" />
              <span class="username">{{ auth.user?.realName || '教师' }}</span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/admin/dashboard')">数据面板</el-dropdown-item>
                <el-dropdown-item @click="auth.logout()">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>
    <main class="admin-main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-layout {
  min-height: 100vh;
  background: var(--bg-page);
  font-family: var(--font-family);
}

/* ========== 导航栏 ========== */
.admin-header {
  position: sticky;
  top: 0;
  z-index: 50;
  transition:
    padding 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    box-shadow 0.35s ease;
  padding: 0;
}

.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 24px;
  margin: 0 auto;
  max-width: 100%;
  background: var(--bg-card);
  border-radius: 0;
  transition:
    height 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    max-width 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    padding 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    border-radius 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    background 0.35s ease,
    box-shadow 0.35s ease;
}

/* ========== 滚动后的收缩态 ========== */
.admin-header.is-scrolled {
  padding: 8px 0;
}

.admin-header.is-scrolled .header-inner {
  height: 44px;
  padding: 0 48px;
  max-width: calc(100% - 96px);
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
  box-shadow:
    0 2px 12px rgba(0, 0, 0, 0.06),
    0 0 0 1px rgba(255, 255, 255, 0.5);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.header-logo {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  white-space: nowrap;
  transition: font-size 0.35s cubic-bezier(0.22, 0.61, 0.36, 1);
}

.admin-header.is-scrolled .header-logo {
  font-size: 14px;
}

.header-nav {
  flex: 1;
  display: flex;
  justify-content: center;
  overflow: hidden;
}

.header-nav :deep(.el-menu) {
  background: transparent;
  border-bottom: none;
  display: flex;
  align-items: center;
}

.header-nav :deep(.el-menu-item) {
  height: 56px;
  line-height: 56px;
  display: flex;
  align-items: center;
  font-size: 14px;
  color: #111;
  border-bottom: none;
  border-radius: 0.5rem;
  margin: 0 2px;
  transition:
    height 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    line-height 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    font-size 0.35s cubic-bezier(0.22, 0.61, 0.36, 1),
    background 0.2s;
}

.header-nav :deep(.el-menu-item:hover) {
  background: #f5f5f5;
}

.header-nav :deep(.el-menu-item.is-active) {
  background: #f5f5f5;
  border-bottom: none;
}

.admin-header.is-scrolled .header-nav :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  font-size: 13px;
  padding-left: 10px !important;
  padding-right: 10px !important;
  margin: 0;
}

.header-right {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.user-dropdown {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--color-text-regular);
  font-size: 14px;
  transition: font-size 0.35s cubic-bezier(0.22, 0.61, 0.36, 1);
}

.admin-header.is-scrolled .user-dropdown {
  font-size: 13px;
}

.username {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-main {
  padding: 0 24px 24px;
}
</style>
