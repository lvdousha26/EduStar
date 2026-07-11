<script setup>
import { computed, onBeforeUnmount, onMounted, ref, nextTick } from 'vue'
import { ArrowLeft, ArrowRight, Calendar, DataAnalysis } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import LearningHeatmap from '@/shared/components/LearningHeatmap.vue'
import request from '@/shared/utils/request'
const loading = ref(false)
const currentDate = ref(new Date())
const heatmapValues = ref([])
const sourceLabel = ref('')

const graphRef = ref(null)
const graphInstance = ref(null)

const graphNodes = [
  { name: '数组', value: 10, category: 0 },
  { name: '链表', value: 20, category: 1 },
  { name: '栈/队列', value: 28, category: 1 },
  { name: '二叉树', value: 45, category: 2 },
  { name: '图论', value: 70, category: 2 },
  { name: '排序', value: 18, category: 0 },
]

const graphLinks = [
  { source: '数组', target: '链表', value: '前置依赖' },
  { source: '数组', target: '栈/队列', value: '前置依赖' },
  { source: '链表', target: '二叉树', value: '延伸关联' },
  { source: '栈/队列', target: '二叉树', value: '延伸关联' },
  { source: '二叉树', target: '图论', value: '前置依赖' },
  { source: '数组', target: '排序', value: '并列关联' },
]

function getGraphOption() {
  return {
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(15,23,42,0.94)',
      borderWidth: 0,
      textStyle: { color: '#fff' },
      formatter: params => {
        if (params.dataType === 'edge') return params.data.value || ''
        return `${params.data.name}`
      },
    },
    legend: {
      top: 0,
      right: 10,
      textStyle: { color: '#64748b' },
      data: ['基础', '进阶', '难点'],
    },
    series: [{
      type: 'graph',
      layout: 'force',
      roam: true,
      draggable: true,
      symbolSize: 54,
      edgeSymbol: ['circle', 'arrow'],
      edgeSymbolSize: [4, 10],
      label: {
        show: true,
        color: '#111827',
        fontWeight: 600,
      },
      force: {
        repulsion: 240,
        edgeLength: [90, 160],
      },
      categories: [
        { name: '基础', itemStyle: { color: '#67c23a' } },
        { name: '进阶', itemStyle: { color: '#e6a23c' } },
        { name: '难点', itemStyle: { color: '#f56c6c' } },
      ],
      data: graphNodes.map(node => ({
        ...node,
        itemStyle: {
          color: node.category === 0 ? '#67c23a' : node.category === 1 ? '#e6a23c' : '#f56c6c',
          shadowBlur: 16,
          shadowColor: 'rgba(15,23,42,0.12)',
        },
      })),
      links: graphLinks,
      lineStyle: {
        width: 2,
        color: 'source',
        curveness: 0.18,
      },
      emphasis: {
        focus: 'adjacency',
        lineStyle: { width: 3 },
      },
    }],
  }
}

async function initGraph() {
  await nextTick()
  if (!graphRef.value) return
  graphInstance.value = echarts.init(graphRef.value)
  graphInstance.value.setOption(getGraphOption())
}

function handleResize() {
  graphInstance.value?.resize()
}

const currentYear = computed(() => currentDate.value.getFullYear())
const currentMonth = computed(() => currentDate.value.getMonth())
const monthTitle = computed(() => `${currentYear.value} 年 ${currentMonth.value + 1} 月`)
const monthKey = computed(() => `${currentYear.value}-${String(currentMonth.value + 1).padStart(2, '0')}`)

function pad(num) {
  return String(num).padStart(2, '0')
}

const fallbackCycleBase = [0, 18, 35, 58, 82, 110, 132]
const fallbackAddSteps = [0, 6, 12, 18, 24]
const fallbackSubtractSteps = [0, 4, 8]

