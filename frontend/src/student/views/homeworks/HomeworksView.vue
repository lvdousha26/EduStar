<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/shared/utils/request'

const loading = ref(false)
const items = ref([])
const submitting = ref(false)

// 详情/提交弹窗
const detailVisible = ref(false)
const currentHomework = ref(null)
const mySubmission = ref(null)
const submitContent = ref('')
const submitFile = ref(null)
const fileUrl = ref('')
const fileUploading = ref(false)

const isOverdue = computed(() => {
  if (!currentHomework.value?.deadline) return false
  return new Date(currentHomework.value.deadline) < new Date()
})

const hasSubmitted = computed(() => !!mySubmission.value)
const isGraded = computed(() => mySubmission.value?.score != null)

async function fetchItems() {
  loading.value = true
  try {
    const res = await request.get('/student/homeworks')
    items.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function openDetail(homework) {
  currentHomework.value = homework
  submitContent.value = ''
  submitFile.value = null
  fileUrl.value = ''
  mySubmission.value = null
  detailVisible.value = true

  try {
    // 获取作业详情和我的提交
    const [detailRes, subRes] = await Promise.all([
      request.get(`/student/homeworks/${homework.id}`),
      request.get(`/student/homeworks/${homework.id}/my-submission`),
    ])
    currentHomework.value = detailRes.data || homework
    if (subRes.data) {
      mySubmission.value = subRes.data
      submitContent.value = subRes.data.content || ''
      fileUrl.value = subRes.data.fileUrl || ''
    }
  } catch {
    // 获取失败时保留原始数据
  }
}

async function handleFileUpload(file) {
  fileUploading.value = true
  const formData = new FormData()
  formData.append('file', file.raw)
  try {
    const res = await request.post('/student/homeworks/upload', formData)
    fileUrl.value = res.data
    submitFile.value = file
    ElMessage.success('文件上传成功: ' + file.name)
  } catch { ElMessage.error('上传失败') }
  finally { fileUploading.value = false }
}

async function handleSubmit() {
  if (!submitContent.value.trim()) {
    ElMessage.warning('请输入提交内容')
    return
  }
  submitting.value = true
  try {
    await request.post(`/student/homeworks/${currentHomework.value.id}/submit`, {
      content: submitContent.value,
      fileUrl: fileUrl.value,
    })
    ElMessage.success(hasSubmitted.value ? '重新提交成功' : '提交成功')
    const res = await request.get(`/student/homeworks/${currentHomework.value.id}/my-submission`)
    if (res.data) {
      mySubmission.value = res.data
    }
    fetchItems()
  } finally {
    submitting.value = false
  }
}

function formatTime(time) {
  if (!time) return '-'
  return time.replace('T', ' ').substring(0, 16)
}

function getStatusTag(homework) {
  if (homework.submitted) {
    return { text: '已提交', type: 'success' }
  }
  if (new Date(homework.deadline) < new Date()) {
    return { text: '已截止', type: 'danger' }
  }
  return { text: '待提交', type: 'warning' }
}

const route = useRoute()

onMounted(async () => {
  await fetchItems()
  const openId = route.query.open
  if (openId) {
    const hw = items.value.find(h => String(h.id) === String(openId))
    if (hw) openDetail(hw)
  }
})
</script>

<template>
  <div class="homeworks-student">
    <div class="page-header">
      <h2>我的作业</h2>
    </div>

    <div v-if="items.length === 0 && !loading" class="empty-state">
      <el-empty description="暂无作业" />
    </div>

    <div v-loading="loading" class="homework-grid">
      <div
        v-for="item in items"
        :key="item.id"
        class="homework-card glass-card"
        @click="openDetail(item)"
      >
        <div class="card-header">
          <h3 class="card-title">{{ item.title }}</h3>
          <el-tag :type="getStatusTag(item).type" size="small">
            {{ getStatusTag(item).text }}
          </el-tag>
        </div>
        <div class="card-meta">
          <span>{{ item.className || `班级${item.classId}` }}</span>
          <span>·</span>
          <span>{{ item.teacherName || '教师' + item.teacherId }}</span>
        </div>
        <div class="card-deadline">
          <span>截止：{{ formatTime(item.deadline) }}</span>
        </div>
      </div>
    </div>

    <!-- 作业详情/提交弹窗 -->
    <el-dialog
      v-model="detailVisible"
      :title="currentHomework?.title || '作业详情'"
      width="640px"
      :close-on-click-modal="false"
    >
      <div v-if="currentHomework" class="detail-content">
        <div class="detail-meta">
          <el-descriptions :column="2" size="small" border>
            <el-descriptions-item label="班级">
              {{ currentHomework.className || `班级${currentHomework.classId}` }}
            </el-descriptions-item>
            <el-descriptions-item label="教师">
              {{ currentHomework.teacherName || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="截止时间">
              <span :class="{ 'text-danger': isOverdue }">
                {{ formatTime(currentHomework.deadline) }}
              </span>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag v-if="hasSubmitted" type="success">已提交</el-tag>
              <el-tag v-else-if="isOverdue" type="danger">已截止</el-tag>
              <el-tag v-else type="warning">待提交</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="detail-section">
          <h4>作业内容</h4>
          <div class="homework-content">{{ currentHomework.content }}</div>
        </div>

        <!-- 已批改：显示评分 -->
        <div v-if="mySubmission && mySubmission.score != null" class="detail-section">
          <h4>批改结果</h4>
          <el-alert type="success" :closable="false">
            <template #title>
              评分：{{ mySubmission.score }} / 100
            </template>
            <template v-if="mySubmission.comment" #default>
              {{ mySubmission.comment }}
            </template>
          </el-alert>
        </div>

        <!-- 提交区域 -->
        <div class="detail-section">
          <h4>{{ hasSubmitted ? '我的提交（可重新提交）' : '提交作业' }}</h4>
          <el-input
            v-model="submitContent"
            type="textarea"
            :rows="6"
            :placeholder="isGraded ? '作业已批改，无法修改' : '请输入作业内容...'"
            :disabled="(isOverdue && !hasSubmitted) || isGraded"
          />
          <!-- 文件上传 -->
          <div style="margin-top: 10px;">
            <el-upload :auto-upload="false" :show-file-list="false"
              accept=".txt,.pdf,.doc,.docx,.zip,.rar,.7z"
              :on-change="handleFileUpload" :disabled="fileUploading || (isOverdue && !hasSubmitted) || isGraded">
              <el-button :loading="fileUploading" size="small">
                {{ fileUploading ? '上传中...' : fileUrl ? '更换文件' : '上传文件(txt等)' }}
              </el-button>
            </el-upload>
            <span v-if="submitFile" style="margin-left: 8px; font-size: 13px; color: #67c23a;">
              {{ submitFile.name }}
            </span>
            <span v-else-if="fileUrl" style="margin-left: 8px; font-size: 13px; color: var(--color-text-secondary);">
              {{ fileUrl.split('/').pop() }}
            </span>
          </div>
          <div class="submit-bar">
            <span v-if="isOverdue && !hasSubmitted" class="text-danger">
              已超过截止时间，无法提交
            </span>
            <span v-else-if="hasSubmitted" class="text-submitted">
              提交时间：{{ formatTime(mySubmission.submitTime) }}
              <template v-if="mySubmission.score != null">
                | 评分：{{ mySubmission.score }}/100
              </template>
            </span>
            <template v-if="isGraded">
              <span class="text-submitted">已批改，无法修改</span>
            </template>
            <el-button
              v-else-if="!isOverdue || hasSubmitted"
              type="primary"
              :loading="submitting"
              @click="handleSubmit"
            >
              {{ hasSubmitted ? '重新提交' : '提交' }}
            </el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.homeworks-student {
  padding: 24px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-header h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.empty-state {
  display: flex;
  justify-content: center;
  padding: 80px 0;
}

.homework-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
}

.homework-card {
  padding: 20px;
  cursor: pointer;
  transition: transform var(--transition-fast), box-shadow var(--transition-fast);
  border-radius: var(--radius-card);
}

.homework-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-card-hover);
  background: #f5f5f5;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-meta {
  font-size: 13px;
  color: var(--color-text-secondary);
  margin-bottom: 8px;
  display: flex;
  gap: 6px;
}

.card-deadline {
  font-size: 13px;
  color: var(--color-text-secondary);
}

/* 详情弹窗 */
.detail-content {
  max-height: 60vh;
  overflow-y: auto;
}

.detail-meta {
  margin-bottom: 20px;
}

.detail-section {
  margin-bottom: 20px;
}

.detail-section h4 {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 10px;
}

.homework-content {
  background: var(--bg-page);
  border-radius: 8px;
  padding: 14px;
  font-size: 14px;
  color: var(--color-text-regular);
  line-height: 1.6;
  white-space: pre-wrap;
}

.submit-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}

.text-danger {
  color: var(--color-danger);
  font-size: 13px;
}

.text-submitted {
  color: var(--color-text-secondary);
  font-size: 13px;
}
</style>
