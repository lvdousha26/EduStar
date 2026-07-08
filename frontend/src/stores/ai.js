import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import request from '@/shared/utils/request'
import { createSSEStream } from '@/shared/utils/sse'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useAuthStore } from '@/stores/auth'

export const useAiStore = defineStore('ai', () => {
  const panelState = ref('hidden') // 'hidden' | 'open' | 'minimized'
  const currentSessionId = ref(null)
  const sessions = ref([])
  const messages = ref([])
  const isStreaming = ref(false)
  const isUnlocked = ref(null) // null: 未检查, true: 已解锁, false: 未解锁
  const selectedText = ref('')
  const inputContext = ref('chat') // 'chat' | 'explain' | 'challenge-hint'
  const challengeContext = ref({})  // { levelId, questionId }
  const isLoading = ref(false)

  const currentSession = computed(() =>
    sessions.value.find((s) => s.id === currentSessionId.value),
  )

  let activeStream = null

  // ==================== 解锁状态 ====================

  async function checkUnlockStatus() {
    // 教师无需付费解锁
    const authStore = useAuthStore()
    if (authStore.isTeacher) {
      isUnlocked.value = true
      return
    }
    try {
      const res = await request.get('/ai/payment/status')
      isUnlocked.value = res.data?.unlocked === true
    } catch {
      isUnlocked.value = false
    }
  }

  async function unlockFlow() {
    try {
      const orderRes = await request.post('/ai/payment/create-order')
      const order = orderRes.data
      await request.post('/ai/payment/mock-pay', { orderNo: order.orderNo })
      isUnlocked.value = true
      ElMessage.success('解锁成功！')
    } catch (e) {
      ElMessage.error(e.message || '支付失败，请重试')
      throw e
    }
  }

  // ==================== 会话管理 ====================

  async function fetchSessions() {
    try {
      const res = await request.get('/ai/session/list')
      sessions.value = res.data || []
    } catch {
      sessions.value = []
    }
  }

  async function createSession() {
    try {
      const res = await request.post('/ai/session/create')
      const newSession = res.data
      sessions.value.unshift(newSession)
      currentSessionId.value = newSession.id
      messages.value = []
      return newSession
    } catch {
      ElMessage.error('创建会话失败')
      return null
    }
  }

  async function switchSession(sessionId) {
    currentSessionId.value = sessionId
    messages.value = []
    try {
      const res = await request.get(`/ai/session/${sessionId}`)
      messages.value = res.data?.messages || []
    } catch {
      messages.value = []
    }
  }

  async function deleteSession(sessionId) {
    try {
      await request.delete(`/ai/session/${sessionId}`)
      sessions.value = sessions.value.filter((s) => s.id !== sessionId)
      if (currentSessionId.value === sessionId) {
        currentSessionId.value = null
        messages.value = []
      }
    } catch {
      ElMessage.error('删除会话失败')
    }
  }

  async function clearMessages() {
    if (!currentSessionId.value) return
    try {
      await request.delete(`/ai/session/${currentSessionId.value}/messages`)
      messages.value = []
    } catch {
      ElMessage.error('清空消息失败')
    }
  }

  async function deleteMessage(messageId) {
    try {
      await request.delete(`/ai/session/message/${messageId}`)
      messages.value = messages.value.filter((m) => m.id !== messageId)
    } catch {
      ElMessage.error('删除消息失败')
    }
  }

  // ==================== 发送消息 ====================

  async function sendMessage(text) {
    if (!text.trim() || isStreaming.value) return

    if (!currentSessionId.value) {
      const session = await createSession()
      if (!session) return
    }

    const userMsg = { role: 'user', content: text, id: Date.now() }
    messages.value.push(userMsg)

    const aiMsgId = Date.now() + 1
    const aiMsg = { role: 'assistant', content: '', id: aiMsgId, streaming: true }
    messages.value.push(aiMsg)

    isStreaming.value = true

    function currentAiMsg() {
      return messages.value.find((m) => m.id === aiMsgId)
    }

    activeStream = createSSEStream({
      url: getStreamUrl(),
      body: getStreamBody(text),
      onMessage({ type, path, fullText, ...rest }) {
        if (type === 'navigate' && path) {
          router.push(path)
          return
        }
        if (type === 'tool_result') {
          const msg = currentAiMsg()
          if (msg) {
            msg.toolResults = msg.toolResults || []
            msg.toolResults.push({ type, ...rest })
          }
          return
        }
        const msg = currentAiMsg()
        if (msg && fullText !== undefined) msg.content = fullText
      },
      onDone() {
        const msg = currentAiMsg()
        if (msg) {
          msg.streaming = false
        }
        isStreaming.value = false
        activeStream = null
        fetchSessions()
      },
      onError(err) {
        const msg = currentAiMsg()
        if (msg) {
          msg.content = msg.content || '(AI服务暂时不可用)'
          msg.streaming = false
          msg.interrupted = true
        }
        isStreaming.value = false
        activeStream = null
        ElMessage.error(err.message || '请求失败')
      },
    })
  }

  function regenerate(messageId) {
    if (isStreaming.value) return
    const idx = messages.value.findIndex((m) => m.id === messageId)
    if (idx < 0) return
    const aiMsg = messages.value[idx]
    if (aiMsg.role !== 'assistant') return

    const userIdx = idx - 1
    if (userIdx < 0) return
    const userMsg = messages.value[userIdx]
    if (userMsg.role !== 'user') return

    messages.value.splice(idx, 1)
    aiMsg.interrupted = false
    sendMessage(userMsg.content)
  }

  function getStreamUrl() {
    if (inputContext.value === 'explain') return '/api/ai/chat/explain'
    if (inputContext.value === 'challenge-hint') return '/api/ai/chat/challenge-hint'
    return '/api/ai/chat/send'
  }

  function getStreamBody(text) {
    if (inputContext.value === 'explain') {
      return { text }
    }
    if (inputContext.value === 'challenge-hint') {
      return {
        levelId: challengeContext.value.levelId,
        questionId: challengeContext.value.questionId,
        description: text,
      }
    }
    return { sessionId: currentSessionId.value, message: text }
  }

  function abortStream() {
    activeStream?.abort()
    isStreaming.value = false
    activeStream = null
  }

  // ==================== 面板控制 ====================

  function openPanel(context = 'chat', text = '') {
    panelState.value = 'open'
    inputContext.value = context
    if (text) {
      selectedText.value = text
    }
    if (context === 'chat') {
      fetchSessions()
      if (isUnlocked.value === null) {
        checkUnlockStatus()
      }
    }
  }

  function closePanel() {
    panelState.value = 'hidden'
    abortStream()
  }

  function minimize() {
    panelState.value = 'minimized'
  }

  function restore() {
    panelState.value = 'open'
  }

  function togglePanel() {
    if (panelState.value === 'open') {
      closePanel()
    } else {
      openPanel()
    }
  }

  return {
    panelState,
    currentSessionId,
    sessions,
    messages,
    isStreaming,
    isUnlocked,
    selectedText,
    inputContext,
    challengeContext,
    isLoading,
    currentSession,
    checkUnlockStatus,
    unlockFlow,
    fetchSessions,
    createSession,
    switchSession,
    deleteSession,
    clearMessages,
    deleteMessage,
    sendMessage,
    regenerate,
    abortStream,
    openPanel,
    closePanel,
    minimize,
    restore,
    togglePanel,
  }
})
