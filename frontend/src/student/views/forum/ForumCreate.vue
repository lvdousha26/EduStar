<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/shared/utils/request'

const router = useRouter()

const formData = reactive({ title: '', content: '', category: 'general' })
const submitting = ref(false)

const categories = [
  { label: '学习交流', value: 'study' },
  { label: '经验分享', value: 'share' },
  { label: '问题求助', value: 'question' },
  { label: '其他', value: 'general' },
]

const sliderStyle = ref({})
const activeIndex = ref(3)

function updateSlider(index) {
  activeIndex.value = index
  nextTick(() => {
    const bar = document.querySelector('.cat-bar')
    const tab = bar?.children[1 + index]
    if (tab) {
      const barRect = bar.getBoundingClientRect()
      const tabRect = tab.getBoundingClientRect()
      sliderStyle.value = {
        width: tabRect.width + 'px',
        transform: `translateX(${tabRect.left - barRect.left}px)`,
      }
    }
  })
}

const visible = ref(false)
onMounted(() => {
  requestAnimationFrame(() => { visible.value = true })
  nextTick(() => updateSlider(3))
})

function selectCat(value, index) {
  formData.category = value
  updateSlider(index)
}

async function handleSubmit() {
  if (!formData.title.trim()) { ElMessage.warning('请输入标题'); return }
  if (!formData.content.trim()) { ElMessage.warning('请输入内容'); return }
  submitting.value = true
  try {
    const res = await request.post('/forum/posts', {
      title: formData.title,
      content: formData.content,
      category: formData.category,
    })
    ElMessage.success('帖子发布成功')
    router.push(`/student/forum/${res.data.id}`)
  } catch { /* 拦截器处理 */ } finally { submitting.value = false }
}

function handleCancel() { router.push('/student/forum') }
</script>

<template>
  <div :class="['create-page', { visible }]">
    <div class="page-header">
      <h2 class="page-title">发布帖子</h2>
    </div>

    <div class="glass-card form-card">
      <el-form label-width="80px" label-position="right">
        <el-form-item label="标题" required>
          <el-input v-model="formData.title" placeholder="请输入帖子标题" maxlength="100" show-word-limit />
        </el-form-item>

        <el-form-item label="分类" required>
          <div class="cat-bar">
            <div class="cat-slider" :style="sliderStyle" />
            <span
              v-for="(cat, index) in categories"
              :key="cat.value"
              :class="['cat-option', { active: formData.category === cat.value }]"
              @click="selectCat(cat.value, index)"
            >{{ cat.label }}</span>
          </div>
        </el-form-item>

        <el-form-item label="内容" required>
          <el-input v-model="formData.content" type="textarea" :rows="14" placeholder="支持 Markdown 语法..." />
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
.create-page { padding: 24px 28px; max-width: 860px; margin: 0 auto; opacity: 0; transform: translateY(12px); transition: opacity 0.5s ease, transform 0.5s ease; }
.create-page.visible { opacity: 1; transform: translateY(0); }
.page-header { margin-bottom: 20px; }
.page-title { font-size: 20px; font-weight: 600; color: var(--color-text-primary); margin: 0; }
.form-card { padding: 28px 32px; border-radius: var(--radius-card); }

.cat-bar {
  position: relative;
  display: flex;
  gap: 6px;
  padding: 6px;
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-radius: 12px;
  border: 1px solid rgba(0, 0, 0, 0.04);
}
.cat-slider {
  position: absolute;
  top: 6px;
  height: calc(100% - 12px);
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  transition: width 0.3s cubic-bezier(0.4, 0, 0.2, 1), transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  z-index: 0;
  pointer-events: none;
}
.cat-option {
  position: relative;
  z-index: 1;
  padding: 10px 20px;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary);
  background: transparent;
  border: none;
  border-radius: 10px;
  cursor: pointer;
}
.cat-option.active { color: var(--color-text-primary); }

.form-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px; padding-top: 20px; border-top: 1px solid var(--color-border); }

.form-card:hover { transform: none !important; box-shadow: var(--shadow-card) !important; background: var(--bg-card) !important; }
</style>
