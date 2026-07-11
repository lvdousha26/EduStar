<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete, CopyDocument } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

const loading = ref(false)
const classes = ref([])
const courses = ref([])

const dialogVisible = ref(false)
const dialogTitle = ref('新增班级')
const isEditing = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({ className: '', courseId: null })
const formRules = {
  className: [{ required: true, message: '请输入班级名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }]
}

const memberDialog = ref(false)
const memberClassId = ref(null)
const memberClassName = ref('')
const members = ref([])
const addStudentId = ref(null)

async function fetchClasses() {
  loading.value = true
  try {
    const res = await request.get('/admin/classes')
    classes.value = res.data || []
  } finally { loading.value = false }
}

async function fetchCourses() {
  try {
    const res = await request.get('/admin/courses')
    courses.value = (res.data || []).filter(c => c.status === 1)
  } catch { courses.value = [] }
}

function openCreate() {
  isEditing.value = false; editId.value = null
  dialogTitle.value = '新增班级'; resetForm(); dialogVisible.value = true
}

function openEdit(row) {
  isEditing.value = true; editId.value = row.id
  dialogTitle.value = '编辑班级'
  form.className = row.className; form.courseId = row.courseId
  dialogVisible.value = true
}

function resetForm() { form.className = ''; form.courseId = null }

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (isEditing.value) {
      await request.put(`/admin/classes/${editId.value}`, form)
      ElMessage.success('班级已更新')
    } else {
      await request.post('/admin/classes', form)
      ElMessage.success('班级创建成功')
    }
    dialogVisible.value = false; fetchClasses()
  } finally { submitting.value = false }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定解散班级「${row.className}」？`, '解散确认', { type: 'warning' })
    await request.delete(`/admin/classes/${row.id}`)
    ElMessage.success('班级已解散'); fetchClasses()
  } catch { }
}

function copyCode(code) {
  navigator.clipboard.writeText(code)
  ElMessage.success('邀请码已复制')
}

async function openMembers(row) {
  memberClassId.value = row.id
  memberClassName.value = row.className
  addStudentId.value = null
  await fetchMembers()
  memberDialog.value = true
}

async function fetchMembers() {
  try {
    const res = await request.get(`/admin/classes/${memberClassId.value}/members`)
    members.value = res.data || []
  } catch { members.value = [] }
}

async function handleAddStudent() {
  if (!addStudentId.value) { ElMessage.warning('请输入学生ID'); return }
  try {
    await request.post(`/admin/classes/${memberClassId.value}/members`, { userId: addStudentId.value })
    ElMessage.success('添加成功'); addStudentId.value = null; fetchMembers()
  } catch { }
}

async function handleRemoveStudent(userId, name) {
  try {
    await ElMessageBox.confirm(`确定将「${name}」从班级移出？`, '确认', { type: 'warning' })
    await request.delete(`/admin/classes/${memberClassId.value}/members/${userId}`)
    ElMessage.success('已移出'); fetchMembers()
  } catch { }
}

onMounted(() => { fetchClasses(); fetchCourses() })
</script>

<template>
  <div class="page-container">
    <div class="page-header">
      <h2>班级管理</h2>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增班级</el-button>
    </div>

    <div class="glass-card table-card">
      <el-table :data="classes" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="className" label="班级名称" min-width="150" />
        <el-table-column prop="courseName" label="所属课程" min-width="130" />
        <el-table-column prop="teacherName" label="教师" width="100" />
        <el-table-column prop="studentCount" label="人数" width="60" />
        <el-table-column label="邀请码" width="120">
          <template #default="{ row }">
            <span class="invite-code">{{ row.inviteCode }}</span>
            <el-button size="small" text :icon="CopyDocument" @click="copyCode(row.inviteCode)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openMembers(row)">成员</el-button>
            <el-button size="small" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="handleDelete(row)">解散</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="460px" :close-on-click-modal="false"
      @closed="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="班级名称" prop="className">
          <el-input v-model="form.className" placeholder="如：数据结构1班" maxlength="128" />
        </el-form-item>
        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="form.courseId" placeholder="请选择课程" style="width: 100%">
            <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="memberDialog" :title="memberClassName + ' - 成员列表'" width="560px">
      <div style="margin-bottom: 12px; display: flex; gap: 8px;">
        <el-input-number v-model="addStudentId" placeholder="学生ID" :min="1" style="width: 150px" />
        <el-button type="primary" @click="handleAddStudent">添加学生</el-button>
      </div>
      <el-table :data="members" stripe max-height="360">
        <el-table-column prop="userId" label="ID" width="60" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="studentEmail" label="邮箱" min-width="180" />
        <el-table-column prop="studentMajor" label="专业" width="100" />
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button size="small" type="danger" @click="handleRemoveStudent(row.userId, row.studentName)">移出</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped>
.page-container { padding: 20px 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; }
.page-header h2 { font-size: 20px; font-weight: 600; color: var(--color-text-primary); margin: 0; }
.table-card { padding: 16px; border-radius: var(--radius-card); }
.invite-code { font-family: monospace; font-size: 15px; letter-spacing: 2px; color: var(--color-primary); }
</style>
