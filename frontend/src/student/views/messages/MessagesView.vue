<script setup>
import { ref, reactive, onMounted, onUnmounted, nextTick, watch } from 'vue'
import {
  Search, UserFilled, Position
} from '@element-plus/icons-vue'
import request from '@/shared/utils/request'

// ==================== 状态 ====================

const contacts = ref([])
const messages = ref([])
const selectedContact = ref(null)
const inputContent = ref('')
const loading = ref(false)
const loadingMessages = ref(false)
const searchKeyword = ref('')
const searchResults = ref([])
const searching = ref(false)

const pagination = reactive({
  pageNo: 1,
  pageSize: 20,
  total: 0,
})

const messagesContainer = ref(null)
let pollTimer = null

// ==================== 计算属性 ====================

const currentUserId = ref(null)

const hasMessages = () => messages.value.length > 0

// ==================== 方法 ====================

async function fetchContacts() {
  try {
    const res = await request.get('/messages/contacts')
    contacts.value = res.data || []
  } catch {
    // 静默处理
  }
}

async function fetchMessages(contactId, reset = true) {
  if (reset) {
    pagination.pageNo = 1
    messages.value = []
  }
  loadingMessages.value = true
  try {
    const res = await request.get(`/messages/${contactId}`, {
      params: { pageNo: pagination.pageNo, pageSize: pagination.pageSize },
    })
    const newMessages = res.data.records || []
    if (reset) {
      // 按时间升序展示（最新的在底部）
      messages.value = newMessages.reverse()
    }
    pagination.total = res.data.total
  } finally {
    loadingMessages.value = false
  }
}

async function selectContact(contact) {
  selectedContact.value = contact
  // 标记已读
  if (contact.unreadCount > 0) {
    try {
      await request.put(`/messages/read/${contact.userId}`)
      contact.unreadCount = 0
    } catch {
      // 静默处理
    }
  }
  await fetchMessages(contact.userId)
  await nextTick()
  scrollToBottom()
}

function scrollToBottom() {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

async function sendMessage() {
  const content = inputContent.value.trim()
  if (!content || !selectedContact.value) return

  try {
    const res = await request.post('/messages/send', {
      receiverId: selectedContact.value.userId,
      content,
    })
    messages.value.push(res.data)
    inputContent.value = ''
    await nextTick()
    scrollToBottom()
    // 更新联系人列表中的最后一条消息
    const contact = contacts.value.find(c => c.userId === selectedContact.value.userId)
    if (contact) {
      contact.lastMessage = content
      contact.lastMessageTime = new Date().toISOString()
    }
  } catch {
    // 错误由 request 拦截器处理
  }
}

function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

async function searchUsers() {
  const keyword = searchKeyword.value.trim()
  if (!keyword) {
    searchResults.value = []
    return
  }
  searching.value = true
  try {
    const res = await request.get('/messages/search', {
      params: { keyword },
    })
    searchResults.value = res.data || []
  } catch {
    searchResults.value = []
  } finally {
    searching.value = false
  }
}

function startChatWith(user) {
  // 检查是否已在联系人列表中
  const existing = contacts.value.find(c => c.userId === user.userId)
  if (existing) {
    selectContact(existing)
  } else {
    // 新建联系人条目
    const newContact = {
      userId: user.userId,
      userName: user.userName,
      realName: user.realName,
      avatarUrl: user.avatarUrl,
      lastMessage: null,
      lastMessageTime: null,
      unreadCount: 0,
    }
    contacts.value.unshift(newContact)
    selectContact(newContact)
  }
  searchKeyword.value = ''
  searchResults.value = []
}

function formatTime(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return month + '-' + day
}

function formatChatTime(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return month + '-' + day + ' ' + hours + ':' + minutes
}

function truncateText(text, maxLen) {
  if (!text) return ''
  return text.length > maxLen ? text.substring(0, maxLen) + '...' : text
}

// ==================== 轮询 ====================

function startPolling() {
  pollTimer = setInterval(async () => {
    // 刷新联系人列表（更新未读数）
    await fetchContacts()
    // 如果选中了联系人，拉取最新消息
    if (selectedContact.value) {
      try {
        const res = await request.get(`/messages/${selectedContact.value.userId}`, {
          params: { pageNo: 1, pageSize: 9999 },
        })
        const serverMessages = res.data.records || []
        // 仅当有新消息时才更新
        if (serverMessages.length > messages.value.length) {
          messages.value = serverMessages.reverse()
          await nextTick()
          scrollToBottom()
        }
        // 标记已读
        await request.put(`/messages/read/${selectedContact.value.userId}`)
      } catch {
        // 静默处理
      }
    }
  }, 3000)
}

// ==================== 生命周期 ====================

onMounted(async () => {
  loading.value = true
  await fetchContacts()
  loading.value = false
  startPolling()
})

onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
})

