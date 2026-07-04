<script setup>
import { useRoute } from 'vue-router'
import { useAiStore } from '@/stores/ai'
import PlaceholderPage from '@/shared/components/PlaceholderPage.vue'

const route = useRoute()
const aiStore = useAiStore()

function handleAiHelp() {
  aiStore.inputContext = 'explain'
  aiStore.openPanel('chat', '')
  aiStore.sendMessage('我在闯关答题中遇到了困难，请给我一些解题思路引导，不要直接给出答案。')
}
</script>

<template>
  <PlaceholderPage :title="route.meta.title" />
  <div style="position: fixed; bottom: 100px; right: 24px; z-index: 99;">
    <el-tooltip content="AI 求助">
      <el-button
        type="warning"
        circle
        size="large"
        @click="handleAiHelp"
      >
        <el-icon :size="22"><ChatDotRound /></el-icon>
      </el-button>
    </el-tooltip>
  </div>
</template>
