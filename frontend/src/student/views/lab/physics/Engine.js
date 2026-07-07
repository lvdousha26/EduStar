import {UpdateStage} from './mechanism/UpdateStage.js'
import {ComponentExecutor} from './mechanism/ComponentExecutor.js'
import {GameObject} from './object/GameObject.js'
import {Vector2} from './util/Vector2.js'
import {AnimationScheduler} from './component/scheduler/AnimationScheduler.js'
import {Constraint} from './physics/Constraint.js'
import {Link, createLink as createLinkObject} from '../prefabs/link.js'
import {renderFrame as runRenderPipeline} from '../render/RenderPipeline.js'

/**
 * Engine — 物理引擎 SDK 主类。
 *
 * 对应 Java: frame/FrameManager.java + frame/CalculateFrame.java
 */
export class Engine {
  objects = []

  cleanExecutor      = new ComponentExecutor()
  eventExecutor      = new ComponentExecutor()
  componentExecutor  = new ComponentExecutor()
  physicsExecutor    = new ComponentExecutor()
  updateExecutor     = new ComponentExecutor()
  collisionExecutor  = new ComponentExecutor()
  constraintExecutor = new ComponentExecutor()
  renderExecutor     = new ComponentExecutor()

  calculateFPS
  constraintIterations
  canvas
  onRender = null
  /** 模拟时间倍率（1 = 正常，0 = 暂停，2 = 二倍速） */
  timeScale = 1
  /** 是否绘制 Pointer 预制件的 Hermite 连线 */
  showPointerLines = true

  /** 视口配置：物理坐标 → 屏幕像素 */
  viewport = { originX: 0, originY: 0, scale: 1 }
  /** @type {import('./component/scheduler/AnimationScheduler.js').AnimationScheduler|null} */
  _coroutineScheduler = null

  /** @type {((error: unknown, stage?: string) => void)|null} */
  onSceneRuntimeError = null

  _pendingRegister = []
  _pendingUnregister = []
  _lastTime = 0
  _accumulator = 0
  _running = false
  _rafId = null

  constructor(options = {}) {
    this.calculateFPS = options.calculateFPS || 120
    this.constraintIterations = options.constraintIterations || 8
    this.canvas = options.canvas || null
    this.timeScale = options.timeScale ?? 1
    if (options.viewport) {
      this.viewport = { ...this.viewport, ...options.viewport }
    }
  }

  /** 屏幕像素 → 物理坐标 */
  screenToWorld(screenX, screenY) {
    return new Vector2(
      (screenX - this.viewport.originX) / this.viewport.scale,
      (screenY - this.viewport.originY) / this.viewport.scale
    )
  }

  /** 物理坐标 → 屏幕像素 */
  worldToScreen(worldX, worldY) {
    return {
      x: this.viewport.originX + worldX * this.viewport.scale,
      y: this.viewport.originY + worldY * this.viewport.scale
    }
  }

  // ===== GameObject 工厂 =====

  createGameObject(name, options = {}) {
    const obj = new GameObject(name, options)
    obj._engine = this
    this.objects.push(obj)
    this.updateExecutor.register(obj.transform)
    return obj
  }

  destroyGameObject(obj) {
    if (!obj || obj.destroyed) return
    const idx = this.objects.indexOf(obj)
    if (idx === -1) return

    obj.onDestroy()

    obj.destroyed = true
    for (const c of [...obj.getAllComponents()]) {
      this._unregisterComponent(c)
      c.onDetach()
    }
    obj._components = []
    this.updateExecutor.unregister(obj.transform)
    this.objects.splice(idx, 1)
  }
  // ===== 协程 =====

  /**
   * 启动一个动画协程（generator）。
   *
   * generator 内可以 yield Promise（如 animSlingTo 返回的 promise）来等待动画完成，
   * 也可以 yield 数字等待指定秒数，或 yield（无值）等待一帧。
   *
   * @example
   * engine.startCoroutine(function* () {
   *     yield animSlingTo(parent, child, { angle: 120, distance: 40 })
   *     parent.leftChild = child     // 继续执行
   * }())
   *
   * @param {Generator} generator
   */
  startCoroutine(generator) {
    if (!this._coroutineScheduler) {
      this._coroutineScheduler = new AnimationScheduler()
      const host = this.createGameObject('__coroutine_host', { position: new Vector2(0, 0) })
      host.addComponent(this._coroutineScheduler)
    }
    this._coroutineScheduler.start(generator)
  }

