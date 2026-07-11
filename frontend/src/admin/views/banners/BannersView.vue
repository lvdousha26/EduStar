<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, Edit, Delete, Upload, Picture } from '@element-plus/icons-vue'
import request from '@/shared/utils/request'
import { getAccessToken } from '@/shared/utils/auth'

// ==================== 状态 ====================
const loading = ref(false)
const banners = ref([])
const searchTitle = ref('')
const filterActive = ref(null)

// 弹窗状态
const dialogVisible = ref(false)
const dialogTitle = ref('新增 Banner')
const isEditing = ref(false)
const editId = ref(null)
const submitting = ref(false)

// 表单
const formRef = ref(null)
const form = reactive({
  title: '',
  subtitle: '',
  buttonText: '',
  buttonLink: '',
  imageUrl: '',
  bgColor: '#667eea',
  sortOrder: 0,
  isActive: true
})

const formRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  sortOrder: [{ required: true, message: '请输入排序序号', trigger: 'blur' }]
}

// 图片上传
const uploadRef = ref(null)
const uploadHeaders = computed(() => {
  const token = getAccessToken()
  return token ? { Authorization: `Bearer ${token}` } : {}
})

// ==================== 数据获取 ====================
async function fetchBanners() {
  loading.value = true
  try {
    const params = {}
    if (searchTitle.value) params.title = searchTitle.value
    if (filterActive.value !== null && filterActive.value !== '') params.isActive = filterActive.value
    const res = await request.get('/admin/banners', { params })
    banners.value = res.data || []
  } catch {
    // 错误已在拦截器中处理
  } finally {
    loading.value = false
  }
}

// ==================== 搜索/重置 ====================
function handleSearch() {
  fetchBanners()
}

function handleReset() {
  searchTitle.value = ''
  filterActive.value = null
  fetchBanners()
}

// ==================== 新增/编辑弹窗 ====================
function openCreateDialog() {
  isEditing.value = false
  editId.value = null
  dialogTitle.value = '新增 Banner'
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  isEditing.value = true
  editId.value = row.id
  dialogTitle.value = '编辑 Banner'
  form.title = row.title
  form.subtitle = row.subtitle || ''
  form.buttonText = row.buttonText || ''
  form.buttonLink = row.buttonLink || ''
  form.imageUrl = normalizeImageUrl(row.imageUrl || '')
  form.bgColor = row.bgColor || '#667eea'
  form.sortOrder = row.sortOrder ?? 0
  form.isActive = row.isActive === true || row.isActive === 1
  dialogVisible.value = true
}


function resetForm() {
  form.title = ''
  form.subtitle = ''
  form.buttonText = ''
  form.buttonLink = ''
  form.imageUrl = ''
  form.bgColor = '#667eea'
  form.sortOrder = 0
  form.isActive = true
  if (uploadRef.value) {
    uploadRef.value.clearFiles()
  }
  if (formRef.value) {
    formRef.value.resetFields()
  }
}

// ==================== 提交 ====================
async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const data = {
      title: form.title,
      subtitle: form.subtitle,
      buttonText: form.buttonText,
      buttonLink: form.buttonLink,
      imageUrl: form.imageUrl,
      bgColor: form.bgColor,
      sortOrder: form.sortOrder,
      isActive: form.isActive
    }

    if (isEditing.value) {
      await request.put(`/admin/banners/${editId.value}`, data)
      ElMessage.success('编辑成功')
    } else {
      await request.post('/admin/banners', data)
      ElMessage.success('新增成功')
    }

    dialogVisible.value = false
    fetchBanners()
  } catch {
    // 错误已在拦截器中处理
  } finally {
    submitting.value = false
  }
}

// ==================== 状态切换 ====================
async function handleToggle(row) {
  try {
    await request.patch(`/admin/banners/${row.id}/toggle`)
    ElMessage.success(row.isActive ? '已停用' : '已启用')
    fetchBanners()
  } catch {
    // 错误已在拦截器中处理
  }
}

