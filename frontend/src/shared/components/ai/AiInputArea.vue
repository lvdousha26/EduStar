<script setup>
import { ref } from 'vue'
import { Promotion, Microphone } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useAiStore } from '@/stores/ai'

const store = useAiStore()
const inputText = ref('')
const isRecording = ref(false)
let recognition = null

function send() {
  const text = inputText.value.trim()
  if (!text || store.isStreaming) return

  if (store.inputContext === 'explain' || store.inputContext === 'challenge-hint') {
    store.sendMessage(text)
    store.inputContext = 'chat'
  } else {
    store.sendMessage(text)
  }
  inputText.value = ''
}

function startVoice() {
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
  if (!SpeechRecognition) {
    ElMessage.warning('您的浏览器不支持语音识别')
    return
  }

  if (!recognition) {
    recognition = new SpeechRecognition()
    recognition.lang = 'zh-CN'
    recognition.interimResults = false
    recognition.continuous = false
    recognition.onresult = (event) => {
      const transcript = event.results[0][0].transcript
      inputText.value += transcript
      isRecording.value = false
    }
    recognition.onerror = () => {
      isRecording.value = false
      ElMessage.error('语音识别失败，请重试')
    }
    recognition.onend = () => {
      isRecording.value = false
    }
  }

  isRecording.value = true
  recognition.start()
}
</script>

<template>
  <div class="input-area">
    <el-input
      v-model="inputText"
      type="textarea"
      :rows="3"
      placeholder="输入你的问题..."
      :disabled="store.isStreaming"
      resize="none"
      @keydown.enter.exact.prevent="send"
    />
    <div class="input-actions">
      <el-button
        :type="isRecording ? 'danger' : 'default'"
        :icon="Microphone"
        circle
        :class="{ recording: isRecording }"
        @click="startVoice"
      />
      <el-button
        class="send-btn"
        :icon="Promotion"
        :disabled="!inputText.trim() || store.isStreaming"
        @click="send"
      >
        发送
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.input-area {
  padding: 12px 16px;
  border-top: 1px solid var(--color-border);
  background: rgba(255, 255, 255, 0.4);
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.recording {
  animation: pulse 1s infinite;
}

.send-btn {
  background: #fff;
  border: 1px solid #ddd;
  color: #111;
  border-radius: 0.5rem;
  transition: background var(--transition-fast);
}

.send-btn:hover:not(:disabled) {
  background: #f5f5f5;
  border-color: #ccc;
}

.send-btn:disabled {
  background: #fafafa;
  border-color: #eee;
  color: #ccc;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(245, 108, 108, 0.4); }
  50% { box-shadow: 0 0 0 8px rgba(245, 108, 108, 0); }
}
</style>
