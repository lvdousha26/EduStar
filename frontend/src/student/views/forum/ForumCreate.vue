<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { marked } from 'marked'
import hljs from 'highlight.js'
import DOMPurify from 'dompurify'
import 'highlight.js/styles/github.css'
import request from '@/shared/utils/request'

const router = useRouter()

marked.setOptions({
  highlight: (code, lang) => {
    if (lang && hljs.getLanguage(lang)) {
      return hljs.highlight(code, { language: lang }).value
    }
    return hljs.highlightAuto(code).value
  },
  breaks: true,
})

function renderMarkdown(text) {
  if (!text) return ''
  return DOMPurify.sanitize(marked(text))
}

const formData = reactive({
  title: '',
  content: '',
  category: 'general',
})

const submitting = ref(false)
const showPreview = ref(false)

const categories = [
  { label: '学习交流', value: 'study' },
  { label: '经验分享', value: 'share' },
  { label: '问题求助', value: 'question' },
  { label: '其他', value: 'general' },
]

const previewHtml = computed(() => renderMarkdown(formData.content))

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
  } catch {
    // 错误已在拦截器中处理
  } finally {
    submitting.value = false
  }
}

function handleCancel() {
  if (formData.title.trim() || formData.content.trim()) {
    router.push('/student/forum')
  } else {
    router.push('/student/forum')
  }
}
</script>

<template>
  <div class="create-page">
    <div class="page-header">
      <h2 class="page-title">发布帖子</h2>
    </div>

    <div class="glass-card form-card">
      <el-form label-width="80px" label-position="right">
        <el-form-item label="标题" required>
          <el-input
            v-model="formData.title"
            placeholder="请输入帖子标题"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="分类" required>
          <div class="category-options">
            <span
              v-for="cat in categories"
              :key="cat.value"
              :class="['cat-option', { active: formData.category === cat.value }]"
              @click="formData.category = cat.value"
            >
              {{ cat.label }}
            </span>
          </div>
        </el-form-item>

        <el-form-item label="内容" required>
          <div class="editor-tabs">
            <span
              :class="['editor-tab', { active: !showPreview }]"
              @click="showPreview = false"
            >编辑</span>
            <span
              :class="['editor-tab', { active: showPreview }]"
              @click="showPreview = true"
            >预览</span>
          </div>
          <el-input
            v-if="!showPreview"
            v-model="formData.content"
            type="textarea"
            :rows="14"
            placeholder="支持 Markdown 语法..."
          />
          <div
            v-else
            class="preview-pane markdown-body"
            v-html="previewHtml || '<span style=color:#c0c4cc>暂无内容</span>'"
          />
        </el-form-item>
      </el-form>

      <div class="form-actions">
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">发布帖子</el-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.create-page {
  padding: 24px 28px;
  max-width: 860px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.form-card {
  padding: 28px 32px;
  border-radius: var(--radius-card);
}

.category-options {
  display: flex;
  gap: 6px;
}

.cat-option {
  padding: 6px 18px;
  font-size: 13px;
  color: var(--color-text-secondary);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.cat-option:hover {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.cat-option.active {
  background: rgba(64, 158, 255, 0.08);
  border-color: var(--color-primary);
  color: var(--color-primary);
  font-weight: 500;
}

.editor-tabs {
  display: flex;
  gap: 2px;
  margin-bottom: 8px;
}

.editor-tab {
  padding: 4px 14px;
  font-size: 12px;
  color: var(--color-text-secondary);
  border-radius: 5px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.editor-tab:hover {
  background: var(--bg-page);
}

.editor-tab.active {
  background: var(--bg-page);
  color: var(--color-text-primary);
  font-weight: 500;
}

.preview-pane {
  min-height: 280px;
  padding: 14px 16px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--bg-page);
}

.preview-pane.markdown-body {
  font-size: 15px;
  line-height: 1.75;
}

.preview-pane :deep(h1),
.preview-pane :deep(h2),
.preview-pane :deep(h3) {
  margin-top: 16px;
  margin-bottom: 8px;
}

.preview-pane :deep(pre) {
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  padding: 12px 16px;
  overflow-x: auto;
}

.preview-pane :deep(code) {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}

.preview-pane :deep(blockquote) {
  border-left: 3px solid var(--color-border);
  padding-left: 12px;
  color: var(--color-text-secondary);
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid var(--color-border);
}
</style>
