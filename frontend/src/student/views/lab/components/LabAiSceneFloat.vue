<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import LabAiScenePanel from './LabAiScenePanel.vue'

const props = defineProps({
  sessionId: { type: Number, required: true },
  published: { type: Boolean, default: false },
  initialMessages: { type: Array, default: () => [] },
})

const emit = defineEmits(['draft-updated', 'published', 'close'])

const floatRef = ref(null)
const panelRef = ref(null)
const x = ref(24)
const y = ref(72)

let dragging = false
let dragOffsetX = 0
let dragOffsetY = 0

function clampPosition(nextX, nextY) {
  const el = floatRef.value
  const parent = el?.parentElement
  if (!el || !parent) return { x: nextX, y: nextY }

  const parentRect = parent.getBoundingClientRect()
  const maxX = Math.max(0, parentRect.width - el.offsetWidth)
  const maxY = Math.max(0, parentRect.height - el.offsetHeight)
  return {
    x: Math.min(Math.max(0, nextX), maxX),
    y: Math.min(Math.max(0, nextY), maxY),
  }
}

function placeInitialPosition() {
  const el = floatRef.value
  const parent = el?.parentElement
  if (!el || !parent) return

  const parentRect = parent.getBoundingClientRect()
  const nextX = Math.max(16, parentRect.width - el.offsetWidth - 24)
  const nextY = Math.max(56, 72)
  const clamped = clampPosition(nextX, nextY)
  x.value = clamped.x
  y.value = clamped.y
}

function onHeaderPointerDown(e) {
  if (e.button !== 0) return
  if (e.target.closest('button')) return

  const parent = floatRef.value?.parentElement
  if (!parent) return

  const parentRect = parent.getBoundingClientRect()
  dragging = true
  dragOffsetX = e.clientX - parentRect.left - x.value
  dragOffsetY = e.clientY - parentRect.top - y.value
  e.currentTarget.setPointerCapture?.(e.pointerId)
  e.preventDefault()
}

function onHeaderPointerMove(e) {
  if (!dragging) return
  const parent = floatRef.value?.parentElement
  if (!parent) return

  const parentRect = parent.getBoundingClientRect()
  const nextX = e.clientX - parentRect.left - dragOffsetX
  const nextY = e.clientY - parentRect.top - dragOffsetY
  const clamped = clampPosition(nextX, nextY)
  x.value = clamped.x
  y.value = clamped.y
}

function onHeaderPointerUp(e) {
  if (!dragging) return
  dragging = false
  e.currentTarget.releasePointerCapture?.(e.pointerId)
}

function closePanel() {
  panelRef.value?.abortStream?.()
  emit('close')
}

onMounted(() => {
  placeInitialPosition()
})

onUnmounted(() => {
  panelRef.value?.abortStream?.()
})

defineExpose({
  abortStream: () => panelRef.value?.abortStream?.(),
  submitMessage: (text, options) => panelRef.value?.submitMessage?.(text, options) ?? false,
})
</script>

<template>
  <div
    ref="floatRef"
    class="ai-scene-float"
    :style="{ left: `${x}px`, top: `${y}px` }"
  >
    <header
      class="float-header"
      @pointerdown="onHeaderPointerDown"
      @pointermove="onHeaderPointerMove"
      @pointerup="onHeaderPointerUp"
      @pointercancel="onHeaderPointerUp"
    >
      <div class="float-header-main">
        <span class="float-grabber" aria-hidden="true">⋮⋮</span>
        <span class="float-title">AI 场景创作</span>
      </div>
      <button type="button" class="float-close" title="关闭" @click="closePanel">×</button>
    </header>

    <LabAiScenePanel
      ref="panelRef"
      floating
      :session-id="sessionId"
      :published="published"
      :initial-messages="initialMessages"
      @draft-updated="emit('draft-updated')"
      @published="emit('published')"
    />
  </div>
</template>

<style scoped>
.ai-scene-float {
  position: absolute;
  z-index: 30;
  width: min(420px, calc(100% - 32px));
  height: min(560px, calc(100% - 96px));
  display: flex;
  flex-direction: column;
  border-radius: 14px;
  background: #f8f9fb;
  border: 1px solid rgba(44, 62, 80, 0.12);
  box-shadow: 0 12px 40px rgba(44, 62, 80, 0.18);
  overflow: hidden;
  backdrop-filter: blur(10px);
}

.float-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.12), rgba(74, 144, 217, 0.1));
  border-bottom: 1px solid rgba(44, 62, 80, 0.08);
  cursor: grab;
  user-select: none;
  touch-action: none;
}

.float-header:active {
  cursor: grabbing;
}

.float-header-main {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.float-grabber {
  font-size: 12px;
  letter-spacing: -2px;
  color: rgba(44, 62, 80, 0.35);
}

.float-title {
  font-size: 14px;
  font-weight: 700;
  color: #2c3e50;
}

.float-close {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.7);
  color: rgba(44, 62, 80, 0.65);
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.float-close:hover {
  background: rgba(220, 38, 38, 0.1);
  color: #dc2626;
}

.ai-scene-float :deep(.ai-scene-panel) {
  flex: 1;
  min-height: 0;
  height: auto;
}
</style>
