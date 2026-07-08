<script setup>
import { computed } from 'vue'
import { Delete } from '@element-plus/icons-vue'
import { marked } from 'marked'
import { markedHighlight } from 'marked-highlight'
import hljs from 'highlight.js'
import DOMPurify from 'dompurify'
import { useAuthStore } from '@/stores/auth'
import aiAvatar from '@/assets/AI头像.gif'

const authStore = useAuthStore()

const props = defineProps({
  message: { type: Object, required: true },
})

const emits = defineEmits(['delete'])

marked.use(
  markedHighlight({
    langPrefix: 'hljs language-',
    highlight(code, lang) {
      const language = hljs.getLanguage(lang) ? lang : 'plaintext'
      return hljs.highlight(code, { language }).value
    },
  }),
)

marked.setOptions({ breaks: true, gfm: true })

const htmlContent = computed(() => {
  if (!props.message.content) return ''
  const raw = marked.parse(props.message.content)
  return DOMPurify.sanitize(raw)
})

const isUser = computed(() => props.message.role === 'user')
</script>

<template>
  <div class="msg-bubble" :class="{ user: isUser, assistant: !isUser }">
    <div class="msg-avatar">
      <el-avatar v-if="isUser" :size="32" :src="authStore.user?.avatarUrl" :style="{ background: 'var(--color-primary)' }">{{ authStore.user?.avatarUrl ? '' : '我' }}</el-avatar>
      <img v-else :src="aiAvatar" class="ai-avatar-img" alt="AI" />
    </div>
    <div class="msg-body">
      <div class="msg-role">{{ isUser ? '我' : 'AI 助手' }}</div>
      <div v-if="message.toolResults?.length" class="tool-results">
        <div v-for="(tr, i) in message.toolResults" :key="i" class="tool-card" :class="{ 'tool-error': tr.success === false }">
          <el-tag :type="tr.success !== false ? 'success' : 'danger'" size="small" effect="plain">
            {{ tr.toolName || '操作' }}
          </el-tag>
          <span class="tool-msg">{{ tr.message }}</span>
        </div>
      </div>
      <div class="msg-content" v-html="htmlContent" />
      <div v-if="message.streaming" class="streaming-dots">
        <span /><span /><span />
      </div>
      <el-button
        v-if="!message.streaming && isUser"
        class="msg-delete-btn"
        :icon="Delete"
        circle
        size="small"
        text
        @click="emits('delete', message)"
      />
    </div>
  </div>
</template>

<style scoped>
.msg-bubble {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;
  max-width: 85%;
}

.msg-bubble.user {
  flex-direction: row-reverse;
  align-self: flex-end;
  margin-left: auto;
}

.msg-bubble.assistant {
  align-self: flex-start;
}

.msg-avatar {
  flex-shrink: 0;
}

.ai-avatar-img {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
}

.msg-body {
  position: relative;
}

.msg-role {
  font-size: 12px;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}

.user .msg-role {
  text-align: right;
}

.msg-content {
  background: #f0f2f5;
  border-radius: 12px;
  padding: 10px 14px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-text-primary);
  word-break: break-word;
}

.user .msg-content {
  background: rgba(64, 158, 255, 0.1);
}

.assistant .msg-content {
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid var(--color-border);
}

.msg-content :deep(pre) {
  background: #1e1e1e;
  color: #d4d4d4;
  border-radius: 8px;
  padding: 12px;
  overflow-x: auto;
  margin: 8px 0;
  font-size: 13px;
  line-height: 1.5;
}

.msg-content :deep(code) {
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}

.msg-content :deep(p) {
  margin: 4px 0;
}

.msg-content :deep(ul),
.msg-content :deep(ol) {
  padding-left: 20px;
  margin: 4px 0;
}

.msg-content :deep(blockquote) {
  border-left: 3px solid var(--color-primary);
  padding-left: 12px;
  margin: 8px 0;
  color: var(--color-text-secondary);
}

.msg-delete-btn {
  position: absolute;
  top: 0;
  right: -32px;
  opacity: 0;
  transition: opacity 0.2s;
}

.msg-body:hover .msg-delete-btn {
  opacity: 1;
}

.streaming-dots {
  display: flex;
  gap: 4px;
  padding: 4px 0;
}

.streaming-dots span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-primary);
  animation: dot-bounce 1.4s infinite ease-in-out both;
}

.streaming-dots span:nth-child(1) { animation-delay: -0.32s; }
.streaming-dots span:nth-child(2) { animation-delay: -0.16s; }

@keyframes dot-bounce {
  0%, 80%, 100% { transform: scale(0); }
  40% { transform: scale(1); }
}

.tool-results {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 8px;
}

.tool-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  background: rgba(64, 158, 255, 0.06);
  border-radius: 8px;
  border: 1px solid rgba(64, 158, 255, 0.15);
}

.tool-card.tool-error {
  background: rgba(245, 108, 108, 0.06);
  border-color: rgba(245, 108, 108, 0.15);
}

.tool-msg {
  font-size: 13px;
  color: var(--color-text-secondary);
}
</style>