</script>

<template>
  <div class="page-container messages-page">
    <div class="page-header">
      <h2 class="page-title">
        <el-icon :size="22"><ChatDotRound /></el-icon>
        消息中心
      </h2>
    </div>

    <div class="chat-layout">
      <!-- 左侧：联系人面板 -->
      <div class="contact-panel glass-card">
        <!-- 搜索栏 -->
        <div class="search-box">
          <el-input
            v-model.trim="searchKeyword"
            placeholder="搜索同学发起私信"
            :prefix-icon="Search"
            clearable
            @keyup.enter="searchUsers"
          />
          <!-- 搜索结果 -->
          <div v-if="searchResults.length > 0" class="search-results">
            <div
              v-for="user in searchResults"
              :key="user.userId"
              class="search-result-item"
              @click="startChatWith(user)"
            >
              <el-avatar :size="36" :src="user.avatarUrl" :icon="UserFilled" />
              <div class="search-result-info">
                <span class="search-result-name">{{ user.realName }}</span>
                <span class="search-result-detail">{{ user.userName }}</span>
              </div>
            </div>
          </div>
          <div
            v-if="searching"
            class="search-loading"
          >
            搜索中...
          </div>
        </div>

        <!-- 联系人列表 -->
        <div class="contact-list" v-loading="loading">
          <div
            v-if="contacts.length === 0 && !loading"
            class="empty-contacts"
          >
            <el-empty description="暂无联系人，搜索同学开始聊天吧" :image-size="80" />
          </div>

          <div
            v-for="contact in contacts"
            :key="contact.userId"
            class="contact-item"
            :class="{ active: selectedContact?.userId === contact.userId }"
            @click="selectContact(contact)"
          >
            <div class="contact-avatar">
              <el-badge
                :value="contact.unreadCount"
                :hidden="contact.unreadCount === 0"
                :max="99"
              >
                <el-avatar :size="44" :src="contact.avatarUrl" :icon="UserFilled" />
              </el-badge>
            </div>
            <div class="contact-info">
              <div class="contact-top">
                <span class="contact-name">{{ contact.realName }}</span>
                <span class="contact-time">{{ formatTime(contact.lastMessageTime) }}</span>
              </div>
              <div class="contact-preview">
                {{ truncateText(contact.lastMessage || '暂无消息', 25) }}
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧：聊天窗口 -->
      <div class="chat-panel glass-card">
        <!-- 未选择联系人 -->
        <div v-if="!selectedContact" class="chat-placeholder">
          <el-icon :size="64" color="#c0c4cc"><ChatDotRound /></el-icon>
          <p>选择一个联系人开始聊天</p>
        </div>

        <!-- 聊天窗口 -->
        <template v-else>
          <!-- 联系人信息栏 -->
          <div class="chat-header">
            <el-avatar :size="36" :src="selectedContact.avatarUrl" :icon="UserFilled" />
            <div class="chat-header-info">
              <span class="chat-header-name">{{ selectedContact.realName }}</span>
            </div>
          </div>

          <!-- 消息列表 -->
          <div ref="messagesContainer" class="chat-messages" v-loading="loadingMessages">
            <div v-if="!hasMessages() && !loadingMessages" class="empty-messages">
              <p>暂无消息记录，发送第一条消息吧</p>
            </div>
            <div
              v-for="msg in messages"
              :key="msg.id"
              class="message-row"
              :class="{ 'is-self': msg.senderId !== selectedContact.userId }"
            >
              <el-avatar
                v-if="msg.senderId === selectedContact.userId"
                :size="32"
                :src="selectedContact.avatarUrl"
                :icon="UserFilled"
                class="msg-avatar"
              />
              <div class="msg-bubble-wrapper">
                <div
                  class="msg-bubble"
                  :class="{
                    'bubble-self': msg.senderId !== selectedContact.userId,
                    'bubble-other': msg.senderId === selectedContact.userId,
                  }"
                >
                  {{ msg.content }}
                </div>
                <span class="msg-time">{{ formatChatTime(msg.createTime) }}</span>
              </div>
            </div>
          </div>

          <!-- 输入区 -->
          <div class="chat-input-area">
            <div class="input-wrapper">
              <textarea
                v-model="inputContent"
                class="msg-textarea"
                placeholder="输入消息... (Enter发送，Shift+Enter换行)"
                rows="2"
                maxlength="2000"
                @keydown="handleKeydown"
              />
              <el-button
                type="primary"
                :disabled="!inputContent.trim()"
                @click="sendMessage"
                class="send-btn"
              >
                发送
              </el-button>
            </div>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.messages-page {
  height: calc(100vh - 48px);
  display: flex;
  flex-direction: column;
  padding-bottom: 0;
}