function buildFallbackValues(date) {
  const year = date.getFullYear()
  const month = date.getMonth()
  const days = new Date(year, month + 1, 0).getDate()

  return Array.from({ length: days }, (_, index) => {
    const day = index + 1
    const cycle = index % 7
    const base = fallbackCycleBase[cycle]
    const count = Math.max(
        0,
        base
        + fallbackAddSteps[index % fallbackAddSteps.length]
        - fallbackSubtractSteps[index % fallbackSubtractSteps.length]
    )
    return {
      date: `${year}-${pad(month + 1)}-${pad(day)}`,
      count,
    }
  })
}

function normalizeValues(values, fallbackDate) {
  if (!Array.isArray(values) || values.length === 0) return buildFallbackValues(fallbackDate)
  return values
      .map((item) => ({
        date: item.date,
        count: item.count ?? item.value ?? item.minutes ?? 0,
      }))
      .filter(item => item.date)
      .sort((a, b) => a.date.localeCompare(b.date))
}

function calcSummary(values) {
  const totalMinutes = values.reduce((sum, item) => sum + (item.count || 0), 0)
  const activeDays = values.filter(item => (item.count || 0) > 0).length
  const longestStreak = values.reduce((max, item) => {
    const current = item.count || 0
    return current > 0 ? Math.max(max, current) : max
  }, 0)
  const avgMinutes = values.length ? Math.round(totalMinutes / values.length) : 0
  return { totalMinutes, activeDays, longestStreak, avgMinutes }
}

const summary = computed(() => calcSummary(heatmapValues.value))
const rangeText = computed(() => `${monthKey.value}-01 ~ ${monthKey.value}-${pad(new Date(currentYear.value, currentMonth.value + 1, 0).getDate())}`)

async function loadHeatmap() {
  loading.value = true
  try {
    const res = await request.get('/student/heatmap', {
      params: {
        month: currentMonth.value + 1,
        year: currentYear.value,
      },
      silent: true,
    })
    const values = res.data?.values || res.data || []
    heatmapValues.value = normalizeValues(values, currentDate.value)
    sourceLabel.value = '接口数据'
  } catch {
    heatmapValues.value = buildFallbackValues(currentDate.value)
    sourceLabel.value = '本地生成'
  } finally {
    loading.value = false
  }
}

function prevMonth() {
  currentDate.value = new Date(currentYear.value, currentMonth.value - 1, 1)
  loadHeatmap()
}

function nextMonth() {
  currentDate.value = new Date(currentYear.value, currentMonth.value + 1, 1)
  loadHeatmap()
}

function jumpToToday() {
  currentDate.value = new Date()
  loadHeatmap()
}

onMounted(() => {
  loadHeatmap()
  initGraph()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  graphInstance.value?.dispose()
})
</script>

