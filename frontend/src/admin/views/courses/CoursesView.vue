<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, Edit, Delete, ArrowRight } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

// ==================== 状态 ====================
const loading = ref(false)
const courses = ref([])
const searchName = ref('')
const filterStatus = ref(null)
const expandedCourse = ref(null) // 当前展开章节的课程ID
const chaptersMap = reactive({}) // { courseId: [chapters] }
const expandRowKeys = ref([]) // el-table expand 控制

const teachers = ref([])

// ---------- 课程弹窗 ----------
const dialogVisible = ref(false)
const dialogTitle = ref('新增课程')
const isEditing = ref(false)
const editId = ref(null)
const submitting = ref(false)
const formRef = ref(null)
const form = reactive({
  name: '', teacherId: null, description: '',
  credits: 0, hours: 0, tags: '', coverImage: '', status: 1
})
const formRules = {
  name: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  teacherId: [{ required: true, message: '请选择授课教师', trigger: 'change' }]
}
const coverUploading = ref(false)

async function handleCoverUpload(file) {
  coverUploading.value = true
  const formData = new FormData()
  formData.append('file', file.raw)
  try {
    const res = await request.post('/admin/courses/upload', formData)
    form.coverImage = res.data
    ElMessage.success('封面上传成功')
  } catch { ElMessage.error('上传失败') }
  finally { coverUploading.value = false }
}

// ---------- 章节弹窗 ----------
const chapterDialog = ref(false)
const chapterTitle = ref('新增章节')
const chapterEditing = ref(false)
const chapterEditId = ref(null)
const chapterSubmitting = ref(false)
const chapterFormRef = ref(null)
const chapterForm = reactive({ chapterName: '', sortOrder: 0, content: '', videoUrl: '' })
const videoUploading = ref(false)
const videoFileName = ref('')

// ==================== 数据获取 ====================
async function fetchCourses() {
  loading.value = true
  try {
    const params = {}
    if (searchName.value) params.name = searchName.value
    if (filterStatus.value !== null && filterStatus.value !== '') params.status = filterStatus.value
    const res = await request.get('/admin/courses', { params })
    courses.value = res.data || []
  } finally { loading.value = false }
}

async function fetchTeachers() {
  try {
    const res = await request.get('/admin/users', { params: { role: 'TEACHER' } })
    teachers.value = res.data || []
  } catch { teachers.value = [] }
}

async function fetchChapters(courseId) {
  if (chaptersMap[courseId]) return
  try {
    const res = await request.get(`/courses/${courseId}/chapters`)
    chaptersMap[courseId] = res.data || []
  } catch { chaptersMap[courseId] = [] }
}

function toggleExpand(row) {
  const courseId = row.id
  if (expandedCourse.value === courseId) {
    expandedCourse.value = null
    expandRowKeys.value = []
  } else {
    expandedCourse.value = courseId
    expandRowKeys.value = [courseId]
    fetchChapters(courseId)
  }
}

// ==================== 课程CRUD ====================
function handleSearch() { fetchCourses() }
function handleReset() { searchName.value = ''; filterStatus.value = null; fetchCourses() }

function openCreateDialog() {
  isEditing.value = false; editId.value = null; dialogTitle.value = '新增课程'; resetForm(); dialogVisible.value = true
}
function openEditDialog(row) {
  isEditing.value = true; editId.value = row.id; dialogTitle.value = '编辑课程'
  form.name = row.name; form.teacherId = row.teacherId
  form.description = row.description || ''; form.credits = row.credits || 0; form.hours = row.hours || 0
  form.tags = row.tags || ''; form.coverImage = row.coverImage || ''; form.status = row.status
  dialogVisible.value = true
}
function resetForm() {
  form.name = ''; form.teacherId = null; form.description = ''
  form.credits = 0; form.hours = 0; form.tags = ''; form.coverImage = ''; form.status = 1
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = { ...form }
    if (isEditing.value) {
      await request.put(`/admin/courses/${editId.value}`, payload)
      ElMessage.success('课程更新成功')
    } else {
      await request.post('/admin/courses', payload)
      ElMessage.success('课程创建成功')
    }
    dialogVisible.value = false
    fetchCourses()
  } finally { submitting.value = false }
}

