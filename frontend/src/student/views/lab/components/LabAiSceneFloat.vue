<script setup>
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import LabAiScenePanel from './LabAiScenePanel.vue'
import aiAvatar from '@/assets/AI头像.gif'

const props = defineProps({
  sessionId: { type: Number, required: true },
  published: { type: Boolean, default: false },
  initialMessages: { type: Array, default: () => [] },
  defaultSceneName: { type: String, default: '' },
})

const emit = defineEmits(['draft-updated', 'published'])

const floatRef = ref(null)
const fabRef = ref(null)
const panelRef = ref(null)
const minimized = ref(false)
const x = ref(24)
const y = ref(72)
const savedPanelX = ref(24)
const savedPanelY = ref(72)

let dragging = false
let dragOffsetX = 0
let dragOffsetY = 0

function clampPosition(nextX, nextY, el) {
  const target = el ?? (minimized.value ? fabRef.value : floatRef.value)
  const parent = target?.parentElement
  if (!target || !parent) return { x: nextX, y: nextY }

  const parentRect = parent.getBoundingClientRect()
  const maxX = Math.max(0, parentRect.width - target.offsetWidth)
  const maxY = Math.max(0, parentRect.height - target.offsetHeight)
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
  const clamped = clampPosition(nextX, nextY, el)
  x.value = clamped.x
  y.value = clamped.y
  savedPanelX.value = clamped.x
  savedPanelY.value = clamped.y
}

function placeFabPosition() {
  const parent = fabRef.value?.parentElement
  if (!parent) return
  const parentRect = parent.getBoundingClientRect()
  const fabSize = 52
  const clamped = clampPosition(
    Math.max(16, parentRect.width - fabSize - 24),
    Math.max(56, parentRect.height - fabSize - 24),
    fabRef.value,
  )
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
  const clamped = clampPosition(nextX, nextY, floatRef.value)
  x.value = clamped.x
  y.value = clamped.y
}

function onHeaderPointerUp(e) {
  if (!dragging) return
  dragging = false
  savedPanelX.value = x.value
  savedPanelY.value = y.value
  e.currentTarget.releasePointerCapture?.(e.pointerId)
}

function minimizePanel() {
  savedPanelX.value = x.value
  savedPanelY.value = y.value
  minimized.value = true
  nextTick(() => placeFabPosition())
}

function restorePanel() {
  minimized.value = false
  nextTick(() => {
    const clamped = clampPosition(savedPanelX.value, savedPanelY.value, floatRef.value)
    x.value = clamped.x
    y.value = clamped.y
  })
}

onMounted(() => {
  nextTick(() => placeInitialPosition())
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
    v-show="!minimized"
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
      <button type="button" class="float-minimize" title="最小化" @click="minimizePanel">—</button>
    </header>

    <LabAiScenePanel
      ref="panelRef"
      floating
      :session-id="sessionId"
      :published="published"
      :initial-messages="initialMessages"
      :default-scene-name="defaultSceneName"
      @draft-updated="emit('draft-updated')"
      @published="emit('published')"
    />
  </div>

  <button
    v-show="minimized"
    ref="fabRef"
    type="button"
    class="ai-scene-fab"
    :style="{ left: `${x}px`, top: `${y}px` }"
    title="展开 AI 场景创作"
    @click="restorePanel"
  >
    <img :src="aiAvatar" class="fab-avatar" alt="AI" />
  </button>
</template>

<style scoped>
.ai-scene-float {
  position: absolute;
  z-index: 30;
  width: min(440px, calc(100% - 32px));
  height: min(580px, calc(100% - 96px));
  display: flex;
  flex-direction: column;
  border-radius: 16px;
  background: #f8f9fb;
  border: 1px solid rgba(44, 62, 80, 0.1);
  box-shadow: 0 16px 48px rgba(44, 62, 80, 0.16);
  overflow: hidden;
  backdrop-filter: blur(12px);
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

.float-minimize {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.7);
  color: rgba(44, 62, 80, 0.65);
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.float-minimize:hover {
  background: rgba(74, 144, 217, 0.12);
  color: #2563eb;
}

.ai-scene-float :deep(.ai-scene-panel) {
  flex: 1;
  min-height: 0;
  height: auto;
}

.ai-scene-fab {
  position: absolute;
  z-index: 30;
  width: 52px;
  height: 52px;
  padding: 0;
  border: 1px solid rgba(44, 62, 80, 0.12);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(44, 62, 80, 0.18);
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.15s, box-shadow 0.15s;
}

.ai-scene-fab:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(44, 62, 80, 0.22);
}

.fab-avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
</style>
