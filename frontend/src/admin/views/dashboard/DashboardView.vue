<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import {
  User, DataAnalysis, Coin, Notebook, Bell, ShoppingCart, ChatDotRound,
} from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import StatCard from '@/shared/components/StatCard.vue'
import request from '@/shared/utils/request'
import { dashboardMock } from '@/shared/mock/visualizationMock'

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

const dashboardData = dashboardMock.dashboard

const vizMonthlyUsers = dashboardData.monthlyUsers
const vizDailyActive = dashboardData.dailyActive
const vizPaidVsFree = dashboardData.paidVsFree
const vizClassDistribution = dashboardData.classDistribution

const vizPaidRate = Math.round(
    (vizPaidVsFree[0].value / vizPaidVsFree.reduce((sum, item) => sum + item.value, 0)) * 100
)

const weeklyStatsMock = dashboardData.weeklyStats

const monthlyUsersChartRef = ref(null)
const dailyActiveChartRef = ref(null)
const paidRateChartRef = ref(null)
const classDistributionChartRef = ref(null)
const chartInstances = []
const createChart = (el, option) => {
  if (!el) return null
  const instance = echarts.init(el, null, { renderer: 'canvas' })
  instance.setOption({
    animationDuration: 1200,
    animationDurationUpdate: 800,
    animationEasing: 'cubicOut',
    animationEasingUpdate: 'cubicOut',
    ...option,
  })
  chartInstances.push(instance)
  return instance
}

const initCharts = async () => {
  await nextTick()

  createChart(monthlyUsersChartRef.value, {
    grid: { left: 8, right: 12, top: 20, bottom: 10, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(15,23,42,0.94)',
      borderWidth: 0,
      padding: [10, 12],
      textStyle: { color: '#fff' },
    },
    xAxis: {
      type: 'category',
      data: ['1月', '2月', '3月', '4月', '5月', '6月', '7月', '8月', '9月', '10月', '11月', '12月'],
      boundaryGap: true,
      axisLine: { lineStyle: { color: 'rgba(148,163,184,0.22)' } },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11, interval: 0 },
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#94a3b8', fontSize: 11 },
      splitLine: { lineStyle: { color: 'rgba(148,163,184,0.12)', type: 'dashed' } },
    },
    series: [
      {
        type: 'bar',
        data: vizMonthlyUsers,
        barWidth: 14,
        barGap: '-100%',
        z: 1,
        itemStyle: {
          borderRadius: [8, 8, 4, 4],
          color: 'rgba(148,163,184,0.12)',
        },
        silent: true,
      },
      {
        type: 'bar',
        data: vizMonthlyUsers,
        barWidth: 14,
        z: 2,
        itemStyle: {
          borderRadius: [8, 8, 4, 4],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#6cc7ff' },
            { offset: 0.55, color: '#5aa7ff' },
            { offset: 1, color: '#8e44ad' },
          ]),
          shadowBlur: 16,
          shadowColor: 'rgba(64,158,255,0.22)',
        },
        label: {
          show: true,
          position: 'top',
          color: '#64748b',
          fontSize: 11,
          formatter: '{c}',
        },
        markLine: {
          symbol: 'none',
          label: { show: false },
        hoverOffset: 2,
          lineStyle: { color: 'rgba(103,194,58,0.3)', type: 'dashed' },
          data: [{ type: 'average', name: '平均值' }],
        },
      },
      {
        type: 'line',
        data: vizMonthlyUsers,
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        showSymbol: false,
        lineStyle: {
          width: 2.5,
          color: '#2f80ed',
        },
        itemStyle: { color: '#2f80ed' },
        areaStyle: {
          opacity: 0.06,
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(47,128,237,0.32)' },
            { offset: 1, color: 'rgba(47,128,237,0.02)' },
          ]),
        },
        z: 3,
      },
    ],
  })

  createChart(dailyActiveChartRef.value, {
    grid: { left: 8, right: 12, top: 20, bottom: 10, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'line' },
      backgroundColor: 'rgba(15,23,42,0.94)',
      borderWidth: 0,
      padding: [10, 12],
      textStyle: { color: '#fff' },
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: Array.from({ length: vizDailyActive.length }, (_, index) => `${index + 1}`),
      axisLine: { lineStyle: { color: 'rgba(148,163,184,0.22)' } },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#94a3b8', fontSize: 11 },
      splitLine: { lineStyle: { color: 'rgba(148,163,184,0.12)', type: 'dashed' } },
    },
    series: [{
      type: 'line',
      smooth: true,
      data: vizDailyActive,
      symbol: 'circle',
      symbolSize: 7,
      showSymbol: false,
      smoothMonotone: 'x',
      lineStyle: {
        width: 4,
        color: '#67c23a',
        shadowBlur: 14,
        shadowColor: 'rgba(103,194,58,0.3)',
      },
      itemStyle: { color: '#67c23a' },
      emphasis: { focus: 'series' },
      markPoint: {
        symbol: 'pin',
        symbolSize: 46,
        label: { color: '#fff', fontSize: 10 },
        data: [{ type: 'max', name: '峰值' }],
      },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(103,194,58,0.38)' },
          { offset: 1, color: 'rgba(103,194,58,0.05)' },
        ]),
      },
    }],
  })

  createChart(paidRateChartRef.value, {
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(15,23,42,0.94)',
      borderWidth: 0,
      padding: [10, 12],
      textStyle: { color: '#fff' },
    },
    series: [
      {
        type: 'pie',
        radius: ['58%', '78%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: false,
        label: { show: false },
        hoverOffset: 2,
        hoverAnimation: false,
        silent: true,
        data: [
          { value: 100, name: '底环', itemStyle: { color: 'rgba(148,163,184,0.12)' } },
        ],
      },
      {
        type: 'pie',
        radius: ['64%', '76%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: false,
        startAngle: 90,
        label: { show: false },
        hoverOffset: 2,
        data: [
          {
            value: vizPaidRate,
            name: '已付费',
            itemStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 1, 1, [
                { offset: 0, color: '#22c55e' },
                { offset: 1, color: '#6ee7b7' },
              ]),
            },
          },
          {
            value: 100 - vizPaidRate,
            name: '未付费',
            itemStyle: { color: 'rgba(148,163,184,0.18)' },
          },
        ],
      },
    ],
    graphic: [{
      type: 'group',
      left: 'center',
      top: 'center',
      children: [
        {
          type: 'text',
          style: {
            text: `${vizPaidRate}%`,
            fontSize: 32,
            fontWeight: 700,
            fill: '#111827',
          },
          left: 'center',
          top: -16,
        },
        {
          type: 'text',
          style: {
            text: '付费占比',
            fontSize: 13,
            fill: '#94a3b8',
          },
          left: 'center',
          top: 26,
        },
      ],
    }],
  })

  createChart(classDistributionChartRef.value, {
    grid: { left: 54, right: 24, top: 12, bottom: 6, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(15,23,42,0.94)',
      borderWidth: 0,
      padding: [10, 12],
      textStyle: { color: '#fff' },
    },
    xAxis: {
      type: 'value',
      max: 100,
      axisLabel: { color: '#94a3b8', fontSize: 11 },
      splitLine: { lineStyle: { color: 'rgba(148,163,184,0.12)', type: 'dashed' } },
    },
    yAxis: {
      type: 'category',
      data: vizClassDistribution.map(item => item.name),
      axisLabel: { color: '#94a3b8', fontSize: 12 },
      axisTick: { show: false },
      axisLine: { show: false },
    },
    series: [
      {
        type: 'bar',
        data: vizClassDistribution.map(() => 100),
        barWidth: 12,
        silent: true,
        itemStyle: {
          borderRadius: [0, 999, 999, 0],
          color: 'rgba(148,163,184,0.12)',
        },
      },
      {
        type: 'bar',
        data: vizClassDistribution.map(item => item.value),
        barWidth: 12,
        itemStyle: {
          borderRadius: [0, 999, 999, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#5aa7ff' },
            { offset: 0.55, color: '#45c0d6' },
            { offset: 1, color: '#2ecc71' },
          ]),
          shadowBlur: 14,
          shadowColor: 'rgba(46,204,113,0.2)',
        },
        label: {
          show: true,
          position: 'right',
          color: '#475569',
          fontWeight: 600,
          formatter: '{c}%',
        },
      },
    ],
  })
}

