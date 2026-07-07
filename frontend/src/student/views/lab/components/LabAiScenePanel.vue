<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { marked } from 'marked'
import { markedHighlight } from 'marked-highlight'
import hljs from 'highlight.js'
import DOMPurify from 'dompurify'
import { sendAiSceneChat, toolDisplayName } from '../utils/aiSceneChat.js'
import aiAvatar from '@/assets/AI头像.gif'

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

function renderAssistantMarkdown(text) {
  if (!text) return ''
  return DOMPurify.sanitize(marked.parse(text))
}

const props = defineProps({
  sessionId: { type: Number, required: true },
  published: { type: Boolean, default: false },
  initialMessages: { type: Array, default: () => [] },
  floating: { type: Boolean, default: false },
  defaultSceneName: { type: String, default: '' },
})

const emit = defineEmits(['draft-updated', 'published'])

const inputText = ref('')
const isProcessing = ref(false)
const publishing = ref(false)
const listRef = ref(null)

/** @type {import('vue').Ref<Array<{id:number, role:string, content?:string, status?:string, steps?:Array, processing?:boolean}>>} */
const messages = ref([])

let msgId = 0
let activeAbort = null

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
    if (!isProcessing.value) {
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
  if (last?.role === 'assistant' && last.processing) {
    return last
  }
  const item = {
    id: nextId(),
    role: 'assistant',
    content: '',
    status: '正在生成…',
    steps: [],
    processing: true,
  }
  messages.value.push(item)
  return item
}

function mapSteps(steps) {
  return (steps || []).map((step) => ({
    stepId: step.stepId,
    tool: step.tool,
    label: step.label || toolDisplayName(step.tool),
    status: 'done',
    summary: step.summary || '',
  }))
}

async function startChat(text) {
  const assistant = ensureAssistantPlaceholder()
  let cancelled = false
  activeAbort = () => { cancelled = true }

  try {
    const result = await sendAiSceneChat(props.sessionId, text)
    if (cancelled) return

    assistant.status = ''
    assistant.steps = mapSteps(result?.steps)
    assistant.content = result?.content || ''
    assistant.processing = false

    if (result?.draftUpdated) {
      emit('draft-updated')
    }
    scrollToBottom()
  } catch (err) {
    if (cancelled) return
    assistant.status = ''
    assistant.processing = false
    assistant.content = assistant.content || err.message || '请求失败'
    ElMessage.error(err.message || 'AI 请求失败')
    scrollToBottom()
  } finally {
    isProcessing.value = false
    activeAbort = null
  }
}

/**
 * @param {string} text
 * @param {{ auto?: boolean }} [options]
 * @returns {boolean}
 */
function submitMessage(text, { auto = false } = {}) {
  const trimmed = (text ?? '').trim()
  if (!trimmed || isProcessing.value || props.published) return false

  messages.value.push({ id: nextId(), role: 'user', content: trimmed })
  if (!auto) inputText.value = ''
  isProcessing.value = true
  scrollToBottom()

  if (auto) {
    ElMessage.info('检测到场景错误，已自动发送给 AI 修复')
  }

  void startChat(trimmed)
  return true
}

function send() {
  submitMessage(inputText.value)
}