async function handleToggle(row) {
  try {
    await request.patch(`/admin/courses/${row.id}/toggle`)
    ElMessage.success(row.status === 1 ? '已下架' : '已上架')
    fetchCourses()
  } catch { }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除课程「${row.name}」？章节和数据也将删除。`, '删除确认', {
      confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning'
    })
    await request.delete(`/admin/courses/${row.id}`)
    ElMessage.success('课程已删除')
    fetchCourses()
  } catch { }
}

// ==================== 章节CRUD ====================
function openChapterCreate(courseId) {
  chapterEditing.value = false; chapterEditId.value = null
  chapterTitle.value = '新增章节'
  chapterForm.chapterName = ''; chapterForm.sortOrder = getNextSort(courseId); chapterForm.content = ''; chapterForm.videoUrl = ''; videoFileName.value = ''
  chapterDialog.value = true
}
function openChapterEdit(courseId, ch) {
  chapterEditing.value = true; chapterEditId.value = ch.id
  chapterTitle.value = '编辑章节'
  chapterForm.chapterName = ch.chapterName; chapterForm.sortOrder = ch.sortOrder ?? 0
  chapterForm.content = ch.content || ''; chapterForm.videoUrl = ch.videoUrl || ''
  videoFileName.value = ch.videoUrl ? ch.videoUrl.split('/').pop() : ''
  chapterDialog.value = true
}
function getNextSort(courseId) {
  const chs = chaptersMap[courseId] || []
  return chs.length + 1
}

async function handleVideoUpload(file) {
  videoUploading.value = true
  videoFileName.value = file.name
  try {
    const formData = new FormData()
    formData.append('file', file.raw)
    const res = await request.post('/admin/chapters/upload-video', formData)
    chapterForm.videoUrl = res.data
    ElMessage.success('视频上传成功: ' + file.name)
  } catch (e) {
    videoFileName.value = ''
    ElMessage.error('上传失败: ' + (e?.response?.data?.message || '请检查文件大小是否超过限制'))
  }
  finally { videoUploading.value = false }
}

function removeVideo() {
  chapterForm.videoUrl = ''
  videoFileName.value = ''
  ElMessage.success('视频已移除，保存后生效')
}

async function handleChapterSubmit() {
  const valid = await chapterFormRef.value.validate().catch(() => false)
  if (!valid) return
  chapterSubmitting.value = true
  try {
    const courseId = expandedCourse.value
    if (chapterEditing.value) {
      await request.put(`/admin/chapters/${chapterEditId.value}`, {
        chapterName: chapterForm.chapterName, courseId, sortOrder: chapterForm.sortOrder,
        content: chapterForm.content, videoUrl: chapterForm.videoUrl
      })
      ElMessage.success('章节更新成功')
    } else {
      await request.post('/admin/chapters', {
        chapterName: chapterForm.chapterName, courseId, sortOrder: chapterForm.sortOrder,
        content: chapterForm.content, videoUrl: chapterForm.videoUrl
      })
      ElMessage.success('章节创建成功')
    }
    chapterDialog.value = false
    delete chaptersMap[courseId] // 刷新缓存
    fetchChapters(courseId)
  } finally { chapterSubmitting.value = false }
}

async function handleChapterDelete(ch) {
  try {
    await ElMessageBox.confirm(`确定删除章节「${ch.chapterName}」？`, '删除确认', { type: 'warning' })
    await request.delete(`/admin/chapters/${ch.id}`)
    ElMessage.success('章节已删除')
    const courseId = expandedCourse.value
    delete chaptersMap[courseId]
    fetchChapters(courseId)
  } catch { }
}

function getChapters(courseId) {
  return chaptersMap[courseId] || []
}

onMounted(() => { fetchCourses(); fetchTeachers() })
</script>

<template>
  <div class="courses-admin">
    <div class="page-header">
      <h2>课程管理</h2>
      <el-button type="primary" :icon="Plus" class="header-add-btn" @click="openCreateDialog">新增课程</el-button>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar glass-card">
      <el-input v-model="searchName" placeholder="课程名称" clearable style="width: 200px" @keyup.enter="handleSearch" />
      <el-select v-model="filterStatus" placeholder="上下架状态" clearable style="width: 140px">
        <el-option label="上架" :value="1" />
        <el-option label="下架" :value="0" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="handleSearch">搜索</el-button>
      <el-button :icon="Refresh" @click="handleReset">重置</el-button>
    </div>

    <!-- 课程列表 -->
    <div class="glass-card table-card">
      <el-table :data="courses" v-loading="loading" stripe style="width: 100%" row-key="id"
        :expand-row-keys="expandRowKeys" @expand-change="(row, rows) => {
          const latest = rows[rows.length - 1]
          if (latest) { expandRowKeys = [latest.id]; expandedCourse = latest.id; fetchChapters(latest.id) }
          else { expandedCourse = null; expandRowKeys = [] }
        }">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="chapter-panel">
              <div class="chapter-header">
                <span class="chapter-title">📂 课程目录</span>
                <el-button size="small" class="action-btn chapter-add-btn" :icon="Plus" @click="openChapterCreate(row.id)">
                  新增章节
                </el-button>
              </div>
              <div v-if="getChapters(row.id).length === 0" class="chapter-empty">
                暂无章节，点击上方按钮添加
              </div>
              <div v-else class="chapter-list">
                <div v-for="ch in getChapters(row.id)" :key="ch.id" class="chapter-item">
                  <span class="chapter-icon">📝</span>
                  <span class="chapter-name">{{ ch.chapterName }}</span>
                  <span class="chapter-sort">排序: {{ ch.sortOrder }}</span>
                  <div class="chapter-actions">
                    <el-button size="small" text class="action-btn action-edit" :icon="Edit" @click="openChapterEdit(row.id, ch)">编辑</el-button>
                    <el-button size="small" text class="action-btn action-delete" :icon="Delete" @click="handleChapterDelete(ch)">删除</el-button>
                  </div>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="id" label="ID" width="50" />
        <el-table-column prop="name" label="课程名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="教师" width="80">
          <template #default="{ row }">{{ row.realName || row.teacherName || row.teacherId }}</template>
        </el-table-column>
        <el-table-column prop="credits" label="学分" width="60" />
        <el-table-column prop="hours" label="课时" width="60" />
        <el-table-column prop="tags" label="标签" width="140" show-overflow-tooltip />
        <el-table-column label="状态" width="70">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <div class="action-btns">
              <el-button size="small" text class="action-btn action-edit" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
              <el-button size="small" text class="action-btn" :class="row.status === 1 ? 'action-down' : 'action-up'"
                @click="handleToggle(row)">
                {{ row.status === 1 ? '下架' : '上架' }}
              </el-button>
              <el-button size="small" text class="action-btn action-delete" :icon="Delete" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 课程弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px" :close-on-click-modal="false"
      @closed="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入课程名称" maxlength="128" />
        </el-form-item>
        <el-form-item label="授课教师" prop="teacherId">
          <el-select v-model="form.teacherId" placeholder="请选择授课教师" style="width: 100%">
            <el-option v-for="t in teachers" :key="t.id" :label="t.realName || t.username" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="学分"><el-input-number v-model="form.credits" :min="0" :max="20" /></el-form-item>
        <el-form-item label="课时"><el-input-number v-model="form.hours" :min="0" :max="200" /></el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="逗号分隔，如：Python,AI,入门" maxlength="256" />
        </el-form-item>
        <el-form-item label="课程介绍">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入课程介绍" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="课程封面">
          <div style="display: flex; gap: 12px; align-items: flex-start;">
            <div>
              <el-upload :auto-upload="false" :show-file-list="false"
                accept="image/*" :on-change="handleCoverUpload" :disabled="coverUploading">
                <el-button :loading="coverUploading" size="small">
                  {{ coverUploading ? '上传中...' : '上传封面' }}
                </el-button>
              </el-upload>
            </div>
            <img v-if="form.coverImage" :src="form.coverImage"
              style="width: 120px; height: 68px; object-fit: cover; border-radius: 6px; border: 1px solid #eee;" />
          </div>
        </el-form-item>
        <el-form-item label="上架状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 章节弹窗 -->
    <el-dialog v-model="chapterDialog" :title="chapterTitle" width="460px" :close-on-click-modal="false"
      @closed="chapterFormRef?.resetFields()">
      <el-form ref="chapterFormRef" :model="chapterForm" label-width="90px"
        :rules="{ chapterName: [{ required: true, message: '请输入章节名称', trigger: 'blur' }] }">
        <el-form-item label="章节名称" prop="chapterName">
          <el-input v-model="chapterForm.chapterName" placeholder="如：第一章：基础语法" maxlength="100" />
        </el-form-item>
        <el-form-item label="文字内容">
          <el-input v-model="chapterForm.content" type="textarea" :rows="4" placeholder="章节文字说明（可选）" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="chapterForm.sortOrder" :min="0" :max="99" />
        </el-form-item>
        <el-form-item label="视频">
          <div style="width: 100%">
            <div style="display: flex; gap: 8px; align-items: center;">
              <el-upload :auto-upload="false" :show-file-list="false" accept="video/*"
                :on-change="handleVideoUpload" :disabled="videoUploading">
                <el-button :loading="videoUploading" size="small">
                  {{ videoUploading ? '上传中...' : chapterForm.videoUrl ? '更换视频' : '上传视频' }}
                </el-button>
              </el-upload>
              <el-button v-if="chapterForm.videoUrl" size="small" type="danger" plain @click="removeVideo">
                删除视频
              </el-button>
            </div>
            <div v-if="chapterForm.videoUrl" style="margin-top: 8px; padding: 8px; background: #f6fcf4; border-radius: 6px; font-size: 12px;">
              <div style="color: #67c23a; font-weight: 500;">已上传视频</div>
              <div v-if="videoFileName" style="color: var(--color-text-secondary);">
                文件名：{{ videoFileName }}
              </div>
              <div style="color: var(--color-text-secondary); word-break: break-all;">
                地址：{{ chapterForm.videoUrl }}
              </div>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialog = false">取消</el-button>
        <el-button type="primary" :loading="chapterSubmitting" @click="handleChapterSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.courses-admin { padding: 20px 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; }
.page-header h2 { font-size: 20px; font-weight: 600; color: var(--color-text-primary); margin: 0; }
.header-add-btn { border-radius: 8px; padding: 8px 18px; font-weight: 500; }
.filter-bar { display: flex; gap: 12px; align-items: center; padding: 16px; margin-bottom: 16px; border-radius: var(--radius-card); }
.table-card { padding: 16px; border-radius: var(--radius-card); }

/* 章节展开 */
.chapter-panel { padding: 8px 0; }
.chapter-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.chapter-title { font-size: 14px; font-weight: 600; color: var(--color-text-primary); }
.chapter-empty { font-size: 13px; color: var(--color-text-secondary); padding: 12px 0; text-align: center; }
.chapter-list { display: flex; flex-direction: column; gap: 6px; }
.chapter-item { display: flex; align-items: center; gap: 10px; padding: 8px 12px; border-radius: 8px; background: rgba(64,158,255,0.04); font-size: 14px; }
.chapter-icon { flex-shrink: 0; }
.chapter-name { flex: 1; color: var(--color-text-primary); font-weight: 500; }
.chapter-sort { font-size: 12px; color: var(--color-text-secondary); margin-right: 8px; }
.chapter-actions { display: flex; gap: 2px; flex-shrink: 0; }

/* ========== 统一操作按钮 ========== */
.action-btns { display: flex; gap: 2px; }
.action-btn {
  border-radius: 6px !important;
  padding: 4px 10px !important;
  font-size: 13px !important;
  transition: all 0.2s;
}
.action-btn:hover {
  background: #f0f0f0 !important;
}
.action-edit { color: #409eff !important; }
.action-edit:hover { background: rgba(64, 158, 255, 0.08) !important; }
.action-down { color: #e6a23c !important; }
.action-down:hover { background: rgba(230, 162, 60, 0.08) !important; }
.action-up { color: #67c23a !important; }
.action-up:hover { background: rgba(103, 194, 58, 0.08) !important; }
.action-delete { color: #f56c6c !important; }
.action-delete:hover { background: rgba(245, 108, 108, 0.08) !important; }

/* 新增章节按钮 */
.chapter-add-btn {
  color: #409eff !important;
  border-radius: 6px !important;
  padding: 4px 12px !important;
  font-size: 13px !important;
}
.chapter-add-btn:hover {
  background: rgba(64, 158, 255, 0.08) !important;
}
</style>