const handleResize = () => {
  chartInstances.forEach(chart => chart.resize())
}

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

  await initCharts()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chartInstances.forEach(chart => chart.dispose())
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

    <section class="table-section">
      <div class="glass-card">
        <h3 class="section-title">可视化预览</h3>
        <div class="visual-grid">
          <div class="visual-card">
            <div class="visual-head"><DataAnalysis class="visual-icon" /><span>月度新增用户</span></div>
            <div ref="monthlyUsersChartRef" class="visual-chart" />
          </div>

          <div class="visual-card">
            <div class="visual-head"><DataAnalysis class="visual-icon" /><span>每日活跃趋势</span></div>
            <div ref="dailyActiveChartRef" class="visual-chart" />
          </div>

          <div class="visual-card">
            <div class="visual-head"><Coin class="visual-icon" /><span>AI 付费占比</span></div>
            <div ref="paidRateChartRef" class="visual-chart visual-chart--donut" />
          </div>

          <div class="visual-card">
            <div class="visual-head"><Notebook class="visual-icon" /><span>班级人数分布</span></div>
            <div ref="classDistributionChartRef" class="visual-chart" />
          </div>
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
            { label: '班级管理', desc: '创建和管理班级', path: '/admin/classes', color: '#67c23a' },
            { label: '课程管理', desc: '编排课程内容', path: '/admin/courses', color: '#e6a23c' },
            { label: 'OJ管理', desc: '管理在线评测题目', path: '/admin/questions', color: '#f56c6c' },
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
.visual-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.visual-card {
  position: relative;
  overflow: hidden;
  padding: 16px;
  border: 1px solid rgba(148,163,184,0.16);
  border-radius: 0.75rem;
  background: linear-gradient(180deg, rgba(255,255,255,0.98), rgba(248,250,252,0.92));
  box-shadow: 0 10px 30px rgba(15,23,42,0.04);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.visual-card::before {
  content: '';
  position: absolute;
  inset: 0 auto auto 0;
  width: 100%;
  height: 3px;
  background: linear-gradient(90deg, rgba(64,158,255,0.9), rgba(46,204,113,0.85));
  opacity: 0.75;
}

.visual-card:hover {
  transform: translateY(-2px);
  border-color: rgba(64,158,255,0.2);
  box-shadow: 0 14px 34px rgba(15,23,42,0.08);
}

.visual-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 12px;
}

.visual-icon {
  width: 18px;
  height: 18px;
  color: #409eff;
  filter: drop-shadow(0 4px 8px rgba(64,158,255,0.18));
}

.visual-chart {
  width: 100%;
  height: 240px;
  position: relative;
}

.visual-chart--donut {
  height: 240px;
}

/* ========== 页头欢迎区域 ========== */
.welcome-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  padding: 24px 28px;
  margin-bottom: 24px;
}

.welcome-text h1 {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--color-text-primary);
}

.welcome-text p {
  margin: 0;
  color: var(--color-text-secondary);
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
  margin-bottom: 24px;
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

.charts-row {
  margin-bottom: 24px;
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
  margin-bottom: 24px;
}

.table-section:first-of-type {
  margin-top: 32px;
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