async function publish() {
  if (publishing.value || props.published) return

  let sceneName = ''
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入发布后显示在场景列表中的名称',
      '发布场景',
      {
        confirmButtonText: '发布',
        cancelButtonText: '取消',
        inputPlaceholder: '例如：冒泡排序可视化',
        inputValue: props.defaultSceneName || '',
        inputValidator: (val) => {
          if (!val?.trim()) return '场景名称不能为空'
          if (val.trim().length > 64) return '场景名称不能超过 64 个字符'
          return true
        },
      },
    )
    sceneName = value.trim()
  } catch {
    return
  }

  publishing.value = true
  try {
    const { default: request } = await import('@/shared/utils/request')
    const res = await request.post(`/ai-scene/sessions/${props.sessionId}/publish`, { sceneName })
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

const canSend = computed(() => !props.published && !isProcessing.value && inputText.value.trim())

defineExpose({
  abortStream: () => activeAbort?.(),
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
        :disabled="published || publishing || isProcessing"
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
        :disabled="published || publishing || isProcessing"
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
        <img v-if="msg.role === 'assistant'" :src="aiAvatar" class="msg-avatar" alt="AI" />

        <div class="bubble">
          <template v-if="msg.role === 'user'">
            <p class="bubble-text">{{ msg.content }}</p>
          </template>

          <template v-else>
            <div v-if="msg.status && msg.processing" class="status-line">
              <span class="status-spinner" aria-hidden="true" />
              <span>{{ msg.status }}</span>
            </div>

            <div v-if="msg.steps?.length" class="tool-steps-card">
              <p class="tool-steps-title">执行步骤</p>
              <ul class="tool-steps">
                <li v-for="(step, idx) in msg.steps" :key="step.stepId || idx">
                  <span class="step-icon">✓</span>
                  <span class="step-label">{{ step.label }}</span>
                  <span v-if="step.summary" class="step-summary">{{ step.summary }}</span>
                </li>
              </ul>
            </div>

            <div
              v-if="msg.content && !msg.processing"
              class="bubble-text markdown-body"
              v-html="renderAssistantMarkdown(msg.content)"
            />
          </template>
        </div>
      </div>
    </div>

    <div class="input-area">
      <textarea
        v-model="inputText"
        class="chat-input"
        rows="3"
        :disabled="published || isProcessing"
        placeholder="描述你想创建或修改的场景…"
        @keydown="onKeydown"
      />
      <button type="button" class="send-btn" :disabled="!canSend" @click="send">
        {{ isProcessing ? '生成中…' : '发送' }}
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
  align-items: flex-start;
  gap: 8px;
}

.message-row.user {
  justify-content: flex-end;
}

.message-row.assistant {
  justify-content: flex-start;
}

.msg-avatar {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
  margin-top: 2px;
}

.bubble {
  max-width: calc(92% - 36px);
  padding: 10px 12px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.55;
}

.message-row.user .bubble {
  max-width: 92%;
  background: rgba(74, 144, 217, 0.14);
  color: #1e3a5f;
}

.message-row.assistant .bubble {
  background: #fff;
  border: 1px solid rgba(44, 62, 80, 0.1);
  color: #2c3e50;
  box-shadow: 0 1px 4px rgba(44, 62, 80, 0.06);
}

.bubble-text {
  margin: 0;
  word-break: break-word;
}

.markdown-body :deep(pre) {
  background: #1e1e1e;
  color: #d4d4d4;
  border-radius: 8px;
  padding: 12px;
  overflow-x: auto;
  margin: 8px 0;
  font-size: 13px;
  line-height: 1.5;
}

.markdown-body :deep(code) {
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
}

.markdown-body :deep(p) {
  margin: 4px 0;
}

.markdown-body :deep(p:first-child) {
  margin-top: 0;
}

.markdown-body :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 20px;
  margin: 4px 0;
}

.markdown-body :deep(blockquote) {
  border-left: 3px solid #4a90d9;
  padding-left: 12px;
  margin: 8px 0;
  color: rgba(44, 62, 80, 0.65);
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  margin: 10px 0 6px;
  font-size: 1em;
  font-weight: 700;
  line-height: 1.4;
}

.message-row.user .bubble-text {
  white-space: pre-wrap;
}

.status-line {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: rgba(44, 62, 80, 0.6);
}

.status-spinner {
  flex-shrink: 0;
  width: 14px;
  height: 14px;
  border: 2px solid rgba(37, 99, 235, 0.2);
  border-top-color: #2563eb;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.tool-steps-card {
  margin-bottom: 8px;
  padding: 8px 10px;
  border-radius: 8px;
  background: rgba(37, 99, 235, 0.04);
  border: 1px solid rgba(37, 99, 235, 0.1);
}

.tool-steps-title {
  margin: 0 0 6px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: rgba(37, 99, 235, 0.75);
  text-transform: uppercase;
}

.tool-steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.tool-steps li {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-size: 12px;
  color: rgba(44, 62, 80, 0.75);
}

.step-icon {
  flex-shrink: 0;
  width: 14px;
}

.step-summary {
  color: rgba(44, 62, 80, 0.45);
  font-size: 11px;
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
