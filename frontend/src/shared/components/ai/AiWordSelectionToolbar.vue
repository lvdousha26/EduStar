<script setup>
import { ChatLineSquare, Close } from '@element-plus/icons-vue'
import { useWordSelection } from '@/shared/composables/useWordSelection'
import { useAiStore } from '@/stores/ai'

const { selectedText, toolbarVisible, toolbarPosition, hideToolbar } = useWordSelection({ enabled: true })
const store = useAiStore()

function handleExplain() {
  store.openPanel('explain', selectedText.value)
  hideToolbar()
  store.sendMessage(selectedText.value)
}
</script>

<template>
  <Teleport to="body">
    <div
      v-if="toolbarVisible"
      class="word-toolbar glass-card"
      :style="{
        position: 'fixed',
        left: toolbarPosition.x + 'px',
        top: toolbarPosition.y + 'px',
        transform: 'translate(-50%, -100%)',
      }"
    >
      <el-button size="small" type="primary" :icon="ChatLineSquare" @click="handleExplain">
        AI 解释
      </el-button>
      <el-button size="small" :icon="Close" @click="hideToolbar">关闭</el-button>
    </div>
  </Teleport>
</template>

<style scoped>
.word-toolbar {
  display: flex;
  gap: 8px;
  padding: 8px 12px;
  z-index: 9999;
  white-space: nowrap;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  border: 1px solid var(--color-border);
}
</style>
