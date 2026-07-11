import {Engine} from './physics/Engine.js'
import {clearCodePanel} from './codePanel/codePanelBridge.js'
import {getSceneById, registerScene} from './scenes/sceneRegistry.js'
import {loadUserSceneFromFile, loadUserSceneFromSource} from './scenes/userSceneLoader.js'

const CAMERA_SPEED = 400 // 像素/秒

function isTypingTarget(el) {
  if (!(el instanceof HTMLElement)) return false
  if (el instanceof HTMLInputElement || el instanceof HTMLTextAreaElement || el instanceof HTMLSelectElement) {
    return true
  }
  return el.isContentEditable
}

/**
 * @param {HTMLCanvasElement} canvas
 * @param {{
 *   onSceneChange?: (scene: import('./scenes/sceneRegistry.js').SceneDef) => void,
 *   onSceneRuntimeError?: (error: unknown, stage?: string) => void,
 * }} [initOptions]
 */
export function initApp(canvas, initOptions = {}) {
  const ctx = canvas.getContext('2d')

  const originX = canvas.clientWidth / 2
  const originY = canvas.clientHeight / 2

  const engine = new Engine({
    calculateFPS: 120,
    constraintIterations: 8,
    canvas,
    viewport: {originX, originY, scale: 4.5},
  })
  if (initOptions.onSceneRuntimeError) {
    engine.onSceneRuntimeError = initOptions.onSceneRuntimeError
  }

  const keys = {}
  const onKeyDown = e => {
    if (isTypingTarget(e.target)) return
    keys[e.key] = true
    if (['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'].includes(e.key)) e.preventDefault()
  }
  const onKeyUp = e => {
    if (isTypingTarget(e.target)) return
    keys[e.key] = false
  }
  const onFocusIn = e => {
    if (isTypingTarget(e.target)) {
      for (const k of Object.keys(keys)) delete keys[k]
    }
  }
  window.addEventListener('keydown', onKeyDown)
  window.addEventListener('keyup', onKeyUp)
  window.addEventListener('focusin', onFocusIn)

  let mouseSX = canvas.clientWidth / 2
  let mouseSY = canvas.clientHeight / 2
  const onMouseMove = e => {
    const r = canvas.getBoundingClientRect()
    mouseSX = e.clientX - r.left
    mouseSY = e.clientY - r.top
  }
  canvas.addEventListener('mousemove', onMouseMove)

  const onWheel = e => {
    e.preventDefault()
    const vp = engine.viewport
    const wx = (mouseSX - vp.originX) / vp.scale
    const wy = (mouseSY - vp.originY) / vp.scale
    const factor = e.deltaY > 0 ? 0.9 : 1.1
    const newScale = Math.max(0.3, Math.min(30, vp.scale * factor))
    vp.originX = mouseSX - wx * newScale
    vp.originY = mouseSY - wy * newScale
    vp.scale = newScale
  }
  canvas.addEventListener('wheel', onWheel, {passive: false})

  const resize = () => {
    const dpr = window.devicePixelRatio || 1
    canvas.width = canvas.clientWidth * dpr
    canvas.height = canvas.clientHeight * dpr
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  }
  window.addEventListener('resize', resize)
  resize()

  engine.onRender = () => {
    const dt = 1 / 60
    const vp = engine.viewport
    if (keys['ArrowLeft'] || keys['a']) vp.originX += CAMERA_SPEED * dt
    if (keys['ArrowRight'] || keys['d']) vp.originX -= CAMERA_SPEED * dt
    if (keys['ArrowUp'] || keys['w']) vp.originY += CAMERA_SPEED * dt
    if (keys['ArrowDown'] || keys['s']) vp.originY -= CAMERA_SPEED * dt

    engine.renderFrame(ctx, canvas.clientWidth, canvas.clientHeight)
  }

  /** @type {(() => void)|null} */
  let currentCleanup = null
  /** @type {string|null} */
  let currentSceneId = null

  function clearStage() {
    if (currentCleanup) {
      currentCleanup()
      currentCleanup = null
    }
    for (const obj of [...engine.objects]) {
      engine.destroyGameObject(obj)
    }
    engine._coroutineScheduler = null
  }

  /**
   * @param {string} sceneId
   * @param {{ force?: boolean }} [switchOpts]
   * @returns {import('./scenes/sceneRegistry.js').SceneDef|null}
   */
  function switchScene(sceneId, switchOpts = {}) {
    const scene = getSceneById(sceneId)
    if (!scene || (!switchOpts.force && sceneId === currentSceneId)) return scene

    clearStage()
    clearCodePanel()
    scene.create(engine)
    currentCleanup = engine[scene.cleanupKey] ?? null
    currentSceneId = sceneId
    initOptions.onSceneChange?.(scene)
    return scene
  }

  function destroy() {
    clearStage()
    engine.stop()
    window.removeEventListener('keydown', onKeyDown)
    window.removeEventListener('keyup', onKeyUp)
    window.removeEventListener('focusin', onFocusIn)
    window.removeEventListener('resize', resize)
    canvas.removeEventListener('mousemove', onMouseMove)
    canvas.removeEventListener('wheel', onWheel)
  }

  function stopAnimation() {
    engine.stopCoroutines()
    engine._sceneApi?.stop?.()
  }

  /**
   * @param {Record<string, unknown>} params
   * @returns {{ ok: true } | { ok: false, error: string }}
   */
  function runScene(params) {
    const api = engine._sceneApi
    if (!api?.run) return {ok: false, error: '当前场景不支持此操作'}
    return api.run(params)
  }

  function isAnimating() {
    return engine.isAnimating || (engine._sceneApi?.isBusy?.() ?? false)
  }

  /**
   * @param {string} source
   * @param {string} fileName
   * @param {{ sceneId?: string }} [opts]
   */
  async function loadSceneFromSource(source, fileName, opts = {}) {
    const result = await loadUserSceneFromSource(source, fileName)
    if (!result.ok) return result

    if (opts.sceneId) {
      result.scene.id = opts.sceneId
    }
    registerScene(result.scene)
    switchScene(result.scene.id, {force: true})
    return result
  }

  /**
   * @param {File} file
   * @returns {Promise<{ ok: true, scene: import('./scenes/sceneRegistry.js').SceneDef } | { ok: false, error: string }>}
   */
  async function loadUserScene(file) {
    const result = await loadUserSceneFromFile(file)
    if (!result.ok) return result

    registerScene(result.scene)
    switchScene(result.scene.id, {force: true})
    return result
  }

  engine.start()

  return {
    engine,
    switchScene,
    loadUserScene,
    loadSceneFromSource,
    getCurrentSceneId: () => currentSceneId,
    stopAnimation,
    runScene,
    isAnimating,
    destroy,
  }
}