// ==================== 删除 ====================
async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定要删除 Banner「${row.title}」吗？删除后不可恢复。`,
      '删除确认',
      { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
    )
    await request.delete(`/admin/banners/${row.id}`)
    ElMessage.success('删除成功')
    fetchBanners()
  } catch {
    // 用户取消或请求失败
  }
}

// ==================== 图片上传处理 ====================
function handleUploadSuccess(response) {
  if (response.code === 200) {
    form.imageUrl = normalizeImageUrl(response.data || response.message || '')
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

function handleBeforeUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

// ==================== 工具 ====================
function getStatusTag(row) {
  const active = row.isActive === true || row.isActive === 1
  return active ? { type: 'success', text: '启用' } : { type: 'info', text: '停用' }
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ')
}

function normalizeImageUrl(imageUrl) {
  if (!imageUrl) return ''
  if (/^https?:\/\//i.test(imageUrl)) return imageUrl
  try {
    return new URL(imageUrl, window.location.origin).href
  } catch {
    return imageUrl
  }
}

// ==================== 生命周期 ====================
onMounted(() => {
  fetchBanners()
})
</script>

<template>
  <div class="banners-page">
    <!-- 搜索/操作栏 -->
    <div class="glass-card toolbar">
      <div class="toolbar-left">
        <el-input
          v-model="searchTitle"
          placeholder="搜索标题..."
          clearable
          :prefix-icon="Search"
          style="width: 220px"
          @keyup.enter="handleSearch"
        />
        <el-select
          v-model="filterActive"
          placeholder="状态筛选"
          clearable
          style="width: 140px"
        >
          <el-option label="全部" :value="null" />
          <el-option label="已启用" :value="true" />
          <el-option label="已停用" :value="false" />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="handleReset" :icon="Refresh">重置</el-button>
      </div>
      <div class="toolbar-right">
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">
          新增 Banner
        </el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <div class="glass-card table-card">
      <el-table
        :data="banners"
        v-loading="loading"
        stripe
        style="width: 100%"
        empty-text="暂无 Banner 数据"
      >
        <el-table-column prop="id" label="ID" width="60" align="center" />
        <el-table-column label="预览图" width="100" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.imageUrl"
              :src="normalizeImageUrl(row.imageUrl)"
              :preview-src-list="[normalizeImageUrl(row.imageUrl)]"
              fit="cover"
              style="width: 70px; height: 40px; border-radius: 6px"
              :preview-teleported="true"
            >
              <template #error>
                <div class="image-placeholder">
                  <el-icon><Picture /></el-icon>
                </div>
              </template>
            </el-image>
            <div v-else class="image-placeholder" :style="{ backgroundColor: row.bgColor || '#eee' }">
              <el-icon><Picture /></el-icon>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
        <el-table-column prop="buttonLink" label="跳转链接" min-width="150" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row).type" size="small" effect="plain">
              {{ getStatusTag(row).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170" align="center">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" align="center" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openEditDialog(row)">
              编辑
            </el-button>
            <el-button
              size="small"
              :type="(row.isActive === true || row.isActive === 1) ? 'warning' : 'success'"
              link
              @click="handleToggle(row)"
            >
              {{ (row.isActive === true || row.isActive === 1) ? '停用' : '启用' }}
            </el-button>
            <el-button size="small" type="danger" link @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="720px"
      :close-on-click-modal="false"
      destroy-on-close
      class="banner-dialog"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="80px"
        label-position="right"
        size="default"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入标题" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="副标题">
              <el-input v-model="form.subtitle" placeholder="选填" maxlength="255" show-word-limit />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="按钮文字">
              <el-input v-model="form.buttonText" placeholder="如：开始学习" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="跳转链接">
              <el-input v-model="form.buttonLink" placeholder="如：/student/courses" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="背景图">
          <div class="upload-area">
            <el-upload
              ref="uploadRef"
              class="banner-upload"
              action="/api/admin/banners/upload"
              :headers="uploadHeaders"
              :show-file-list="false"
              :on-success="handleUploadSuccess"
              :before-upload="handleBeforeUpload"
              accept="image/*"
            >
              <div v-if="form.imageUrl" class="upload-preview">
                <el-image :src="normalizeImageUrl(form.imageUrl)" fit="cover" class="upload-img" />
                <div class="upload-mask">
                  <el-icon><Edit /></el-icon>
                  <span>更换图片</span>
                </div>
              </div>
              <div v-else class="upload-placeholder">
                <el-icon :size="28"><Upload /></el-icon>
                <span>点击上传背景图</span>
                <span class="upload-hint">JPG / PNG，最大 5MB</span>
              </div>
            </el-upload>
            <el-button
              v-if="form.imageUrl"
              size="small"
              type="danger"
              plain
              class="remove-btn"
              @click="form.imageUrl = ''"
            >
              移除图片
            </el-button>
          </div>
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="背景色">
              <el-color-picker v-model="form.bgColor" show-alpha />
              <span class="color-hint">无图时使用</span>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sortOrder">
              <el-input-number
                v-model="form.sortOrder"
                :min="0"
                :max="999"
                placeholder="越小越靠前"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="状态">
          <el-switch
            v-model="form.isActive"
            active-text="启用"
            inactive-text="停用"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ isEditing ? '保存修改' : '确认新增' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.banners-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 搜索/操作栏 */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 表格卡片 */
.table-card {
  padding: 0;
  overflow: hidden;
}

.table-card :deep(.el-table) {
  --el-table-header-bg-color: #fafafa;
}

/* 图片预览占位 */
.image-placeholder {
  width: 70px;
  height: 40px;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 18px;
}

/* 上传区域 */
.upload-area {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-top: 4px;
}

.banner-upload {
  cursor: pointer;
  flex-shrink: 0;
}

.upload-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 150px;
  height: 150px;
  padding: 16px;
  border: 2px dashed var(--color-border);
  border-radius: 8px;
  color: var(--color-text-secondary);
  gap: 6px;
  text-align: center;
  box-sizing: border-box;
  transition: border-color var(--transition-fast), color var(--transition-fast);
}

.upload-placeholder:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.upload-hint {
  font-size: 11px;
  color: #c0c4cc;
  line-height: 1.3;
}

.upload-preview {
  position: relative;
  width: 150px;
  height: 150px;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
}

.upload-img {
  width: 150px;
  height: 150px;
  border-radius: 8px;
}

.upload-mask {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  background: rgba(0, 0, 0, 0.4);
  color: #fff;
  font-size: 13px;
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.upload-preview:hover .upload-mask {
  opacity: 1;
}

.remove-btn {
  flex-shrink: 0;
}

/* 颜色选择器提示 */
.color-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--color-text-secondary);
}
</style>

<style>
/* 弹窗毛玻璃样式（非 scoped） */
.banner-dialog .el-dialog {
  border-radius: var(--radius-dialog);
  background: var(--bg-card);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
}
</style>