<template>
  <div class="heatmap-page">
    <div class="glass-card heatmap-hero">
      <div>
        <h1>学习数据</h1>
        <p>查看每一天的学习活跃度与学习时长分布</p>
      </div>

      <div class="month-actions">
        <el-button class="month-btn" plain :icon="ArrowLeft" @click="prevMonth">上月</el-button>
        <div class="month-pill">
          <el-icon :size="16"><Calendar /></el-icon>
          <span>{{ monthTitle }}</span>
        </div>
        <el-button class="month-btn" plain :icon="ArrowRight" @click="nextMonth">下月</el-button>
        <el-button class="today-btn" type="primary" @click="jumpToToday">回到本月</el-button>
      </div>
    </div>

    <section class="summary-grid">
      <div class="glass-card summary-card">
        <div class="summary-icon blue"><DataAnalysis /></div>
        <div>
          <div class="summary-label">累计学习分钟</div>
          <div class="summary-value">{{ summary.totalMinutes }}</div>
        </div>
      </div>

      <div class="glass-card summary-card">
        <div class="summary-icon green"><Calendar /></div>
        <div>
          <div class="summary-label">活跃天数</div>
          <div class="summary-value">{{ summary.activeDays }}</div>
        </div>
      </div>

      <div class="glass-card summary-card">
        <div class="summary-icon purple"><DataAnalysis /></div>
        <div>
          <div class="summary-label">单日峰值</div>
          <div class="summary-value">{{ summary.longestStreak }}</div>
        </div>
      </div>

      <div class="glass-card summary-card">
        <div class="summary-icon orange"><Calendar /></div>
        <div>
          <div class="summary-label">日均分钟</div>
          <div class="summary-value">{{ summary.avgMinutes }}</div>
        </div>
      </div>
    </section>

    <section class="glass-card heatmap-card">
      <div class="card-head">
        <div>
          <h3 class="card-title">学习热力图</h3>
          <p class="card-subtitle">{{ rangeText }} · 数据源来：{{ sourceLabel || '加载中' }}</p>
        </div>
        <div class="legend">
          <span><i class="c0" /> 0分钟</span>
          <span><i class="c1" /> &lt;30分钟</span>
          <span><i class="c2" /> &lt;60分钟</span>
          <span><i class="c3" /> &lt;120分钟</span>
          <span><i class="c4" /> ≥120分钟</span>
        </div>
      </div>

      <div v-loading="loading">
        <LearningHeatmap :values="heatmapValues" title="" />
      </div>
    </section>

    <section class="glass-card graph-card">
      <div class="card-head">
        <div>
          <h3 class="card-title">课程知识图谱</h3>
          <p class="card-subtitle">知识点之间的前置、扩展和并列关系，支持拖拽和缩放</p>
        </div>
        <div class="graph-tags">
          <span><i class="tag green" /> 基础</span>
          <span><i class="tag orange" /> 进阶</span>
          <span><i class="tag red" /> 难点</span>
        </div>
      </div>
      <div ref="graphRef" class="graph-canvas" />
    </section>
  </div>
</template>

<style scoped>
.heatmap-page {
  max-width: 1280px;
  margin: 0 auto;
  padding: 20px 24px 28px;
}

.heatmap-hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  padding: 24px 28px;
  margin-bottom: 18px;
}

.heatmap-hero h1 {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--color-text-primary);
}

.heatmap-hero p {
  margin: 0;
  color: var(--color-text-secondary);
}

.month-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.month-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 14px;
  border-radius: 999px;
  background: rgba(64, 158, 255, 0.08);
  color: var(--color-text-primary);
  font-weight: 600;
}

.month-btn,
.today-btn {
  border-radius: 999px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}

.summary-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
}

.summary-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  color: #fff;
  flex-shrink: 0;
}

.summary-icon.blue { background: linear-gradient(135deg, #409eff, #6cc7ff); }
.summary-icon.green { background: linear-gradient(135deg, #67c23a, #9be38f); }
.summary-icon.purple { background: linear-gradient(135deg, #8e44ad, #b57aff); }
.summary-icon.orange { background: linear-gradient(135deg, #e6a23c, #f3b55f); }

.summary-label {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}

.summary-value {
  font-size: 24px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.heatmap-card {
  padding: 20px 24px 24px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.card-title {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.card-subtitle {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.legend {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--color-text-secondary);
}

.legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.legend i {
  width: 10px;
  height: 10px;
  border-radius: 3px;
  display: inline-block;
}

.legend .c0 { background: #ebedf0; }
.legend .c1 { background: #9be9a8; }
.legend .c2 { background: #40c463; }
.legend .c3 { background: #30a14e; }
.legend .c4 { background: #216e39; }

.graph-card {
  padding: 20px 24px 24px;
  margin-top: 18px;
}

.graph-tags {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  color: var(--color-text-secondary);
  font-size: 12px;
}

.graph-tags span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.tag {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}
.tag.green { background: #67c23a; }
.tag.orange { background: #e6a23c; }
.tag.red { background: #f56c6c; }

.graph-canvas {
  width: 100%;
  height: 480px;
}

@media (max-width: 1024px) {
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .heatmap-hero {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 640px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>