<script setup>
import { watch, nextTick, ref } from 'vue'
import { RefreshRight } from '@element-plus/icons-vue'
import { useAiStore } from '@/stores/ai'
import AiMessageBubble from './AiMessageBubble.vue'
import aiAvatar from '@/assets/AI头像.gif'

const store = useAiStore()
const scrollRef = ref(null)

watch(
  () => store.messages.length,
  () => {
    nextTick(() => {
      if (scrollRef.value) {
        scrollRef.value.scrollTop = scrollRef.value.scrollHeight
      }
    })
  },
)

watch(
  () => store.messages.map((m) => m.content).join(''),
  () => {
    nextTick(() => {
      if (scrollRef.value) {
        scrollRef.value.scrollTop = scrollRef.value.scrollHeight
      }
    })
  },
)
</script>

<template>
  <div ref="scrollRef" class="message-area">
    <div v-if="store.messages.length === 0" class="msg-empty">
      <img :src="aiAvatar" alt="AI" class="empty-avatar" />
      <p>开始和 AI 助手对话吧</p>
    </div>

    <template v-for="msg in store.messages" :key="msg.id">
      <AiMessageBubble
        :message="msg"
        @delete="store.deleteMessage(msg.id)"
      />
      <div v-if="msg.role === 'assistant' && msg.interrupted" class="regenerate-row">
        <el-button
          type="primary"
          size="small"
          text
          :icon="RefreshRight"
          @click="store.regenerate(msg.id)"
        >
          重新生成
        </el-button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.message-area {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
}

.msg-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--color-text-secondary);
  font-size: 14px;
}

.empty-avatar {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  object-fit: cover;
  margin-bottom: 12px;
}

.regenerate-row {
  display: flex;
  justify-content: flex-start;
  margin-bottom: 16px;
  padding-left: 42px;
}
</style>
