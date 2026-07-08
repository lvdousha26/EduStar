<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const router = useRouter()
const loading = ref(false)
const problems = ref([])
const keyword = ref('')
const difficulty = ref('')
const tag = ref('')

const difficultyOptions = [
  { label: '全部难度', value: '' },
  { label: '简单', value: 'EASY' },
  { label: '中等', value: 'MEDIUM' },
  { label: '困难', value: 'HARD' },
]

function difficultyTagType(d) {
  return d === 'EASY' ? 'success' : d === 'MEDIUM' ? 'warning' : 'danger'
}

function difficultyLabel(d) {
  return d === 'EASY' ? '简单' : d === 'MEDIUM' ? '中等' : '困难'
}

function acceptRate(p) {
  if (!p.submitCount || p.submitCount === 0) return '0%'
  return ((p.acceptCount / p.submitCount) * 100).toFixed(1) + '%'
}

async function fetchProblems() {
  loading.value = true
  try {
    const params = {}
    if (difficulty.value) params.difficulty = difficulty.value
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (tag.value.trim()) params.tag = tag.value.trim()
    const res = await request.get('/student/oj/problems', { params })
    problems.value = res.data || []
  } catch {
    ElMessage.error('获取题目列表失败')
  } finally {
    loading.value = false
  }
}

function goToProblem(row) {
  router.push(`/student/oj/${row.id}`)
}

function handleSearch() {
  fetchProblems()
}

function handleReset() {
  keyword.value = ''
  difficulty.value = ''
  tag.value = ''
  fetchProblems()
}

onMounted(() => {
  fetchProblems()
})
</script>

<template>
  <div class="oj-problems">
    <div class="page-header">
      <h2>在线评测</h2>
    </div>

    <div class="filter-bar glass-card">
      <el-input
        v-model="keyword"
        placeholder="搜索题目名称或ID"
        clearable
        :prefix-icon="Search"
        style="width: 260px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="difficulty" placeholder="难度筛选" style="width: 140px" @change="fetchProblems">
        <el-option v-for="o in difficultyOptions" :key="o.value" :label="o.label" :value="o.value" />
      </el-select>
      <el-input
        v-model="tag"
        placeholder="标签筛选"
        clearable
        style="width: 140px"
        @keyup.enter="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <div v-if="problems.length === 0 && !loading" class="empty-state">
      <el-empty description="暂无题目" />
    </div>

    <div class="glass-card table-card">
      <el-table
        :data="problems"
        v-loading="loading"
        stripe
        style="width: 100%"
        @row-click="goToProblem"
      >
        <el-table-column prop="id" label="#" width="70" />
        <el-table-column prop="title" label="题目" min-width="200">
          <template #default="{ row }">
            <span class="problem-title-link">{{ row.title }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="100">
          <template #default="{ row }">
            <el-tag :type="difficultyTagType(row.difficulty)" size="small">
              {{ difficultyLabel(row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="通过率" width="120">
          <template #default="{ row }">
            <span class="accept-rate">{{ acceptRate(row) }}</span>
            <span class="accept-detail">
              {{ row.acceptCount }}/{{ row.submitCount }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.status === 'AC'" type="success" size="small">已通过</el-tag>
            <span v-else class="no-status">-</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<style scoped>
.oj-problems {
  padding: 24px;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.filter-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 16px;
  margin-bottom: 16px;
  border-radius: var(--radius-card);
}

.empty-state {
  display: flex;
  justify-content: center;
  padding: 80px 0;
}

.table-card {
  padding: 16px;
  border-radius: var(--radius-card);
}

.table-card :deep(.el-table__row) {
  cursor: pointer;
}

.problem-title-link {
  color: var(--color-primary);
  font-weight: 500;
}

.problem-title-link:hover {
  text-decoration: underline;
}

.accept-rate {
  font-weight: 500;
  color: var(--color-text-primary);
  margin-right: 8px;
}

.accept-detail {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.no-status {
  color: var(--color-text-secondary);
}
</style>
