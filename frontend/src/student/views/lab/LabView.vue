<template>
  <div class="app-container">
    <aside class="sidebar sidebar-left">
      <div class="sidebar-header">场景</div>
      <div class="open-scene-bar">
        <button type="button" class="ai-create-btn" :disabled="aiCreateLoading" @click="startAiCreate">
          {{ aiCreateLoading ? '正在创建…' : 'AI 创建场景' }}
        </button>
        <button type="button" class="open-scene-btn" @click="openScenePicker">打开本地场景</button>
        <button
          v-if="currentSceneServerFileId && !aiCreateMode"
          type="button"
          class="ai-adapt-btn"
          :disabled="aiCreateLoading"
          @click="startAiAdapt"
        >
          {{ aiCreateLoading ? '正在创建…' : 'AI 改编' }}
        </button>
        <input
          ref="sceneFileInputRef"
          type="file"
          accept=".js"
          class="scene-file-input"
          @change="onSceneFileSelected"
        />
        <p v-if="openSceneError" class="open-scene-error">{{ openSceneError }}</p>
        <p v-if="serverError" class="open-scene-error">{{ serverError }}</p>
      </div>
      <nav class="scene-nav">
        <p v-if="serverLoading" class="scene-nav-empty">正在从服务器加载场景…</p>
        <p v-else-if="!sceneGroups.length" class="scene-nav-empty">暂无场景，点击「打开本地场景」加载 .js 文件</p>
        <section v-for="group in sceneGroups" :key="group.label" class="scene-group">
          <div class="group-label">{{ group.label }}</div>
          <button
            v-for="scene in group.scenes"
            :key="scene.id"
            type="button"
            class="scene-btn"
            :class="{ active: scene.id === currentSceneId && !aiCreateMode }"
            @click="selectScene(scene.id)"
          >
            {{ scene.name }}
          </button>
        </section>
      </nav>
    </aside>

    <main class="main-area">
      <div class="title-bar">{{ canvasTitle }}</div>
      <canvas ref="canvasRef" class="physics-canvas"></canvas>
      <div class="canvas-bottom-right">
        <button
          type="button"
          class="pointer-lines-toggle"
          :class="{ active: showPointerLines }"
          :title="showPointerLines ? '隐藏指针连线' : '显示指针连线'"
          @click="togglePointerLines"
        >
          <svg class="pointer-lines-icon" viewBox="0 0 16 16" aria-hidden="true">
            <path
              d="M2 8c2.5-2.5 4.5-2.5 6 0s3.5 2.5 6 0"
              fill="none"
              stroke="currentColor"
              stroke-width="1.5"
              stroke-linecap="round"
              stroke-dasharray="2.5 2"
            />
            <circle cx="2" cy="8" r="1.25" fill="currentColor"/>
            <circle cx="14" cy="8" r="1.25" fill="currentColor"/>
          </svg>
          <span>指针线</span>
        </button>
        <div class="time-scale-panel">
        <div class="time-scale-presets">
          <button
            type="button"
            class="time-preset-btn time-stop-btn"
            :class="{ active: isAnimating }"
            aria-label="停止"
            title="停止当前动画（Esc）"
            @click="stopAnimation"
          >
            <svg class="time-icon" viewBox="0 0 16 16" aria-hidden="true">
              <rect x="3.5" y="3.5" width="9" height="9" rx="1" fill="currentColor"/>
            </svg>
          </button>
          <button
            type="button"
            class="time-preset-btn"
            :class="{ active: timeScale <= 0 }"
            :aria-label="timeScale <= 0 ? '继续' : '暂停'"
            title="暂停/继续（空格）"
            @click="togglePause"
          >
            <svg v-if="timeScale <= 0" class="time-icon" viewBox="0 0 16 16" aria-hidden="true">
              <path d="M4.5 2.5v11l9-5.5z" fill="currentColor"/>
            </svg>
            <svg v-else class="time-icon" viewBox="0 0 16 16" aria-hidden="true">
              <rect x="3.5" y="2.5" width="3" height="11" rx="0.75" fill="currentColor"/>
              <rect x="9.5" y="2.5" width="3" height="11" rx="0.75" fill="currentColor"/>
            </svg>
          </button>
          <button
            v-for="n in 3"
            :key="n"
            type="button"
            class="time-preset-btn"
            :class="{ active: timeScale === n }"
            :aria-label="`${n} 倍速`"
            :title="`${n}× 倍速（${n}）`"
            @click="setSpeed(n)"
          >
            <svg class="time-icon time-icon-speed" viewBox="0 0 16 16" aria-hidden="true">
              <path
                v-for="i in n"
                :key="i"
                :d="chevronPath(i)"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </button>
        </div>
        <input
          v-model.number="timeScale"
          class="time-scale-slider"
          type="range"
          min="0"
          max="3"
          step="0.25"
          @dblclick="timeScale = 1"
        />
        <span class="time-scale-value">{{ timeScaleLabel }}</span>
        </div>
      </div>
      <div class="hint">{{ hint }}</div>
      <LabAiSceneFloat
        v-if="aiCreateMode && aiSessionId"
        ref="aiFloatRef"
        :key="aiSessionId"
        :session-id="aiSessionId"
        :published="aiSessionPublished"
        :initial-messages="aiSessionMessages"
        :default-scene-name="aiSessionDefaultSceneName"
        @draft-updated="reloadAiDraft"
        @published="onAiScenePublished"
      />
    </main>

    <aside class="sidebar sidebar-right">
      <div class="sidebar-right-top">
        <div class="sidebar-header">操作</div>
        <div v-if="inputConfig" class="control-panel">
        <h2 class="control-title">{{ inputConfig.title }}</h2>
        <p class="control-desc">{{ inputConfig.description }}</p>

        <template v-if="inputConfig.type === 'numbers' || inputConfig.type === 'heap-values'">
          <div class="field-label-row">
            <label class="field-label">输入数据</label>
            <button
              type="button"
              class="gen-btn"
              :disabled="isAnimating"
              @click="generateRandomValues"
            >
              随机生成 {{ randomGenCount }} 个
            </button>
          </div>
          <textarea
            v-model="formValues"
            class="control-textarea"
            :placeholder="inputConfig.placeholder"
            rows="4"
            :disabled="isAnimating"
          />
          <p v-if="inputConfig.maxCount" class="field-hint">最多 {{ inputConfig.maxCount }} 个</p>
        </template>

        <template v-else-if="inputConfig.type === 'grid'">
          <div class="field-row">
            <label class="field-label">行数</label>
            <input v-model.number="formRows" class="control-input" type="number" min="1" :max="inputConfig.maxRows" :disabled="isAnimating"/>
          </div>
          <div class="field-row">
            <label class="field-label">列数</label>
            <input v-model.number="formCols" class="control-input" type="number" min="1" :max="inputConfig.maxCols" :disabled="isAnimating"/>
          </div>
        </template>

        <template v-else-if="inputConfig.type === 'matrix'">
          <div class="field-row">
            <label class="field-label">A 行数 m</label>
            <input v-model.number="formM" class="control-input" type="number" min="1" :max="inputConfig.maxM" :disabled="isAnimating"/>
          </div>
          <div class="field-row">
            <label class="field-label">A 列数 n</label>
            <input v-model.number="formN" class="control-input" type="number" min="1" :max="inputConfig.maxN" :disabled="isAnimating"/>
          </div>
          <div class="field-row">
            <label class="field-label">B 列数 p</label>
            <input v-model.number="formP" class="control-input" type="number" min="1" :max="inputConfig.maxP" :disabled="isAnimating"/>
          </div>
        </template>

        <template v-else-if="inputConfig.type === 'array2d'">
          <div class="aux-actions">
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('swap-rows')">
              交换第 0、1 行
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('swap-cols')">
              交换第 0、1 列
            </button>
          </div>
        </template>

        <template v-else-if="inputConfig.type === 'linkedlist'">
          <div class="aux-actions">
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('push-front')">
              头插
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('init-p')">
              p = head
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('p-next')">
              p = p→next
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('insert-after')">
              p 后插入
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('remove-p-next')">
              删除 p→next
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('remove-p')">
              删除 p 节点
            </button>
            <button type="button" class="aux-btn" :disabled="isAnimating" @click="runWithAction('pop-front')">
              删表头
            </button>
          </div>
        </template>

        <p v-if="formError" class="form-error">{{ formError }}</p>

        <button
          v-if="inputConfig.type !== 'linkedlist'"
          type="button"
          class="confirm-btn"
          :disabled="isAnimating"
          @click="confirmRun"
        >
          {{ confirmLabel }}
        </button>
        </div>
        <div v-else-if="currentSceneId && !inputConfig" class="control-panel control-panel-empty">
          <h2 class="control-title">未配置操作栏</h2>
          <p class="control-desc">
            请在场景文件的 <code>meta.input</code> 中声明右侧输入表单，例如：
          </p>
          <pre class="meta-example">export const meta = {
  group: '排序',
  name: '冒泡排序',
  input: {
    type: 'numbers',
    title: '冒泡排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}</pre>
        </div>
        <div v-else-if="!currentSceneId" class="control-panel control-panel-empty">
          <h2 class="control-title">尚未加载场景</h2>
          <p class="control-desc">从左侧场景列表选择一个场景即可开始。</p>
        </div>
      </div>
      <CodePanel />
    </aside>
  </div>
</template>

<script setup>
import {computed, nextTick, onMounted, onUnmounted, ref, watch} from 'vue'
import {ElMessage} from 'element-plus'
import CodePanel from './components/CodePanel.vue'
import LabAiSceneFloat from './components/LabAiSceneFloat.vue'
import {initApp} from './app.js'
import {APP_TITLE, formatDocumentTitle} from './appMeta.js'
import {getSceneById, getScenes, registerScene} from './scenes/sceneRegistry.js'
import {generateRandomSequence, getSceneInputConfig, randomSequenceCount} from './scenes/sceneInputConfig.js'
import {isInputValidationError, validateRunInput} from './scenes/sceneRunValidation.js'
import {loadUserSceneFromSource} from './scenes/userSceneLoader.js'
import {formatSceneErrorReport, formatSidebarRawInput} from './utils/aiSceneAutoFix.js'
import {getAccessToken} from '@/shared/utils/auth'
import request from '@/shared/utils/request'

const canvasRef = ref(null)
const currentSceneId = ref(null)
const hint = ref('从左侧选择场景 · WASD 移动视角 · 空格暂停')
const sceneList = ref(getScenes())
const timeScale = ref(1)
const resumeSpeed = ref(1)
const showPointerLines = ref(true)
const isAnimating = ref(false)
const formValues = ref('')
const formRows = ref(4)
const formCols = ref(5)
const formM = ref(2)
const formN = ref(3)
const formP = ref(2)
const formError = ref('')
/** 最近一次传给 run() 的参数（用于错误上报） */
const lastRunParams = ref(/** @type {Record<string, unknown>} */ ({}))
const openSceneError = ref('')
const serverLoading = ref(false)
const serverError = ref('')
/** @type {import('vue').Ref<HTMLInputElement|null>} */
const sceneFileInputRef = ref(null)

const aiCreateMode = ref(false)
const aiCreateLoading = ref(false)
const aiSessionId = ref(null)
const aiSessionPublished = ref(false)
const aiSessionMessages = ref([])
const aiSessionDefaultSceneName = ref('')
/** @type {import('vue').Ref<import('./components/LabAiSceneFloat.vue').default|null>} */
const aiFloatRef = ref(null)
/** 同 id 场景热更新时强制刷新右侧 input / 标题等 derived 状态 */
const sceneReloadToken = ref(0)
/** 避免同一错误重复自动上报 */
let lastAutoReportKey = ''

function bumpSceneReload() {
  sceneReloadToken.value++
}

function resetAutoReportState() {
  lastAutoReportKey = ''
}

function shouldAutoReportSceneError() {
  return aiCreateMode.value
    && aiSessionId.value
    && String(currentSceneId.value ?? '').startsWith('ai-scene-')
}

function collectSidebarRawInput() {
  return formatSidebarRawInput(inputConfig.value, {
    formValues: formValues.value,
    formRows: formRows.value,
    formCols: formCols.value,
    formM: formM.value,
    formN: formN.value,
    formP: formP.value,
    lastRunParams: lastRunParams.value,
  })
}

async function reportSceneErrorToAi(stage, error) {
  if (!shouldAutoReportSceneError()) return

  const message = error instanceof Error ? error.message : String(error ?? '未知错误')
  const sidebarInput = collectSidebarRawInput()
  const key = `${stage}:${message}:${sidebarInput}`
  if (key === lastAutoReportKey) return

  await nextTick()
  const panel = aiFloatRef.value
  if (!panel?.submitMessage) return

  const text = formatSceneErrorReport(stage, error, {
    sceneName: currentScene.value?.name,
    sidebarInput,
  })
  const sent = panel.submitMessage(text, {auto: true})
  if (sent) lastAutoReportKey = key
}

function aiSceneLiveId(sessionId) {
  return `ai-scene-${sessionId}`
}

const sceneGroups = computed(() => {
  const order = []
  /** @type {Map<string, import('./scenes/sceneRegistry.js').SceneDef[]>} */
  const byLabel = new Map()
  for (const scene of sceneList.value) {
    const label = scene.group || '未分类'
    if (!byLabel.has(label)) {
      byLabel.set(label, [])
      order.push(label)
    }
    byLabel.get(label).push(scene)
  }
  return order.map(label => ({label, scenes: byLabel.get(label) ?? []}))
})

const currentScene = computed(() => {
  sceneReloadToken.value
  return getSceneById(currentSceneId.value)
})

const currentSceneServerFileId = computed(() => {
  sceneReloadToken.value
  return currentScene.value?.serverFileId ?? null
})

const canvasTitle = computed(() => currentScene.value?.name ?? APP_TITLE)

const inputConfig = computed(() => {
  sceneReloadToken.value
  const scene = currentScene.value
  return scene?.input ?? getSceneInputConfig(currentSceneId.value ?? '')
})

watch(canvasTitle, title => {
  document.title = formatDocumentTitle(title === APP_TITLE ? '' : title)
}, {immediate: true})

const randomGenCount = computed(() => {
  const max = inputConfig.value?.maxCount
  return max ? randomSequenceCount(max) : 0
})

const confirmLabel = computed(() => {
  const cfg = inputConfig.value
  if (cfg?.confirmLabel) return cfg.confirmLabel
  const t = cfg?.type
  if (t === 'array2d') return '确认尾插'
  if (t === 'step') return '确认'
  return '确认并播放'
})

const timeScaleLabel = computed(() => {
  if (timeScale.value <= 0) return '暂停'
  const s = timeScale.value
  return Number.isInteger(s) ? `${s}×` : `${s.toFixed(2).replace(/\.?0+$/, '')}×`
})

function togglePause() {
  if (timeScale.value <= 0) {
    timeScale.value = resumeSpeed.value || 1
  } else {
    resumeSpeed.value = timeScale.value
    timeScale.value = 0
  }
}

function isTypingTarget(el) {
  if (!(el instanceof HTMLElement)) return false
  if (el instanceof HTMLInputElement || el instanceof HTMLTextAreaElement || el instanceof HTMLSelectElement) return true
  return el.isContentEditable
}

function onKeyDown(e) {
  if (e.repeat || isTypingTarget(e.target)) return

  if (e.key === ' ') {
    e.preventDefault()
    togglePause()
    return
  }

  if (e.key === '1' || e.key === '2' || e.key === '3') {
    e.preventDefault()
    setSpeed(Number(e.key))
    return
  }

  if (e.key === 'Escape') {
    // 不 preventDefault，避免干扰浏览器退出全屏等默认行为
    stopAnimation()
  }
}

function setSpeed(n) {
  timeScale.value = n
  resumeSpeed.value = n
}

/** @param {number} index 1-based chevron index */
function chevronPath(index) {
  const x = 2 + (index - 1) * 4.5
  return `M${x} 3 L${x + 4} 8 L${x} 13`
}

/** @type {ReturnType<typeof initApp>|null} */
let app = null
/** @type {number|null} */
let animPollId = null

watch(timeScale, v => {
  if (app?.engine) app.engine.timeScale = Math.max(0, v)
})

watch(showPointerLines, v => {
  if (app?.engine) app.engine.showPointerLines = v
})

function togglePointerLines() {
  showPointerLines.value = !showPointerLines.value
}

function refreshSceneNav() {
  sceneList.value = getScenes()
}

function resetFormForScene(id) {
  if (!id) return
  formError.value = ''
  const scene = getSceneById(id)
  const cfg = scene?.input ?? getSceneInputConfig(id)
  if (!cfg) return
  if (cfg.type === 'grid') {
    formRows.value = cfg.defaultRows ?? 4
    formCols.value = cfg.defaultCols ?? 5
  } else if (cfg.type === 'matrix') {
    formM.value = cfg.defaultM ?? 2
    formN.value = cfg.defaultN ?? 3
    formP.value = cfg.defaultP ?? 2
  } else if (cfg.type === 'numbers' || cfg.type === 'heap-values') {
    formValues.value = ''
  }
}

function syncAnimating() {
  if (app) isAnimating.value = app.isAnimating()
}

function stopAnimation() {
  app?.stopAnimation()
  syncAnimating()
}

function generateRandomValues() {
  const cfg = inputConfig.value
  if (!cfg?.maxCount) return
  formError.value = ''
  formValues.value = generateRandomSequence(cfg.maxCount)
}

function buildRunParams(action) {
  const cfg = inputConfig.value
  if (!cfg) return {}
  switch (cfg.type) {
    case 'numbers':
    case 'heap-values':
      return {values: formValues.value}
    case 'grid':
      return {rows: formRows.value, cols: formCols.value}
    case 'matrix':
      return {m: formM.value, n: formN.value, p: formP.value}
    case 'array2d':
      return action ? {action} : {}
    case 'linkedlist':
      return action ? {action} : {}
    case 'step':
      return {}
    default:
      return {}
  }
}

function runWithAction(action) {
  if (!app || isAnimating.value) return
  formError.value = ''
  const params = buildRunParams(action)
  lastRunParams.value = {...params}
  const inputCheck = validateRunInput(inputConfig.value, params)
  if (!inputCheck.ok) {
    formError.value = inputCheck.error
    return
  }
  try {
    const result = app.runScene(params)
    if (!result.ok) {
      formError.value = result.error
      // run() 返回的错误多为输入/ busy 校验，不是场景代码 bug
      if (!isInputValidationError(result.error)) {
        reportSceneErrorToAi('运行', new Error(result.error))
      }
      return
    }
  } catch (e) {
    const msg = e instanceof Error ? e.message : String(e)
    formError.value = msg
    reportSceneErrorToAi('运行', e)
    return
  }
  syncAnimating()
}

function confirmRun() {
  runWithAction(null)
}

function selectScene(id) {
  if (!app || id === currentSceneId.value) return
  exitAiCreateMode()
  app.stopAnimation()
  const scene = app.switchScene(id)
  if (scene) {
    currentSceneId.value = scene.id
    hint.value = scene.hint
    resetFormForScene(scene.id)
    syncAnimating()
  }
}

function openScenePicker() {
  openSceneError.value = ''
  sceneFileInputRef.value?.click()
}

async function loadAiDraft(sessionId, { silent = false, onLoadError = false } = {}) {
  if (!app || !sessionId) return false
  try {
    const token = getAccessToken()
    const response = await fetch(`/api/ai-scene/sessions/${sessionId}/draft/content`, {
      headers: token ? {Authorization: `Bearer ${token}`} : {},
    })
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`)
    }
    const source = await response.text()
    const result = await app.loadSceneFromSource(source, 'draft.scene.js', {
      sceneId: aiSceneLiveId(sessionId),
    })
    if (!result.ok) {
      throw new Error(result.error)
    }
    currentSceneId.value = result.scene.id
    bumpSceneReload()
    resetAutoReportState()
    hint.value = result.scene.hint
    resetFormForScene(result.scene.id)
    refreshSceneNav()
    syncAnimating()
    if (!silent) {
      ElMessage.success('已加载最新场景草稿')
    }
    return true
  } catch (e) {
    console.warn('加载 AI 草稿失败:', e)
    const message = e instanceof Error ? e.message : '加载场景草稿失败'
    if (onLoadError || !silent) {
      ElMessage.error(onLoadError ? `场景草稿已更新但加载失败：${message}` : '加载场景草稿失败')
    }
    reportSceneErrorToAi('加载', e instanceof Error ? e : new Error(message))
    return false
  }
}

async function reloadAiDraft() {
  if (!aiSessionId.value) return
  app?.stopAnimation()
  await loadAiDraft(aiSessionId.value, { silent: true, onLoadError: true })
}

function exitAiCreateMode() {
  aiCreateMode.value = false
  aiSessionId.value = null
  aiSessionPublished.value = false
  aiSessionMessages.value = []
  aiSessionDefaultSceneName.value = ''
  resetAutoReportState()
}

function suggestPublishSceneName(sessionTitle) {
  if (!sessionTitle) return ''
  const forkMatch = sessionTitle.match(/^基于「(.+)」改编$/)
  if (forkMatch) return forkMatch[1]
  return sessionTitle
}

async function startAiSceneSession(payload = {}) {
  if (!app || aiCreateLoading.value) return
  aiCreateLoading.value = true
  try {
    const res = await request.post('/ai-scene/sessions', payload)
    const session = res.data
    aiSessionId.value = session.id
    aiSessionPublished.value = session.status === 1
    aiSessionDefaultSceneName.value = suggestPublishSceneName(session.title)
    aiCreateMode.value = true

    const detail = await request.get(`/ai-scene/sessions/${session.id}`)
    aiSessionMessages.value = detail.data?.messages ?? []

    const draftSize = detail.data?.draft?.fileSize ?? 0
    if (payload.baseSceneFileId && draftSize < 500) {
      ElMessage.error('底板场景未能正确复制到草稿，请重启后端后重试')
      exitAiCreateMode()
      return
    }

    app.stopAnimation()
    await loadAiDraft(session.id, { silent: true })
  } catch (e) {
    ElMessage.error(e.message || '创建 AI 场景会话失败')
    exitAiCreateMode()
  } finally {
    aiCreateLoading.value = false
  }
}

async function startAiCreate() {
  await startAiSceneSession({})
}

async function startAiAdapt() {
  const baseSceneFileId = currentSceneServerFileId.value
  if (!baseSceneFileId) {
    ElMessage.warning('仅支持改编来自服务器的场景')
    return
  }
  await startAiSceneSession({ baseSceneFileId })
}

async function onAiScenePublished() {
  aiSessionPublished.value = true
  await loadServerScenes()
  exitAiCreateMode()
}

async function onSceneFileSelected(e) {
  const input = /** @type {HTMLInputElement} */ (e.target)
  const file = input.files?.[0]
  input.value = ''
  if (!file || !app) return

  exitAiCreateMode()
  openSceneError.value = ''
  app.stopAnimation()
  const result = await app.loadUserScene(file)
  if (!result.ok) {
    openSceneError.value = result.error
    return
  }

  refreshSceneNav()
  currentSceneId.value = result.scene.id
  hint.value = result.scene.hint
  resetFormForScene(result.scene.id)
  syncAnimating()
}

async function loadServerScenes() {
  serverLoading.value = true
  serverError.value = ''
  try {
    const res = await request.get('/scenes')
    const list = res.data ?? []

    for (const item of list) {
      const sceneId = item.sceneId || `server-${item.id}`
      const existing = getSceneById(sceneId)
      if (existing) {
        registerScene({
          ...existing,
          serverFileId: item.id,
        })
        continue
      }

      try {
        const token = getAccessToken()
        const response = await fetch(`/api/scenes/${item.id}/content`, {
          headers: token ? {Authorization: `Bearer ${token}`} : {},
        })
        if (!response.ok) {
          console.warn(`获取场景源码失败 [${item.fileName}]: HTTP ${response.status}`)
          continue
        }
        const source = await response.text()

        const result = await loadUserSceneFromSource(source, item.fileName)
        if (result.ok) {
          registerScene({
            ...result.scene,
            serverFileId: item.id,
          })
        } else {
          console.warn(`加载场景失败 [${item.fileName}]: ${result.error}`)
        }
      } catch (e) {
        console.warn(`加载场景异常 [${item.fileName}]:`, e)
      }
    }
  } catch (e) {
    serverError.value = '获取服务器场景列表失败'
    console.warn('获取场景列表失败:', e)
  } finally {
    serverLoading.value = false
    refreshSceneNav()
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKeyDown)
  if (canvasRef.value) {
    app = initApp(canvasRef.value, {
      onSceneChange(scene) {
        refreshSceneNav()
        currentSceneId.value = scene.id
        bumpSceneReload()
        hint.value = scene.hint
        resetFormForScene(scene.id)
        syncAnimating()
      },
      onSceneRuntimeError(error, stage) {
        reportSceneErrorToAi(stage || '动画', error)
      },
    })
    app.engine.showPointerLines = showPointerLines.value
    animPollId = window.setInterval(syncAnimating, 150)
  }
  loadServerScenes()
})

onUnmounted(() => {
  window.removeEventListener('keydown', onKeyDown)
  if (animPollId != null) window.clearInterval(animPollId)
  app?.destroy()
  app = null
})
</script>

<style scoped>
.app-container {
  width: 100%;
  height: 100vh;
  display: flex;
  font-family: 'Microsoft YaHei', 'PingFang SC', sans-serif;
  background: #e8ecf0;
  overflow: hidden;
}

.sidebar {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  z-index: 20;
}

.sidebar-left {
  width: 280px;
  background: #eef1f5;
  border-right: 1px solid rgba(44, 62, 80, 0.12);
  overflow-y: auto;
}

.sidebar-right {
  width: 440px;
  background: #f8f9fb;
  border-left: 1px solid rgba(44, 62, 80, 0.12);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.sidebar-right-top {
  flex-shrink: 0;
  max-height: 48%;
  overflow-y: auto;
}

.sidebar-header {
  padding: 24px 20px 14px;
  font-size: 15px;
  font-weight: 700;
  color: rgba(44, 62, 80, 0.5);
  letter-spacing: 2px;
}

.scene-nav {
  padding: 0 12px 24px;
}

.open-scene-bar {
  padding: 0 12px 16px;
}

.ai-create-btn {
  display: block;
  width: 100%;
  margin-bottom: 8px;
  padding: 11px 14px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, #8b5cf6, #6366f1);
  text-align: center;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  cursor: pointer;
  transition: opacity 0.15s;
  box-shadow: 0 4px 14px rgba(99, 102, 241, 0.25);
}

.ai-create-btn:hover:not(:disabled) {
  opacity: 0.92;
}

.ai-create-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.ai-adapt-btn {
  display: block;
  width: 100%;
  margin-top: 8px;
  padding: 11px 14px;
  border: 1px solid rgba(139, 92, 246, 0.35);
  border-radius: 8px;
  background: rgba(139, 92, 246, 0.08);
  text-align: center;
  font-size: 14px;
  font-weight: 600;
  color: #7c3aed;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s;
}

.ai-adapt-btn:hover:not(:disabled) {
  background: rgba(139, 92, 246, 0.14);
  border-color: rgba(139, 92, 246, 0.5);
}

.ai-adapt-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.open-scene-btn {
  display: block;
  width: 100%;
  padding: 11px 14px;
  border: 1px dashed rgba(74, 144, 217, 0.45);
  border-radius: 8px;
  background: rgba(74, 144, 217, 0.06);
  text-align: center;
  font-size: 14px;
  font-weight: 600;
  color: #2563eb;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s;
}

.open-scene-btn:hover {
  background: rgba(74, 144, 217, 0.12);
  border-color: rgba(74, 144, 217, 0.65);
}

.scene-file-input {
  position: absolute;
  width: 0.1px;
  height: 0.1px;
  opacity: 0;
  overflow: hidden;
}

.open-scene-error {
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.45;
  color: #dc2626;
}

.scene-nav-empty {
  padding: 8px 12px 16px;
  font-size: 13px;
  line-height: 1.55;
  color: rgba(44, 62, 80, 0.45);
}

.scene-group + .scene-group {
  margin-top: 18px;
}

.group-label {
  padding: 6px 12px 8px;
  font-size: 13px;
  font-weight: 600;
  color: rgba(44, 62, 80, 0.4);
  letter-spacing: 0.5px;
}

.scene-btn {
  display: block;
  width: 100%;
  padding: 12px 14px;
  margin-bottom: 4px;
  border: none;
  border-radius: 8px;
  background: transparent;
  text-align: left;
  font-size: 15px;
  color: rgba(44, 62, 80, 0.8);
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.scene-btn:hover {
  background: rgba(74, 144, 217, 0.12);
  color: #2c3e50;
}

.scene-btn.active {
  background: rgba(74, 144, 217, 0.2);
  color: #2563eb;
  font-weight: 600;
}

.control-panel {
  padding: 0 20px 28px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.control-panel-empty .meta-example {
  margin: 0;
  padding: 12px;
  border-radius: 8px;
  background: rgba(44, 62, 80, 0.06);
  font-size: 12px;
  line-height: 1.5;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-word;
}

.control-panel-empty code {
  font-size: 12px;
  color: #2563eb;
}

.control-title {
  font-size: 18px;
  font-weight: 700;
  color: #2c3e50;
}

.control-desc {
  font-size: 14px;
  line-height: 1.55;
  color: rgba(44, 62, 80, 0.55);
}

.field-label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.field-label-row .field-label {
  margin-bottom: 0;
}

.gen-btn {
  flex-shrink: 0;
  padding: 6px 10px;
  border: 1px solid rgba(74, 144, 217, 0.35);
  border-radius: 6px;
  background: rgba(74, 144, 217, 0.08);
  font-size: 12px;
  font-weight: 600;
  color: #2563eb;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s;
}

.gen-btn:hover:not(:disabled) {
  background: rgba(74, 144, 217, 0.15);
  border-color: rgba(74, 144, 217, 0.5);
}

.gen-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.field-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: rgba(44, 62, 80, 0.55);
  margin-bottom: 6px;
}

.field-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.field-hint {
  font-size: 12px;
  color: rgba(44, 62, 80, 0.4);
}

.control-textarea,
.control-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid rgba(44, 62, 80, 0.15);
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  color: #2c3e50;
  background: #fff;
  transition: border-color 0.15s;
}

.control-textarea:focus,
.control-input:focus {
  outline: none;
  border-color: #4a90d9;
}

.control-textarea:disabled,
.control-input:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.control-textarea {
  resize: vertical;
  min-height: 96px;
}

.aux-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.aux-btn {
  padding: 10px 14px;
  border: 1px solid rgba(44, 62, 80, 0.15);
  border-radius: 8px;
  background: #fff;
  font-size: 14px;
  color: #2c3e50;
  cursor: pointer;
  transition: background 0.15s, border-color 0.15s;
}

.aux-btn:hover:not(:disabled) {
  background: rgba(74, 144, 217, 0.08);
  border-color: rgba(74, 144, 217, 0.35);
}

.aux-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.form-error {
  font-size: 13px;
  color: #dc2626;
  line-height: 1.4;
}

.confirm-btn {
  margin-top: 4px;
  padding: 14px 20px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(135deg, #4a90d9, #2563eb);
  font-size: 16px;
  font-weight: 600;
  color: #fff;
  cursor: pointer;
  transition: opacity 0.15s, transform 0.1s;
  box-shadow: 0 4px 14px rgba(37, 99, 235, 0.25);
}

.confirm-btn:hover:not(:disabled) {
  opacity: 0.92;
}

.confirm-btn:active:not(:disabled) {
  transform: scale(0.98);
}

.confirm-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  box-shadow: none;
}

.main-area {
  flex: 1;
  position: relative;
  min-width: 0;
}

.title-bar {
  position: absolute;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 10;
  font-size: 20px;
  font-weight: 700;
  color: rgba(44, 62, 80, 0.7);
  pointer-events: none;
  letter-spacing: 2px;
}

.physics-canvas {
  display: block;
  width: 100%;
  height: 100%;
}

.time-scale-panel {
  position: static;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(44, 62, 80, 0.1);
  box-shadow: 0 2px 12px rgba(44, 62, 80, 0.1);
  backdrop-filter: blur(8px);
}

.canvas-bottom-right {
  position: absolute;
  right: 16px;
  bottom: 16px;
  z-index: 10;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.pointer-lines-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 12px;
  border: 1px solid rgba(44, 62, 80, 0.12);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: 0 2px 10px rgba(44, 62, 80, 0.08);
  backdrop-filter: blur(8px);
  color: rgba(44, 62, 80, 0.45);
  font-size: 12px;
  cursor: pointer;
  transition: background 0.15s, color 0.15s, border-color 0.15s;
}

.pointer-lines-toggle:hover {
  background: rgba(255, 255, 255, 0.96);
  color: rgba(44, 62, 80, 0.72);
}

.pointer-lines-toggle.active {
  color: rgba(44, 62, 80, 0.72);
  border-color: rgba(74, 144, 217, 0.25);
  background: rgba(255, 255, 255, 0.94);
}

.pointer-lines-icon {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}

.time-scale-presets {
  display: flex;
  align-items: center;
  gap: 3px;
}

.time-preset-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  padding: 0;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: rgba(44, 62, 80, 0.55);
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.time-preset-btn:hover {
  background: rgba(74, 144, 217, 0.12);
  color: #2c3e50;
}

.time-preset-btn.active {
  background: rgba(74, 144, 217, 0.2);
  color: #2563eb;
}

.time-stop-btn.active {
  background: rgba(220, 38, 38, 0.12);
  color: #dc2626;
}

.time-icon {
  width: 18px;
  height: 18px;
  display: block;
}

.time-icon-speed {
  overflow: visible;
}

.time-scale-slider {
  width: 110px;
  height: 4px;
  accent-color: #4a90d9;
  cursor: pointer;
}

.time-scale-value {
  min-width: 40px;
  font-size: 13px;
  font-weight: 600;
  color: #2563eb;
  text-align: right;
  user-select: none;
}

.hint {
  position: absolute;
  bottom: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 10;
  font-size: 13px;
  color: rgba(100, 100, 100, 0.55);
  pointer-events: none;
  white-space: nowrap;
}
</style>
