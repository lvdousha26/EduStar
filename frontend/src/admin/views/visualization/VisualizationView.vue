<script setup>
import { onBeforeUnmount, onMounted, ref, nextTick } from 'vue'
import * as echarts from 'echarts'
import { dashboardMock } from '@/shared/mock/visualizationMock'

const graphRef = ref(null)
const radarRef = ref(null)
const scoreBarRef = ref(null)
const trendRef = ref(null)
const pieRef = ref(null)
const userBarRef = ref(null)

const instances = {}

function register(key, refEl, optionFn) {
  if (!refEl.value) return
  const inst = echarts.init(refEl.value)
  inst.setOption(optionFn())
  instances[key] = inst
}

const baseTooltip = {
  backgroundColor: 'rgba(15,23,42,0.94)',
  borderWidth: 0,
  textStyle: { color: '#fff' },
}

// ==================== 知识图谱 ====================
function graphOption() {
  const nodes = dashboardMock.visualization.graphNodes
  const links = dashboardMock.visualization.graphLinks
  return {
    tooltip: {
      ...baseTooltip,
      trigger: 'item',
      formatter: p => p.dataType === 'edge' ? (p.data.value || '') : p.data.name,
    },
    legend: { top: 0, right: 10, textStyle: { color: '#64748b' }, data: ['基础', '进阶', '难点'] },
    series: [{
      type: 'graph', layout: 'force', roam: true, draggable: true,
      symbolSize: 54, edgeSymbol: ['circle', 'arrow'], edgeSymbolSize: [4, 10],
      label: { show: true, color: '#111827', fontWeight: 600 },
      force: { repulsion: 240, edgeLength: [90, 160] },
      categories: [
        { name: '基础', itemStyle: { color: '#67c23a' } },
        { name: '进阶', itemStyle: { color: '#e6a23c' } },
        { name: '难点', itemStyle: { color: '#f56c6c' } },
      ],
      data: nodes.map(n => ({
        ...n,
        itemStyle: {
          color: n.category === 0 ? '#67c23a' : n.category === 1 ? '#e6a23c' : '#f56c6c',
          shadowBlur: 16, shadowColor: 'rgba(15,23,42,0.12)',
        },
      })),
      links,
      lineStyle: { width: 2, color: 'source', curveness: 0.18 },
      emphasis: { focus: 'adjacency', lineStyle: { width: 3 } },
    }],
  }
}

// ==================== 雷达图 (各科成绩) ====================
function radarOption() {
  const grades = dashboardMock.grades
  return {
    tooltip: { ...baseTooltip },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 12 } },
    radar: {
      center: ['50%', '45%'],
      radius: '65%',
      indicator: grades.subjects.map(s => ({ name: s.subject, max: 100 })),
      axisName: { color: '#555', fontSize: 11 },
      splitArea: { areaStyle: { color: ['#fafbfc', '#fff'] } },
    },
    series: [{
      type: 'radar',
      data: [{
        name: '当前成绩',
        value: grades.subjects.map(s => s.score),
        areaStyle: { color: 'rgba(99,102,241,0.15)' },
        lineStyle: { color: '#6366f1', width: 2 },
        itemStyle: { color: '#6366f1' },
        symbol: 'circle', symbolSize: 5,
      }],
    }],
  }
}

// ==================== 成绩分布 (柱状图) ====================
function scoreBarOption() {
  const dist = dashboardMock.grades.scoreDistribution
  return {
    tooltip: { ...baseTooltip, trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category', data: dist.map(d => d.range),
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b' }, axisTick: { show: false },
    },
    yAxis: {
      type: 'value', name: '人数',
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLabel: { color: '#94a3b8' },
    },
    series: [{
      type: 'bar', data: dist.map(d => d.count), barWidth: '50%',
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#34d399' }, { offset: 1, color: '#10b981' },
        ]),
      },
    }],
  }
}

// ==================== 月度成绩趋势 (折线图) ====================
function trendOption() {
  const months = ['1月','2月','3月','4月','5月','6月','7月','8月','9月','10月','11月','12月']
  const data = dashboardMock.grades.monthlyAvg
  return {
    tooltip: { ...baseTooltip, trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category', data: months.slice(0, data.length), boundaryGap: false,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b' }, axisTick: { show: false },
    },
    yAxis: {
      type: 'value', name: '平均分', min: 60, max: 100,
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLabel: { color: '#94a3b8' },
    },
    series: [{
      type: 'line', data, smooth: true, symbol: 'circle', symbolSize: 6,
      lineStyle: { color: '#f59e0b', width: 3 },
      itemStyle: { color: '#f59e0b' },
      areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(245,158,11,0.2)' }, { offset: 1, color: 'rgba(245,158,11,0.02)' },
      ])},
    }],
  }
}

// ==================== 扇形图 (班级分布) ====================
function pieOption() {
  const data = dashboardMock.dashboard.classDistribution
  return {
    tooltip: { ...baseTooltip, trigger: 'item', formatter: '{b}: {c} 人 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 12 } },
    color: ['#5470c6', '#91cc75', '#fac858', '#ee6666', '#73c0de'],
    series: [{
      type: 'pie', radius: ['40%', '70%'], center: ['50%', '45%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
      label: { show: true, formatter: '{b}\n{d}%', color: '#555' },
      emphasis: { label: { fontSize: 16, fontWeight: 'bold' } },
      data,
    }],
  }
}

// ==================== 条形图 (月度新增用户) ====================
function userBarOption() {
  const months = ['1月','2月','3月','4月','5月','6月','7月','8月','9月','10月','11月','12月']
  const data = dashboardMock.dashboard.monthlyUsers
  return {
    tooltip: { ...baseTooltip, trigger: 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category', data: months.slice(0, data.length),
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b' }, axisTick: { show: false },
    },
    yAxis: {
      type: 'value', name: '新增用户',
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLabel: { color: '#94a3b8' },
    },
    series: [{
      type: 'bar', data, barWidth: '50%',
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#818cf8' }, { offset: 1, color: '#6366f1' },
        ]),
      },
    }],
  }
}