  /** 终止所有动画协程 */
  stopCoroutines() {
    this._coroutineScheduler?.stopAll()
  }

  /** 是否有动画协程在运行 */
  get isAnimating() {
    return (this._coroutineScheduler?.count ?? 0) > 0
  }

  // ===== Link 工厂 =====

  /**
   * @param {import('./object/GameObject.js').GameObject} endpointA
   * @param {import('./object/GameObject.js').GameObject|function(): import('./object/GameObject.js').GameObject|null} endpointBOrGetter
   * @param {import('../prefabs/link.js').LinkConnectOptions & object | 'spring'|'polar'|'distance'} kindOrOptions
   * @param {object} [legacyOptions]
   * @returns {Link}
   */
  createLink(endpointA, endpointBOrGetter, kindOrOptions, legacyOptions) {
    return createLinkObject(this, endpointA, endpointBOrGetter, kindOrOptions, legacyOptions)
  }

  /** @param {Link} link */
  destroyLink(link) {
    link.destroy()
  }

  // ===== 约束工厂 =====

  createDistanceConstraint(objA, objB, distance) {
    return Link.distance(objA, objB, {distance})
  }

  // ===== 组件注册（内部） =====

  _registerComponent(component)   { this._pendingRegister.push(component) }
  _unregisterComponent(component) { this._pendingUnregister.push(component) }

  _flushPending() {
    for (const c of this._pendingUnregister) this._getExecutorFor(c).unregister(c)
    this._pendingUnregister = []
    for (const c of this._pendingRegister) this._getExecutorFor(c).register(c)
    this._pendingRegister = []
  }

  _getExecutorFor(component) {
    const stage = /** @type {typeof import('./object/Component.js').Component} */ (component.constructor).updateStage
    switch (stage) {
      case UpdateStage.CLEAN:      return this.cleanExecutor
      case UpdateStage.EVENT:      return this.eventExecutor
      case UpdateStage.COMPONENTS: return this.componentExecutor
      case UpdateStage.PHYSICS:    return this.physicsExecutor
      case UpdateStage.UPDATE:     return this.updateExecutor
      case UpdateStage.COLLISION:  return this.collisionExecutor
      case UpdateStage.CONSTRAINT: return this.constraintExecutor
      case UpdateStage.RENDER:     return this.renderExecutor
      default:                     return this.componentExecutor
    }
  }

  // ===== 主循环 =====

  start() {
    if (this._running) return
    this._running = true
    this._lastTime = performance.now() / 1000
    this._accumulator = 0
    this._loop(this._lastTime)
  }

  stop() {
    this._running = false
    if (this._rafId) { cancelAnimationFrame(this._rafId); this._rafId = null }
  }

  _loop(nowSeconds) {
    if (!this._running) return
    const frameDelta = 1.0 / this.calculateFPS
    let dt = nowSeconds - this._lastTime
    this._lastTime = nowSeconds
    if (dt > 0.25) dt = 0.25
    this._accumulator += dt * this.timeScale
    let substeps = 0
    const maxSubsteps = 12
    while (this._accumulator >= frameDelta && substeps < maxSubsteps) {
      this._fixedUpdate(frameDelta)
      this._accumulator -= frameDelta
      substeps++
    }
    if (substeps >= maxSubsteps) this._accumulator = 0
    if (this.onRender) this.onRender()
    this._rafId = requestAnimationFrame((t) => this._loop(t / 1000))
  }

  /** 绘制一帧（背景 + 全部 Render 组件） */
  renderFrame(ctx, width, height) {
    runRenderPipeline(this, ctx, width, height)
  }

  _fixedUpdate(dt) {
    this.cleanExecutor.clean()
    this._flushPending()
    this.eventExecutor.update(0, dt)
    this.componentExecutor.update(0, dt)
    this.physicsExecutor.update(0, dt)
    this.updateExecutor.update(0, dt)
    for (let i = 0; i < this.constraintIterations; i++) {
      this.collisionExecutor.update(0, dt)
      this.constraintExecutor.update(0, dt)
    }
    for (const c of this.constraintExecutor.components) {
      if (c instanceof Constraint) c.finalize(0, dt)
    }
  }
}
