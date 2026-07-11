<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const filters = reactive({
  title: '',
  authorName: '',
  category: '',
})

const tableData = ref([])
const loading = ref(false)
const pagination = reactive({ pageNo: 1, pageSize: 10, total: 0 })

const categoryOptions = [
  { label: '全部', value: '' },
  { label: '学习交流', value: 'study' },
  { label: '经验分享', value: 'share' },
  { label: '问题求助', value: 'question' },
  { label: '其他', value: 'general' },
]

const categoryLabelMap = {
  study: '学习交流',
  share: '经验分享',
  question: '问题求助',
  general: '其他',
}

async function fetchData() {
  loading.value = true
  try {
    const params = {
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
    }
    if (filters.title) params.title = filters.title
    if (filters.authorName) params.authorName = filters.authorName
    if (filters.category) params.category = filters.category

    const res = await request.get('/admin/forum/posts', { params })
    tableData.value = res.data.records || []
    pagination.total = res.data.total || 0
  } catch {
    // 错误已在拦截器中处理
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.pageNo = 1
  fetchData()
}

function handleReset() {
  filters.title = ''
  filters.authorName = ''
  filters.category = ''
  pagination.pageNo = 1
  fetchData()
}

function handlePageChange(page) {
  pagination.pageNo = page
  fetchData()
}

async function handleTogglePin(row) {
  try {
    const action = row.isPinned ? '取消置顶' : '置顶'
    await ElMessageBox.confirm(`确定要${action}该帖子吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await request.put(`/admin/forum/posts/${row.id}/pin`)
    ElMessage.success(`已${action}`)
    fetchData()
  } catch {
    // 用户取消
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定要删除该帖子吗？删除后不可恢复。', '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'error',
    })
    await request.delete(`/admin/forum/posts/${row.id}`)
    ElMessage.success('帖子已删除')
    fetchData()
  } catch {
    // 用户取消
  }
}

function formatTime(time) {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 16)
}

onMounted(() => {
  fetchData()
})
</script>

<template>
  <div class="forums-admin">
    <div class="page-header">
      <h2>论坛管理</h2>
    </div>

    <div class="glass-card filter-card">
      <div class="filter-row">
        <el-input
          v-model="filters.title"
          placeholder="搜索标题..."
          clearable
          style="width: 200px"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="filters.authorName"
          placeholder="搜索作者..."
          clearable
          style="width: 160px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="filters.category"
          placeholder="分类"
          clearable
          style="width: 130px"
        >
          <el-option
            v-for="opt in categoryOptions"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>
    </div>

    <div class="glass-card table-card">
      <el-table :data="tableData" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="authorName" label="作者" width="110" align="center" />
        <el-table-column label="分类" width="100" align="center">
          <template #default="{ row }">
            {{ categoryLabelMap[row.category] || row.category || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="置顶" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isPinned ? 'danger' : 'info'" size="small">
              {{ row.isPinned ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="commentCount" label="回复" width="70" align="center" />
        <el-table-column prop="viewCount" label="浏览" width="70" align="center" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDeleted" type="danger" size="small">已删除</el-tag>
            <el-tag v-else type="success" size="small">正常</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="160" align="center">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              :type="row.isPinned ? 'warning' : 'success'"
              size="small"
              @click="handleTogglePin(row)"
            >
              {{ row.isPinned ? '取消置顶' : '置顶' }}
            </el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂无数据" :image-size="80" />
        </template>
      </el-table>

      <div v-if="pagination.total > 0" class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.pageNo"
          :page-size="pagination.pageSize"
          :total="pagination.total"
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.forums-admin {
  padding: 20px 24px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-header h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.filter-card {
  padding: 14px 18px;
  margin-bottom: 16px;
  border-radius: var(--radius-card);
}

.filter-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.table-card {
  padding: 16px;
  border-radius: var(--radius-card);
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
