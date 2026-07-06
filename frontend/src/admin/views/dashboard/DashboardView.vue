<script setup>
import { ref, onMounted } from 'vue'
import {
  User, DataAnalysis, Coin, Notebook, Bell, ShoppingCart, ChatDotRound,
} from '@element-plus/icons-vue'
import StatCard from '@/shared/components/StatCard.vue'
import request from '@/shared/utils/request'

const stats = ref([
  { icon: User, label: '学生总数', value: 0, color: '#409eff' },
  { icon: Notebook, label: '闯关关卡', value: 0, color: '#67c23a' },
  { icon: Coin, label: 'AI 订单', value: 0, color: '#e6a23c' },
  { icon: Bell, label: '公告数量', value: 0, color: '#f56c6c' },
  { icon: ChatDotRound, label: '论坛帖子', value: 0, color: '#8e44ad' },
  { icon: ShoppingCart, label: 'Banner 数量', value: 0, color: '#2ecc71' },
])

const isLoading = ref(true)
const recentOrders = ref([])
const weeklyStats = ref([])

onMounted(async () => {
  try {
    const [usersRes, ordersRes, announcementsRes, bannersRes, postsRes, statsRes] = await Promise.allSettled([
      request.get('/admin/users?page=1&pageSize=1', { silent: true }),
      request.get('/admin/ai/orders?page=1&pageSize=10', { silent: true }),
      request.get('/admin/announcements?page=1&pageSize=1', { silent: true }),
      request.get('/admin/banners?page=1&pageSize=1', { silent: true }),
      request.get('/admin/forum/posts?page=1&pageSize=1', { silent: true }),
      request.get('/admin/dashboard/stats', { silent: true }),
    ])

    if (usersRes.status === 'fulfilled') stats.value[0].value = usersRes.value.data?.total ?? 0
    if (ordersRes.status === 'fulfilled') {
      const od = ordersRes.value.data
      stats.value[2].value = od?.total ?? 0
      recentOrders.value = (od?.records || od?.list || []).slice(0, 10)
    }
    if (announcementsRes.status === 'fulfilled') stats.value[3].value = announcementsRes.value.data?.total ?? 0
    if (bannersRes.status === 'fulfilled') stats.value[5].value = bannersRes.value.data?.total ?? 0
    if (postsRes.status === 'fulfilled') stats.value[4].value = postsRes.value.data?.total ?? 0
    if (statsRes.status === 'fulfilled' && statsRes.value.data?.weeklyStats) {
      const items = statsRes.value.data.weeklyStats
      const max = Math.max(...items.map(i => i.value), 1)
      weeklyStats.value = items.map(i => ({ ...i, percent: Math.round((i.value / max) * 100) }))
    }
  } catch (e) {
    // 接口未实现时展示空状态
  } finally {
    isLoading.value = false
  }
})
</script>

