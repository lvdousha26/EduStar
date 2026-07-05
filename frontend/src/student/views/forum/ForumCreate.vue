<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/shared/utils/request'

const router = useRouter()

const formData = reactive({
  title: '',
  content: '',
  category: 'general',
})

const submitting = ref(false)

const categoryOptions = [
  { label: '学习交流', value: 'study' },
  { label: '经验分享', value: 'share' },
  { label: '问题求助', value: 'question' },
  { label: '其他', value: 'general' },
]

async function handleSubmit() {
  if (!formData.title.trim()) {
    ElMessage.warning('请输入标题')
    return
  }
  if (!formData.content.trim()) {
    ElMessage.warning('请输入内容')
    return
  }

  submitting.value = true
  try {
    const res = await request.post('/forum/posts', {
      title: formData.title,
      content: formData.content,
      category: formData.category,
    })
    ElMessage.success('帖子发布成功')
    router.push(`/student/forum/${res.data.id}`)
  } finally {
    submitting.value = false
  }
}

function handleCancel() {
  router.back()
}
</script>

<template>
  <div class="page-container">
    <div class="page-header">
      <h2 class="page-title">发布帖子</h2>
    </div>

    <div class="glass-card" style="padding: 24px;">
      <el-form label-width="80px" label-position="right">
        <el-form-item label="标题" required>
          <el-input
            v-model="formData.title"
            placeholder="请输入帖子标题"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="formData.category" style="width: 160px">
            <el-option v-for="opt in categoryOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input
            v-model="formData.content"
            type="textarea"
            :rows="16"
            placeholder="支持 Markdown 语法..."
          />
        </el-form-item>
      </el-form>

      <div class="form-actions">
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">发布</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-header {
  margin-bottom: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 20px;
}
</style>