.page-header {
  flex-shrink: 0;
  margin-bottom: 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

.chat-layout {
  flex: 1;
  display: flex;
  gap: 16px;
  min-height: 0;
}

/* ========== 左侧联系人面板 ========== */

.contact-panel {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
}

.search-box {
  padding: 16px;
  border-bottom: 1px solid var(--color-border);
  position: relative;
}

.search-results {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  box-shadow: var(--shadow-card-hover);
  z-index: 10;
  max-height: 240px;
  overflow-y: auto;
}

.search-result-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  cursor: pointer;
  transition: background var(--transition-fast);
}

.search-result-item:hover {
  background: rgba(64, 158, 255, 0.06);
}

.search-result-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.search-result-name {
  font-size: 14px;
  color: var(--color-text-primary);
  font-weight: 500;
}

.search-result-detail {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.search-loading {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 12px 16px;
  text-align: center;
  font-size: 13px;
  color: var(--color-text-secondary);
  z-index: 10;
}

.contact-list {
  flex: 1;
  overflow-y: auto;
}

.empty-contacts {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
}

.contact-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background var(--transition-fast);
}

.contact-item:hover {
  background: rgba(64, 158, 255, 0.04);
}

.contact-item.active {
  background: rgba(64, 158, 255, 0.08);
}

.contact-avatar {
  flex-shrink: 0;
}

.contact-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.contact-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.contact-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
}

.contact-time {
  font-size: 12px;
  color: var(--color-text-secondary);
  flex-shrink: 0;
}

.contact-preview {
  font-size: 13px;
  color: var(--color-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ========== 右侧聊天面板 ========== */

.chat-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 0;
  overflow: hidden;
  min-width: 0;
}

.chat-placeholder {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  color: var(--color-text-secondary);
  font-size: 15px;
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.chat-header-info {
  display: flex;
  flex-direction: column;
}

.chat-header-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-messages {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.message-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  max-width: 70%;
}

.message-row.is-self {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.msg-avatar {
  flex-shrink: 0;
}

.msg-bubble-wrapper {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.message-row.is-self .msg-bubble-wrapper {
  align-items: flex-end;
}

.msg-bubble {
  padding: 10px 14px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}

.bubble-self {
  background: var(--color-primary);
  color: #fff;
  border-bottom-right-radius: 4px;
}

.bubble-other {
  background: #f0f0f0;
  color: var(--color-text-primary);
  border-bottom-left-radius: 4px;
}

.msg-time {
  font-size: 11px;
  color: var(--color-text-secondary);
}

/* ========== 底部输入区 ========== */

.chat-input-area {
  padding: 12px 20px 16px;
  border-top: 1px solid var(--color-border);
  flex-shrink: 0;
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 10px;
}

.msg-textarea {
  flex: 1;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 10px 14px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  outline: none;
  color: var(--color-text-primary);
  background: #fafafa;
  transition: border-color var(--transition-fast);
  line-height: 1.6;
}

.msg-textarea:focus {
  border-color: var(--color-primary);
  background: #fff;
}

.msg-textarea::placeholder {
  color: var(--color-text-secondary);
}

.send-btn {
  flex-shrink: 0;
  height: 40px;
  padding: 0 20px;
}
</style>
