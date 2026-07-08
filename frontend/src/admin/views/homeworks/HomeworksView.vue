<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, Edit, Delete, View } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const loading = ref(false)
const items = ref([])

// 筛选
const filterClassId = ref(null)
const classOptions = ref([])

// 弹窗状态
const dialogVisible = ref(false)
const dialogTitle = ref('发布作业')
const isEditing = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)

// 批改弹窗
const gradeVisible = ref(false)
const gradeHomeworkId = ref(null)
const submissions = ref([])
const submissionsLoading = ref(false)

// 评分弹窗
const gradeFormVisible = ref(false)
const gradeForm = reactive({ submissionId: null, score: null, comment: '' })

// 内容预览
const contentPreviewVisible = ref(false)
const previewContent = ref('')
const previewStudent = ref('')

function showContent(row) {
  previewStudent.value = row.studentName
  previewContent.value = row.content || ''
  contentPreviewVisible.value = true
}
const gradeSubmitting = ref(false)
const gradeFormRef = ref(null)

const form = reactive({
  title: '',
  content: '',
  classId: null,
  deadline: '',
})

const formRules = {
  title: [{ required: true, message: '请输入作业标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入作业内容', trigger: 'blur' }],
  classId: [{ required: true, message: '请选择班级', trigger: 'change' }],
  deadline: [{ required: true, message: '请选择截止时间', trigger: 'change' }],
}

const statusText = computed(() => {
  const now = new Date()
  return (deadline) => {
    if (!deadline) return ''
    return new Date(deadline) < now ? '已截止' : '进行中'
  }
})

async function fetchClasses() {
  try {
    const res = await request.get('/admin/classes')
    const teacherId = auth.user?.userId
    classOptions.value = (res.data || []).filter(c => !teacherId || c.teacherId === teacherId)
  } catch { ElMessage.error('加载班级列表失败') }
}

async function fetchItems() {
  loading.value = true
  try {
    const res = await request.get('/admin/homeworks')
    items.value = res.data || []
  } finally {
    loading.value = false
  }
}

function handleSearch() { fetchItems() }
function handleReset() {
  filterClassId.value = null
  fetchItems()
}

function resetForm() {
  form.title = ''
  form.content = ''
  form.classId = null
  form.deadline = ''
  formRef.value?.resetFields()
}

function openCreateDialog() {
  isEditing.value = false
  editId.value = null
  dialogTitle.value = '发布作业'
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEditing.value = true
  editId.value = row.id
  dialogTitle.value = '编辑作业'
  form.title = row.title
  form.content = row.content
  form.classId = row.classId
  form.deadline = row.deadline
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      title: form.title,
      content: form.content,
      classId: form.classId,
      deadline: form.deadline,
    }
    if (isEditing.value) {
      await request.put(`/admin/homeworks/${editId.value}`, payload)
      ElMessage.success('更新成功')
    } else {
      await request.post('/admin/homeworks', payload)
      ElMessage.success('发布成功')
    }
    dialogVisible.value = false
    fetchItems()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(
    `确定删除作业「${row.title}」吗？`,
    '删除确认',
    { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' },
  )
  await request.delete(`/admin/homeworks/${row.id}`)
  ElMessage.success('已删除')
  fetchItems()
}

async function openGradeDialog(row) {
  gradeHomeworkId.value = row.id
  gradeVisible.value = true
  submissionsLoading.value = true
  try {
    const res = await request.get(`/admin/homeworks/${row.id}/submissions`)
    submissions.value = res.data || []
  } finally {
    submissionsLoading.value = false
  }
}

function openGradeForm(submission) {
  gradeForm.submissionId = submission.id
  gradeForm.score = submission.score
  gradeForm.comment = submission.comment || ''
  gradeFormVisible.value = true
}

async function handleGradeSubmit() {
  const valid = await gradeFormRef.value.validate().catch(() => false)
  if (!valid) return
  gradeSubmitting.value = true
  try {
    await request.put(`/admin/homeworks/submissions/${gradeForm.submissionId}/grade`, {
      score: gradeForm.score,
      comment: gradeForm.comment,
    })
    ElMessage.success('批改完成')
    gradeFormVisible.value = false
    // 刷新提交列表
    const res = await request.get(`/admin/homeworks/${gradeHomeworkId.value}/submissions`)
    submissions.value = res.data || []
  } finally {
    gradeSubmitting.value = false
  }
}

function formatTime(time) {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 16)
}

function isOverdue(deadline) {
  return new Date(deadline) < new Date()
}

onMounted(() => {
  fetchClasses()
  fetchItems()
})
</script>

