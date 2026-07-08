<script setup>
import { onBeforeUnmount, onMounted, ref, nextTick } from 'vue'
import * as echarts from 'echarts'
import { DataAnalysis, Share } from '@element-plus/icons-vue'
import { dashboardMock } from '@/shared/mock/visualizationMock'

const graphRef = ref(null)
const graphInstance = ref(null)
const graphNodes = dashboardMock.visualization.graphNodes
const graphLinks = dashboardMock.visualization.graphLinks

function getOption() {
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
  graphInstance.value.setOption(getOption())
}

function handleResize() {
  graphInstance.value?.resize()
}

onMounted(() => {
  initGraph()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  graphInstance.value?.dispose()
})
</script>

<template>
  <div class="graph-page">
    <div class="glass-card graph-hero">
      <div>
        <h1>课程知识图谱</h1>
        <p>用关系图呈现知识点的前置、扩展和并列关系</p>
      </div>
      <div class="graph-tags">
        <span><i class="tag green" /> 基础</span>
        <span><i class="tag orange" /> 进阶</span>
        <span><i class="tag red" /> 难点</span>
      </div>
    </div>

    <div class="glass-card graph-card">
      <div class="card-head">
        <h3 class="card-title">知识图谱</h3>
        <div class="card-sub">支持拖拽、缩放、悬浮查看关系</div>
      </div>
      <div ref="graphRef" class="graph-canvas" />
    </div>
  </div>
</template>

<style scoped>
.graph-page {
  max-width: 1280px;
  margin: 0 auto;
  padding: 20px 24px 28px;
}

.graph-hero {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  padding: 24px 28px;
  margin-bottom: 18px;
}

.graph-hero h1 {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--color-text-primary);
}

.graph-hero p {
  margin: 0;
  color: var(--color-text-secondary);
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

.graph-card {
  padding: 20px 24px 24px;
}

.card-head {
  margin-bottom: 12px;
}

.card-title {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.card-sub {
  font-size: 13px;
  color: var(--color-text-secondary);
}

.graph-canvas {
  width: 100%;
  height: 640px;
}

@media (max-width: 768px) {
  .graph-hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .graph-canvas {
    height: 520px;
  }
}
</style>