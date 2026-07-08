<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'
import { useAuthStore } from '@/stores/auth'
const auth = useAuthStore()

// ==================== 筛选条件 ====================
const filters = reactive({
  title: '',
  scope: '',
  status: null,
})

// ==================== 表格数据 ====================
const tableData = ref([])
const loading = ref(false)
const pagination = reactive({
  pageNo: 1,
  pageSize: 10,
  total: 0,
})

// ==================== 弹窗控制 ====================
const dialogVisible = ref(false)
const dialogTitle = ref('发布公告')
const isEditing = ref(false)
const editingId = ref(null)

const formData = reactive({
  title: '',
  content: '',
  scope: 'ALL',
  classId: null,
  status: 1,
})

const submitting = ref(false)
const classOptions = ref([])

async function fetchClasses() {
  try {
    const res = await request.get('/admin/classes')
    classOptions.value = res.data || []
  } catch { classOptions.value = [] }
}

// ==================== 状态映射 ====================
const statusOptions = [
  { label: '全部', value: null },
  { label: '已发布', value: 1 },
  { label: '草稿', value: 0 },
]

const scopeOptions = [
  { label: '全部', value: '' },
  { label: '全校', value: 'ALL' },
  { label: '班级', value: 'CLASS' },
]

const statusTagMap = {
  0: { type: 'info', label: '草稿' },
  1: { type: 'success', label: '已发布' },
}

const scopeTagMap = {
  'ALL': { type: 'primary', label: '全校' },
  'CLASS': { type: 'warning', label: '班级' },
}

// ==================== 数据加载 ====================
async function fetchData() {
  loading.value = true
  try {
    const params = {
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
    }
    if (filters.title) params.title = filters.title
    if (filters.scope) params.scope = filters.scope
    if (filters.status !== null && filters.status !== '') params.status = filters.status

    const res = await request.get('/admin/announcements', { params })
    tableData.value = res.data.records
    pagination.total = res.data.total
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
  filters.scope = ''
  filters.status = null
  pagination.pageNo = 1
  fetchData()
}

function handlePageChange(page) {
  pagination.pageNo = page
  fetchData()
}

// ==================== 新增/编辑 ====================
function openCreateDialog() {
  dialogTitle.value = '发布公告'
  isEditing.value = false
  editingId.value = null
  formData.title = ''
  formData.content = ''
  formData.scope = 'ALL'
  formData.classId = null
  formData.status = 1
  dialogVisible.value = true
}

function openEditDialog(row) {
  dialogTitle.value = '编辑公告'
  isEditing.value = true
  editingId.value = row.id
  formData.title = row.title
  formData.content = row.content
  formData.scope = row.scope
  formData.classId = row.classId
  formData.status = row.status
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!formData.title.trim()) {
    ElMessage.warning('请输入公告标题')
    return
  }
  if (!formData.content.trim()) {
    ElMessage.warning('请输入公告内容')
    return
  }

  submitting.value = true
  try {
    const payload = {
      title: formData.title,
      content: formData.content,
      scope: formData.scope,
      classId: formData.scope === 'CLASS' ? formData.classId : null,
      status: formData.status,
    }

    if (isEditing.value) {
      await request.put(`/admin/announcements/${editingId.value}`, payload)
      ElMessage.success('公告更新成功')
    } else {
      await request.post('/admin/announcements', payload)
      ElMessage.success('公告创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitting.value = false
  }
}

// ==================== 发布/下架 ====================
async function handleTogglePublish(row) {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 1 ? '发布' : '下架'
  try {
    await ElMessageBox.confirm(`确定要${action}该公告吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await request.put(`/admin/announcements/${row.id}/publish`, null, {
      params: { status: newStatus },
    })
    ElMessage.success(`公告已${action}`)
    fetchData()
  } catch {
    // 取消操作
  }
}

// ==================== 删除 ====================
async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定要删除该公告吗？删除后无法恢复。', '警告', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'error',
    })
    await request.delete(`/admin/announcements/${row.id}`)
    ElMessage.success('公告已删除')
    fetchData()
  } catch {
    // 取消操作
  }
}

// ==================== 初始化 ====================
onMounted(() => {
  fetchData()
  fetchClasses()
})
</script>

<template>
  <div class="page-container">
    <div class="glass-card" style="padding: 24px;">
      <!-- 顶部操作栏 -->
      <div class="page-header">
        <h2 class="page-title">公告管理</h2>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">
          发布公告
        </el-button>
      </div>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <el-input
          v-model="filters.title"
          placeholder="搜索标题..."
          clearable
          style="width: 220px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="filters.scope"
          placeholder="发布范围"
          clearable
          style="width: 140px"
        >
          <el-option
            v-for="opt in scopeOptions"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-select
          v-model="filters.status"
          placeholder="状态"
          clearable
          style="width: 140px"
        >
          <el-option
            v-for="opt in statusOptions"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>

      <!-- 数据表格 -->
      <el-table
        :data="tableData"
        v-loading="loading"
        stripe
        style="width: 100%; margin-top: 16px;"
      >
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="title" label="公告标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="发布范围" width="180" align="center">
          <template #default="{ row }">
            <el-tag :type="scopeTagMap[row.scope]?.type || 'info'" size="small">
              {{ scopeTagMap[row.scope]?.label || row.scope }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="160" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagMap[row.status]?.type || 'info'" size="small">
              {{ statusTagMap[row.status]?.label || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="240" align="center" />
        <el-table-column label="操作" width="240" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEditDialog(row)">
              编辑
            </el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" size="small" @click="handleTogglePublish(row)">
              {{ row.status === 1 ? '下架' : '发布' }}
            </el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.pageNo"
          :page-size="pagination.pageSize"
          :total="pagination.total"
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="680px"
      :close-on-click-modal="false"
    >
      <el-form label-width="80px" label-position="right">
        <el-form-item label="公告标题" required>
          <el-input
            v-model="formData.title"
            placeholder="请输入公告标题"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="公告内容" required>
          <el-input
            v-model="formData.content"
            type="textarea"
            :rows="8"
            placeholder="请输入公告正文..."
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="发布范围" required>
          <el-radio-group v-model="formData.scope">
            <el-radio value="ALL">全校公告</el-radio>
            <el-radio value="CLASS">班级公告</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="formData.scope === 'CLASS'" label="选择班级">
          <el-select v-model="formData.classId" placeholder="请选择班级" style="width: 260px">
            <el-option v-for="c in classOptions" :key="c.id" :label="c.className" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="formData.status">
            <el-radio :value="1">立即发布</el-radio>
            <el-radio :value="0">存为草稿</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ isEditing ? '保存修改' : '发布公告' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}
</style>
