<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createAiSceneSSEStream, toolDisplayName } from '../utils/aiSceneSse.js'

const props = defineProps({
  sessionId: { type: Number, required: true },
  published: { type: Boolean, default: false },
  initialMessages: { type: Array, default: () => [] },
  floating: { type: Boolean, default: false },
})

const emit = defineEmits(['draft-updated', 'published'])

const inputText = ref('')
const isStreaming = ref(false)
const publishing = ref(false)
const listRef = ref(null)

/** @type {import('vue').Ref<Array<{id:number, role:string, content?:string, thinking?:string, steps?:Array, streaming?:boolean}>>} */
const messages = ref([])

let msgId = 0
let activeStream = null

function nextId() {
  msgId += 1
  return msgId
}

function scrollToBottom() {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function initMessages(list) {
  messages.value = formatHistoryMessages(list || [])
  scrollToBottom()
}

watch(
  () => props.initialMessages,
  (list) => {
    if (!isStreaming.value) {
      initMessages(list)
    }
  },
  { immediate: true, deep: true },
)

function formatHistoryMessages(list) {
  const ui = []
  for (const msg of list) {
    if (msg.role === 'user') {
      ui.push({ id: nextId(), role: 'user', content: msg.content })
      continue
    }
    if (msg.role === 'assistant') {
      const steps = []
      if (msg.toolCallsJson) {
        try {
          const calls = JSON.parse(msg.toolCallsJson)
          for (const call of calls) {
            const tool = call?.function?.name
            steps.push({
              tool,
              label: toolDisplayName(tool),
              status: 'done',
              summary: '',
            })
          }
        } catch {
          /* ignore */
        }
      }
      if (msg.content || steps.length) {
        ui.push({
          id: nextId(),
          role: 'assistant',
          content: msg.content || '',
          steps,
        })
      }
      continue
    }
  }
  return ui
}

function ensureAssistantPlaceholder() {
  const last = messages.value[messages.value.length - 1]
  if (last?.role === 'assistant' && last.streaming) {
    return last
  }
  const item = {
    id: nextId(),
    role: 'assistant',
    content: '',
    thinking: '',
    steps: [],
    streaming: true,
  }
  messages.value.push(item)
  return item
}

function startChatStream(text) {
  const assistant = ensureAssistantPlaceholder()

  activeStream = createAiSceneSSEStream({
    url: `/api/ai-scene/sessions/${props.sessionId}/chat`,
    body: { message: text },
    handlers: {
      onThinking(delta) {
        assistant.thinking = (assistant.thinking || '') + delta
        scrollToBottom()
      },
      onToolStart(payload) {
        assistant.steps.push({
          tool: payload?.tool,
          label: payload?.label || toolDisplayName(payload?.tool),
          status: 'running',
          summary: '',
        })
        scrollToBottom()
      },
      onToolDone(payload) {
        let step = null
        for (let i = assistant.steps.length - 1; i >= 0; i--) {
          const s = assistant.steps[i]
          if (s.tool === payload?.tool && s.status === 'running') {
            step = s
            break
          }
        }
        if (step) {
          step.status = 'done'
          step.summary = payload?.summary || '完成'
        } else {
          assistant.steps.push({
            tool: payload?.tool,
            label: payload?.label || toolDisplayName(payload?.tool),
            status: 'done',
            summary: payload?.summary || '完成',
          })
        }
        scrollToBottom()
      },
      onMessage(delta) {
        assistant.content = (assistant.content || '') + delta
        scrollToBottom()
      },
      onDraftUpdated() {
        emit('draft-updated')
      },
      onDone() {
        if (!assistant.steps?.length && assistant.thinking && !assistant.content) {
          assistant.content = assistant.thinking
          assistant.thinking = ''
        }
        assistant.streaming = false
        isStreaming.value = false
        activeStream = null
        scrollToBottom()
      },
      onError(err) {
        assistant.streaming = false
        assistant.content = assistant.content || err.message || '请求失败'
        isStreaming.value = false
        activeStream = null
        ElMessage.error(err.message || 'AI 请求失败')
        scrollToBottom()
      },
    },
  })
}

/**
 * @param {string} text
 * @param {{ auto?: boolean }} [options]
 * @returns {boolean}
 */
function submitMessage(text, { auto = false } = {}) {
  const trimmed = (text ?? '').trim()
  if (!trimmed || isStreaming.value || props.published) return false

  messages.value.push({ id: nextId(), role: 'user', content: trimmed })
  if (!auto) inputText.value = ''
  isStreaming.value = true
  scrollToBottom()

  if (auto) {
    ElMessage.info('检测到场景错误，已自动发送给 AI 修复')
  }

  startChatStream(trimmed)
  return true
}

function send() {
  submitMessage(inputText.value)
}

async function publish() {
  if (publishing.value || props.published) return
  publishing.value = true
  try {
    const { default: request } = await import('@/shared/utils/request')
    const res = await request.post(`/ai-scene/sessions/${props.sessionId}/publish`)
    ElMessage.success('场景已发布到实验室')
    emit('published', res.data)
  } catch (e) {
    ElMessage.error(e.message || '发布失败')
  } finally {
    publishing.value = false
  }
}

function onKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
}

const canSend = computed(() => !props.published && !isStreaming.value && inputText.value.trim())

defineExpose({
  abortStream: () => activeStream?.abort(),
  submitMessage,
})
</script>

