<script setup>
import { ref, computed, onMounted } from 'vue'
import { ChatDotRound, Minus, Close } from '@element-plus/icons-vue'
import { useDraggable, useWindowSize } from '@vueuse/core'
import { useAuthStore } from '@/stores/auth'
import { useAiStore } from '@/stores/ai'
import AiSessionList from './AiSessionList.vue'
import AiMessageArea from './AiMessageArea.vue'
import AiInputArea from './AiInputArea.vue'
import AiPaymentModal from './AiPaymentModal.vue'

const authStore = useAuthStore()
const store = useAiStore()
const paymentModalRef = ref(null)

// ==================== 拖拽（@vueuse/core useDraggable） ====================
const panelRef = ref(null)
const headerRef = ref(null)

const PANEL_W = 820
const PANEL_H = 600
const PADDING = 24

const { width: winW, height: winH } = useWindowSize()

const initialX = computed(() => winW.value - PANEL_W - PADDING)
const initialY = computed(() => winH.value - PANEL_H - PADDING)

const { x, y, style: dragStyle, isDragging } = useDraggable(panelRef, {
  initialValue: { x: initialX.value, y: initialY.value },
  handle: headerRef,
  exactPosition: true,
  preventDefault: true,
  stopPropagation: true,
  onStart: () => {
    if (panelRef.value) {
      panelRef.value.style.transition = 'none'
    }
  },
  onEnd: () => {
    if (panelRef.value) {
      panelRef.value.style.transition = ''
    }
  },
})

// ==================== 面板控制 ====================
function handleTrigger() {
  store.openPanel()
}

function handleUnlock() {
  paymentModalRef.value?.open()
}
</script>

<template>
  <template v-if="authStore.isStudent || authStore.isTeacher">
    <!-- 触发按钮（隐藏状态） -->
    <div
      v-if="store.panelState === 'hidden'"
      class="ai-trigger glass-card"
      @click="handleTrigger"
    >
      <el-icon :size="24"><ChatDotRound /></el-icon>
    </div>

    <!-- 最小化按钮 -->
    <div
      v-if="store.panelState === 'minimized'"
      class="ai-trigger glass-card"
      @click="store.restore()"
    >
      <el-icon :size="24"><ChatDotRound /></el-icon>
    </div>

    <!-- 主面板 -->
    <div
      v-if="store.panelState === 'open'"
      ref="panelRef"
      class="ai-panel glass-card"
      :class="{ 'is-dragging': isDragging }"
      :style="dragStyle"
    >
      <!-- 标题栏 -->
      <div ref="headerRef" class="panel-header">
        <span class="panel-title">AI 助学助手</span>
        <div class="panel-actions">
          <el-button link :icon="Minus" @click="store.minimize()" />
          <el-button link :icon="Close" @click="store.closePanel()" />
        </div>
      </div>

      <!-- 锁定状态 -->
      <div v-if="store.isUnlocked === false" class="panel-lock">
        <div class="lock-icon">🔒</div>
        <p class="lock-title">AI 助学为付费功能</p>
        <p class="lock-desc">解锁后可享受无限次 AI 对话、智能解题引导、划词解释等全部功能</p>
        <el-button type="primary" size="large" @click="handleUnlock">
          立即解锁 ¥9.90
        </el-button>
      </div>

      <!-- 加载中 -->
      <div v-else-if="store.isUnlocked === null" class="panel-lock">
        <p style="color: var(--color-text-secondary);">加载中...</p>
      </div>

      <!-- 正常内容 -->
      <div v-else class="panel-body">
        <AiSessionList />
        <div class="panel-main">
          <AiMessageArea />
          <AiInputArea />
        </div>
      </div>
    </div>

    <AiPaymentModal ref="paymentModalRef" />
  </template>
</template>

<style scoped>
.ai-trigger {
  position: fixed;
  bottom: 24px;
  right: 24px;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 101;
  color: var(--color-primary);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.ai-trigger:hover {
  transform: scale(1.1);
  box-shadow: var(--shadow-card-hover);
}

/* ========== 主面板 ========== */
.ai-panel {
  position: fixed;
  width: 820px;
  height: 600px;
  display: flex;
  flex-direction: column;
  z-index: 101;
  overflow: hidden;
  border: 1px solid var(--color-border);
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.15);
  user-select: none;
}

.ai-panel.is-dragging {
  box-shadow: 0 20px 64px rgba(0, 0, 0, 0.22);
}

.ai-panel:hover {
  transform: none !important;
  background: var(--bg-card) !important;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  cursor: move;
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.5);
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.panel-actions {
  display: flex;
  gap: 4px;
}

/* ========== 锁定覆盖层 ========== */
.panel-lock {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 40px;
  text-align: center;
}

.lock-icon { font-size: 56px; margin-bottom: 8px; }

.lock-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin: 0;
}

.lock-desc {
  font-size: 14px;
  color: var(--color-text-secondary);
  max-width: 360px;
  line-height: 1.6;
  margin: 0 0 8px;
}

/* ========== 面板主体 ========== */
.panel-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.panel-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* ========== 响应式 ========== */
@media (max-width: 900px) {
  .ai-panel {
    width: 100vw;
    height: 100vh;
    bottom: 0;
    right: 0;
    left: 0 !important;
    top: 0 !important;
    border-radius: 0;
  }
}
</style>