<template>
  <div class="homeworks-admin">
    <div class="page-header">
      <h2>作业管理</h2>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">发布作业</el-button>
    </div>

    <div class="filter-bar glass-card">
      <el-select
        v-model="filterClassId"
        placeholder="选择班级"
        clearable
        style="width: 200px"
      >
        <el-option
          v-for="c in classOptions"
          :key="c.id"
          :label="c.name || c.className"
          :value="c.id"
        />
      </el-select>
      <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
      <el-button :icon="Refresh" @click="handleReset">重置</el-button>
    </div>

    <div class="glass-card table-card">
      <el-table :data="items" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="作业标题" min-width="140" show-overflow-tooltip />
        <el-table-column prop="className" label="班级" width="120">
          <template #default="{ row }">
            {{ row.className || (row.classId ? `班级${row.classId}` : '未指定') }}
          </template>
        </el-table-column>
        <el-table-column prop="teacherName" label="教师" width="100" />
        <el-table-column prop="deadline" label="截止时间" width="160">
          <template #default="{ row }">
            <span :class="{ 'text-danger': isOverdue(row.deadline) }">
              {{ formatTime(row.deadline) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="submissionCount" label="提交数" width="80" />
        <el-table-column prop="createTime" label="创建时间" width="160">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="openGradeDialog(row)">批改</el-button>
            <el-button link type="primary" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="560px"
      :close-on-click-modal="false"
      @closed="formRef?.resetFields()"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="作业标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入作业标题" />
        </el-form-item>
        <el-form-item label="作业内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="5"
            placeholder="请输入作业内容"
          />
        </el-form-item>
        <el-form-item label="所属班级">
          <el-select v-model="form.classId" placeholder="请选择班级" style="width: 100%">
            <el-option
              v-for="c in classOptions"
              :key="c.id"
              :label="c.name || c.className"
              :value="c.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="截止时间" prop="deadline">
          <el-date-picker
            v-model="form.deadline"
            type="datetime"
            placeholder="请选择截止时间"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 批改弹窗 -->
    <el-dialog
      v-model="gradeVisible"
      title="查看提交"
      width="900px"
      :close-on-click-modal="false"
    >
      <el-table :data="submissions" v-loading="submissionsLoading" stripe style="width: 100%" :scrollbar-always-on="false">
        <el-table-column prop="studentName" label="学生" width="80" />
        <el-table-column label="提交内容" min-width="200">
          <template #default="{ row }">
            <span style="cursor: pointer; color: var(--color-primary);" @click="showContent(row)">
              {{ (row.content || '').substring(0, 30) }}{{ (row.content || '').length > 30 ? '...' : '' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="附件" min-width="120">
          <template #default="{ row }">
            <a v-if="row.fileUrl" :href="row.fileUrl" target="_blank"
              style="color: var(--color-primary); font-size: 13px;">
              {{ row.fileUrl.split('/').pop() }}
            </a>
            <span v-else style="color: var(--color-text-secondary); font-size: 13px;">无</span>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" width="150">
          <template #default="{ row }">{{ formatTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column prop="score" label="评分" width="80">
          <template #default="{ row }">
            {{ row.score != null ? row.score : '未批' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openGradeForm(row)">批改</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 评分弹窗 -->
    <el-dialog
      v-model="gradeFormVisible"
      title="批改作业"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form ref="gradeFormRef" :model="gradeForm" label-width="80px">
        <el-form-item
          label="评分"
          prop="score"
          :rules="[
            { required: true, message: '请输入评分', trigger: 'blur' },
            { type: 'number', min: 0, max: 100, message: '评分范围0-100', trigger: 'blur' },
          ]"
        >
          <el-input-number v-model="gradeForm.score" :min="0" :max="100" />
        </el-form-item>
        <el-form-item label="评语" prop="comment">
          <el-input
            v-model="gradeForm.comment"
            type="textarea"
            :rows="3"
            placeholder="请输入评语（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="gradeFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="gradeSubmitting" @click="handleGradeSubmit">
          提交批改
        </el-button>
      </template>
    </el-dialog>

    <!-- 内容预览弹窗 -->
    <el-dialog v-model="contentPreviewVisible" :title="previewStudent + ' 的提交内容'" width="600px">
      <div style="white-space: pre-wrap; line-height: 1.8; font-size: 14px; max-height: 400px; overflow-y: auto;">
        {{ previewContent || '（无文字内容）' }}
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.homeworks-admin {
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

.filter-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 16px;
  margin-bottom: 16px;
  border-radius: var(--radius-card);
}

.table-card {
  padding: 16px;
  border-radius: var(--radius-card);
}

.text-danger {
  color: var(--color-danger);
}
</style>