<template>
  <div class="dashboard">
      <!-- 欢迎区域 -->
      <div class="glass-card welcome-card">
        <div class="welcome-text">
          <h1>EduStar 管理面板</h1>
          <p>欢迎回来，以下是平台的运营数据概览</p>
        </div>
        <div class="welcome-date">{{ new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }) }}</div>
      </div>

      <!-- 统计卡片 -->
      <section class="stats-row">
        <StatCard
          v-for="s in stats" :key="s.label"
          :icon="s.icon" :label="s.label" :value="s.value" :color="s.color"
        />
      </section>

      <!-- 趋势指示器 -->
      <section class="charts-row">
        <div class="glass-card chart-card" v-for="c in weeklyStats" :key="c.label">
          <div class="chart-header">
            <span class="chart-label">{{ c.label }}</span>
            <span class="chart-value">{{ c.value }}</span>
          </div>
          <div class="chart-bar-track">
            <div class="chart-bar-fill" :style="{ width: c.percent + '%', background: c.color }" />
          </div>
        </div>
      </section>

      <!-- 最近订单 / 活动 -->
      <section class="table-section">
        <div class="glass-card">
          <h3 class="section-title">最近 AI 订单</h3>
          <el-table v-if="recentOrders.length" :data="recentOrders" stripe size="default" max-height="360">
            <el-table-column prop="orderNo" label="订单号" min-width="180" />
            <el-table-column prop="amount" label="金额" width="100">
              <template #default="{ row }">¥{{ row.amount ?? '9.90' }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'PAID' ? 'success' : 'info'" size="small">
                  {{ row.status === 'PAID' ? '已支付' : row.status ?? '-' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="创建时间" min-width="160" />
          </el-table>
          <div v-else class="table-empty">
            <DataAnalysis class="empty-icon" />
            <p>暂无订单数据</p>
            <span>订单数据将在学生解锁 AI 功能后显示</span>
          </div>
        </div>
      </section>

      <!-- 快捷入口 -->
      <section class="quick-links">
        <h3 class="section-title">快捷入口</h3>
        <div class="links-grid">
          <div class="glass-card link-card" v-for="item in [
            { label: '用户管理', desc: '管理学生和教师账号', path: '/admin/users', color: '#409eff' },
            { label: '班级管理', desc: '创建和管理班级', path: '/admin/classes', color: '#67c23a' },
            { label: '课程管理', desc: '编排课程内容', path: '/admin/courses', color: '#e6a23c' },
            { label: '题库管理', desc: '维护题目和选项', path: '/admin/questions', color: '#f56c6c' },
            { label: '作业管理', desc: '布置和批改作业', path: '/admin/homeworks', color: '#8e44ad' },
            { label: 'Banner管理', desc: '首页轮播图配置', path: '/admin/banners', color: '#2ecc71' },
            { label: '闯关题库', desc: '关卡和章节编排', path: '/admin/challenges', color: '#e040fb' },
            { label: '公告管理', desc: '发布校园公告', path: '/admin/announcements', color: '#ff9800' },
            { label: '订单管理', desc: '查看 AI 解锁订单', path: '/admin/orders', color: '#00bcd4' },
            { label: '论坛管理', desc: '审核帖子和评论', path: '/admin/forums', color: '#795548' },
          ]" :key="item.path" @click="$router.push(item.path)">
            <div class="link-dot" :style="{ background: item.color }" />
            <div class="link-info">
              <span class="link-label">{{ item.label }}</span>
              <span class="link-desc">{{ item.desc }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- 底部占位，确保可滚动 -->
      <footer class="dash-footer">
        <span>© 2026 EduStar · 管理端 v1.0</span>
      </footer>
  </div>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 24px 0 60px;
  min-height: calc(100vh - 60px);
}

/* ========== 欢迎卡片 ========== */
.welcome-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 28px 32px;
}

.welcome-text h1 {
  font-size: 22px;
  font-weight: 700;
  margin: 0 0 6px;
  color: var(--color-text-primary);
}

.welcome-text p {
  font-size: 14px;
  color: var(--color-text-secondary);
  margin: 0;
}

.welcome-date {
  font-size: 14px;
  color: var(--color-text-secondary);
}

/* ========== 统计卡片行 ========== */
.stats-row {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 16px;
}

@media (max-width: 1200px) {
  .stats-row { grid-template-columns: repeat(3, 1fr); }
}

@media (max-width: 768px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
}

/* ========== 趋势图区域 ========== */
.charts-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

@media (max-width: 1200px) {
  .charts-row { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 768px) {
  .charts-row { grid-template-columns: 1fr; }
}

.chart-card {
  padding: 20px;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 12px;
}

.chart-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.chart-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.chart-bar-track {
  height: 8px;
  background: #e8e8e8;
  border-radius: 4px;
  overflow: hidden;
}

.chart-bar-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.6s ease;
}

/* ========== 表格区域 ========== */
.table-section {
  /* spacing via parent gap */
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0 0 16px;
  padding: 20px 20px 0;
}

.table-section .glass-card {
  padding-bottom: 20px;
}

.table-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 20px;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.empty-icon {
  font-size: 28px;
  color: var(--color-text-secondary);
  opacity: 0.2;
  flex-shrink: 0;
  width: 1em;
  height: 1em;
}

.table-empty p {
  margin: 0;
  font-weight: 500;
}

.table-empty span {
  font-size: 12px;
  opacity: 0.5;
}

/* ========== 快捷入口 ========== */
.quick-links .section-title {
  padding: 0;
  margin-bottom: 12px;
}

.links-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
}

.link-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 20px;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.link-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-card-hover);
}

.link-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  flex-shrink: 0;
}

.link-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.link-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.link-desc {
  font-size: 12px;
  color: var(--color-text-secondary);
}

/* ========== 底部 ========== */
.dash-footer {
  text-align: center;
  padding-top: 40px;
  font-size: 13px;
  color: var(--color-text-secondary);
  opacity: 0.6;
}
</style>