<template>
  <div class="ai-scene-panel" :class="{ floating }">
    <div v-if="!floating" class="panel-head">
      <div>
        <h2 class="panel-title">AI 场景创作</h2>
        <p class="panel-desc">描述你想要的算法动画，AI 会迭代修改场景草稿并自动加载到画布。</p>
      </div>
      <button
        type="button"
        class="publish-btn"
        :disabled="published || publishing || isStreaming"
        @click="publish"
      >
        {{ published ? '已发布' : publishing ? '发布中…' : '发布场景' }}
      </button>
    </div>
    <div v-else class="panel-head panel-head-compact">
      <p class="panel-desc">描述算法动画需求，AI 会迭代修改草稿并自动加载到画布。</p>
      <button
        type="button"
        class="publish-btn publish-btn-compact"
        :disabled="published || publishing || isStreaming"
        @click="publish"
      >
        {{ published ? '已发布' : publishing ? '发布中…' : '发布' }}
      </button>
    </div>

    <div ref="listRef" class="message-list">
      <p v-if="!messages.length" class="empty-hint">例如：「帮我做一个冒泡排序的可视化场景，支持输入数字」</p>

      <div
        v-for="msg in messages"
        :key="msg.id"
        class="message-row"
        :class="msg.role"
      >
        <div class="bubble">
          <template v-if="msg.role === 'user'">
            <p class="bubble-text">{{ msg.content }}</p>
          </template>

          <template v-else>
            <p v-if="msg.thinking" class="thinking-text">{{ msg.thinking }}</p>

            <ul v-if="msg.steps?.length" class="tool-steps">
              <li v-for="(step, idx) in msg.steps" :key="idx" :class="step.status">
                <span class="step-icon">{{ step.status === 'running' ? '◌' : '✓' }}</span>
                <span class="step-label">{{ step.label }}</span>
                <span v-if="step.summary && step.status === 'done'" class="step-summary">{{ step.summary }}</span>
              </li>
            </ul>

            <p v-if="msg.content" class="bubble-text">{{ msg.content }}</p>
            <p v-else-if="msg.streaming" class="bubble-text muted">处理中…</p>
          </template>
        </div>
      </div>
    </div>

    <div class="input-area">
      <textarea
        v-model="inputText"
        class="chat-input"
        rows="3"
        :disabled="published || isStreaming"
        placeholder="描述你想创建或修改的场景…"
        @keydown="onKeydown"
      />
      <button type="button" class="send-btn" :disabled="!canSend" @click="send">
        {{ isStreaming ? '生成中…' : '发送' }}
      </button>
    </div>
  </div>
</template>

<style scoped>
.ai-scene-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.panel-head {
  flex-shrink: 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 20px 20px 12px;
  border-bottom: 1px solid rgba(44, 62, 80, 0.08);
}

.panel-head-compact {
  align-items: center;
  padding: 10px 14px;
}

.panel-head-compact .panel-desc {
  margin: 0;
  flex: 1;
  font-size: 12px;
}

.publish-btn-compact {
  padding: 8px 12px;
  font-size: 13px;
}

.ai-scene-panel.floating .panel-head {
  border-bottom: none;
}

.ai-scene-panel.floating .message-list {
  padding: 12px 14px;
}

.ai-scene-panel.floating .input-area {
  padding: 10px 14px 14px;
}

.panel-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #2c3e50;
}

.panel-desc {
  margin: 6px 0 0;
  font-size: 13px;
  line-height: 1.5;
  color: rgba(44, 62, 80, 0.55);
}

.publish-btn {
  flex-shrink: 0;
  padding: 10px 16px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, #10b981, #059669);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.15s;
}

.publish-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.message-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.empty-hint {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: rgba(44, 62, 80, 0.45);
}

.message-row {
  display: flex;
}

.message-row.user {
  justify-content: flex-end;
}

.message-row.assistant {
  justify-content: flex-start;
}

.bubble {
  max-width: 92%;
  padding: 10px 12px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.55;
}

.message-row.user .bubble {
  background: rgba(74, 144, 217, 0.14);
  color: #1e3a5f;
}

.message-row.assistant .bubble {
  background: #fff;
  border: 1px solid rgba(44, 62, 80, 0.1);
  color: #2c3e50;
}

.bubble-text {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
}

.bubble-text.muted {
  color: rgba(44, 62, 80, 0.45);
}

.thinking-text {
  margin: 0 0 8px;
  font-size: 13px;
  color: rgba(44, 62, 80, 0.55);
  font-style: italic;
  white-space: pre-wrap;
}

.tool-steps {
  list-style: none;
  margin: 0 0 8px;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tool-steps li {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-size: 12px;
  color: rgba(44, 62, 80, 0.7);
}

.tool-steps li.running {
  color: #2563eb;
}

.tool-steps li.running .step-icon {
  animation: spin 1s linear infinite;
}

.step-icon {
  flex-shrink: 0;
  width: 14px;
}

.step-summary {
  color: rgba(44, 62, 80, 0.45);
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.input-area {
  flex-shrink: 0;
  padding: 12px 20px 20px;
  border-top: 1px solid rgba(44, 62, 80, 0.08);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.chat-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid rgba(44, 62, 80, 0.15);
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  min-height: 72px;
}

.chat-input:focus {
  outline: none;
  border-color: #4a90d9;
}

.send-btn {
  align-self: flex-end;
  padding: 10px 20px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, #4a90d9, #2563eb);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
