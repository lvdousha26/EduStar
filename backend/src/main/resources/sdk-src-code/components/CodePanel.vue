<template>
  <section v-if="visible" class="code-panel">
    <div class="code-panel-header">
      <span class="code-panel-title">算法代码</span>
      <span class="code-panel-lang">Python</span>
    </div>

    <div v-if="description" class="code-step-callout">
      <span class="code-step-label">当前步骤</span>
      <p class="code-step-text">{{ description }}</p>
    </div>

    <div v-if="varEntries.length" class="code-panel-vars">
      <span v-for="[key, val] in varEntries" :key="key" class="code-var-chip">
        <span class="code-var-key">{{ key }}</span>
        <span class="code-var-eq">=</span>
        <span class="code-var-val">{{ formatVar(val) }}</span>
      </span>
    </div>

    <div ref="bodyRef" class="code-panel-body">
      <div class="code-lines">
        <div
          v-for="(line, idx) in codeLines"
          :key="idx"
          :ref="el => setLineRef(idx, el)"
          class="code-line"
          :class="{ highlighted: highlightedSet.has(idx + 1) }"
        >
          <span class="line-num">{{ idx + 1 }}</span>
          <span class="line-text">{{ line || ' ' }}</span>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import {computed, nextTick, onMounted, onUnmounted, ref, watch} from 'vue'
import {subscribeCodePanel} from '../codePanel/codePanelBridge.js'

const visible = ref(false)
const source = ref('')
const lines = ref([])
const description = ref('')
const vars = ref({})

const bodyRef = ref(null)
/** @type {Map<number, Element>} */
const lineRefs = new Map()

const codeLines = computed(() => source.value.split('\n'))
const highlightedSet = computed(() => new Set(lines.value))
const varEntries = computed(() => Object.entries(vars.value))

function formatVar(val) {
  if (Array.isArray(val)) return `[${val.join(', ')}]`
  if (val != null && typeof val === 'object') return JSON.stringify(val)
  return String(val)
}

/** @param {number} idx @param {Element|null} el */
function setLineRef(idx, el) {
  if (el) lineRefs.set(idx, el)
  else lineRefs.delete(idx)
}

function scrollToHighlighted() {
  const container = bodyRef.value
  if (!container || lines.value.length === 0) return

  const sorted = [...lines.value].sort((a, b) => a - b)
  const firstEl = lineRefs.get(sorted[0] - 1)
  const lastEl = lineRefs.get(sorted[sorted.length - 1] - 1)
  if (!firstEl || !lastEl) return

  const cRect = container.getBoundingClientRect()
  const fRect = firstEl.getBoundingClientRect()
  const lRect = lastEl.getBoundingClientRect()

  const blockTop = fRect.top - cRect.top + container.scrollTop
  const blockBottom = lRect.bottom - cRect.top + container.scrollTop
  const blockHeight = blockBottom - blockTop
  const viewHeight = container.clientHeight

  let targetScroll
  if (blockHeight >= viewHeight) {
    targetScroll = blockTop - 8
  } else {
    const blockCenter = (blockTop + blockBottom) / 2
    targetScroll = blockCenter - viewHeight / 2
  }

  const maxScroll = container.scrollHeight - viewHeight
  container.scrollTo({
    top: Math.max(0, Math.min(targetScroll, maxScroll)),
    behavior: 'smooth',
  })
}

/** @param {import('../codePanel/codePanelBridge.js').CodePanelState} s */
function applyState(s) {
  visible.value = s.visible
  source.value = s.source
  lines.value = s.lines
  description.value = s.description
  vars.value = s.vars
}

watch(lines, () => {
  nextTick(scrollToHighlighted)
})

watch(visible, v => {
  if (v) nextTick(scrollToHighlighted)
})

let unsubscribe = null

onMounted(() => {
  unsubscribe = subscribeCodePanel(applyState)
})

onUnmounted(() => {
  unsubscribe?.()
})
</script>

<style scoped>
.code-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  border-top: 1px solid rgba(44, 62, 80, 0.12);
  background: #fff;
}

.code-panel-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px 10px;
  background: rgba(44, 62, 80, 0.03);
  border-bottom: 1px solid rgba(44, 62, 80, 0.08);
}

.code-panel-title {
  font-size: 14px;
  font-weight: 700;
  color: #2c3e50;
  letter-spacing: 0.5px;
}

.code-panel-lang {
  font-size: 11px;
  font-weight: 600;
  color: #2563eb;
  padding: 2px 8px;
  border-radius: 4px;
  background: rgba(74, 144, 217, 0.1);
}

.code-step-callout {
  flex-shrink: 0;
  margin: 10px 14px 0;
  padding: 12px 14px 12px 16px;
  border-radius: 10px;
  background: linear-gradient(135deg, rgba(74, 144, 217, 0.14), rgba(37, 99, 235, 0.05));
  border: 1px solid rgba(74, 144, 217, 0.22);
  border-left: 4px solid #2563eb;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.08);
}

.code-step-label {
  display: block;
  margin-bottom: 6px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1.5px;
  color: #2563eb;
}

.code-step-text {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  line-height: 1.6;
  color: #1e3a5f;
}

.code-panel-vars {
  flex-shrink: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 10px 14px 0;
}

.code-var-chip {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px 8px;
  border-radius: 6px;
  background: rgba(74, 144, 217, 0.1);
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 12px;
}

.code-var-key {
  color: #7c3aed;
  font-weight: 600;
}

.code-var-eq {
  color: rgba(44, 62, 80, 0.4);
}

.code-var-val {
  color: #0f766e;
  word-break: break-all;
}

.code-panel-body {
  flex: 1;
  min-height: 0;
  margin-top: 8px;
  overflow: auto;
  scroll-padding: 12px;
}

.code-lines {
  padding: 4px 0 12px;
  font-family: 'Consolas', 'Courier New', monospace;
  font-size: 13px;
  line-height: 1.6;
  min-width: max-content;
}

.code-line {
  display: flex;
  padding: 0 8px 0 0;
  white-space: pre;
}

.code-line.highlighted {
  background: rgba(250, 204, 21, 0.35);
}

.code-line.highlighted .line-num {
  background: rgba(250, 204, 21, 0.5);
  color: #92400e;
}

.line-num {
  flex-shrink: 0;
  width: 32px;
  padding-right: 8px;
  text-align: right;
  color: rgba(44, 62, 80, 0.3);
  background: rgba(44, 62, 80, 0.03);
  user-select: none;
}

.line-text {
  flex: 1;
  min-width: 0;
  color: #1e293b;
  padding-left: 6px;
}
</style>