// ==================== 初始化 ====================
async function initCharts() {
  await nextTick()
  register('graph', graphRef, graphOption)
  register('radar', radarRef, radarOption)
  register('scoreBar', scoreBarRef, scoreBarOption)
  register('trend', trendRef, trendOption)
  register('pie', pieRef, pieOption)
  register('userBar', userBarRef, userBarOption)
}

function handleResize() {
  Object.values(instances).forEach(i => i?.resize())
}

onMounted(() => { initCharts(); window.addEventListener('resize', handleResize) })
onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  Object.values(instances).forEach(i => i?.dispose())
})
</script>

<template>
  <div class="graph-page">
    <div class="glass-card graph-hero">
      <div>
        <h1>数据可视化</h1>
        <p>知识图谱 · 学习成绩 · 数据概览</p>
      </div>
      <div class="graph-tags">
        <span><i class="tag green" /> 基础</span>
        <span><i class="tag orange" /> 进阶</span>
        <span><i class="tag red" /> 难点</span>
      </div>
    </div>

    <!-- 知识图谱 -->
    <div class="glass-card chart-card">
      <div class="card-head">
        <h3 class="card-title">课程知识图谱</h3>
        <div class="card-sub">支持拖拽、缩放、悬浮查看关系</div>
      </div>
      <div ref="graphRef" class="chart-canvas graph-h" />
    </div>

    <!-- 学习成绩 -->
    <div class="section-label">学习成绩</div>
    <div class="row">
      <div class="glass-card chart-card half">
        <div class="card-head">
          <h3 class="card-title">各科成绩雷达图</h3>
          <div class="card-sub">本学期各科目得分一览</div>
        </div>
        <div ref="radarRef" class="chart-canvas" />
      </div>
      <div class="glass-card chart-card half">
        <div class="card-head">
          <h3 class="card-title">成绩分布</h3>
          <div class="card-sub">该班各分数段人数统计</div>
        </div>
        <div ref="scoreBarRef" class="chart-canvas" />
      </div>
    </div>

    <!-- 月度趋势 -->
    <div class="section-label">趋势与排名</div>
    <div class="row">
      <div class="glass-card chart-card half">
        <div class="card-head">
          <h3 class="card-title">月度平均分趋势</h3>
          <div class="card-sub">近12月全班平均成绩变化</div>
        </div>
        <div ref="trendRef" class="chart-canvas" />
      </div>
      <div class="glass-card chart-card half">
        <div class="card-head">
          <h3 class="card-title">班级分布</h3>
          <div class="card-sub">各班级学生数量占比</div>
        </div>
        <div ref="pieRef" class="chart-canvas" />
      </div>
    </div>

    <!-- 月度新增用户 -->
    <div class="glass-card chart-card">
      <div class="card-head">
        <h3 class="card-title">月度新增用户</h3>
        <div class="card-sub">近一年注册趋势</div>
      </div>
      <div ref="userBarRef" class="chart-canvas chart-h-sm" />
    </div>
  </div>
</template>

<style scoped>
.graph-page { max-width: 1280px; margin: 0 auto; padding: 20px 24px 28px; }

.graph-hero {
  display: flex; justify-content: space-between; align-items: center;
  gap: 24px; padding: 24px 28px; margin-bottom: 18px;
}
.graph-hero h1 { margin: 0 0 8px; font-size: 28px; color: var(--color-text-primary); }
.graph-hero p { margin: 0; color: var(--color-text-secondary); }

.graph-tags { display: flex; gap: 12px; flex-wrap: wrap; color: var(--color-text-secondary); font-size: 12px; }
.graph-tags span { display: inline-flex; align-items: center; gap: 6px; }

.tag { width: 10px; height: 10px; border-radius: 50%; display: inline-block; }
.tag.green { background: #67c23a; } .tag.orange { background: #e6a23c; } .tag.red { background: #f56c6c; }

.section-label {
  font-size: 18px; font-weight: 700; color: var(--color-text-primary);
  margin: 24px 0 12px 4px;
}

.chart-card { padding: 20px 24px 24px; margin-bottom: 18px; }
.card-head { margin-bottom: 12px; }
.card-title { margin: 0 0 6px; font-size: 16px; font-weight: 700; color: var(--color-text-primary); }
.card-sub { font-size: 13px; color: var(--color-text-secondary); }

.chart-canvas { width: 100%; height: 360px; }
.graph-h { height: 580px; }
.chart-h-sm { height: 320px; }

.row { display: flex; gap: 18px; }
.half { flex: 1; min-width: 0; }

@media (max-width: 768px) {
  .graph-hero { flex-direction: column; align-items: flex-start; }
  .row { flex-direction: column; }
  .chart-canvas, .graph-h, .chart-h-sm { height: 300px; }
}
</style>
