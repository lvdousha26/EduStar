import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {Vector2} from '../../util/Vector2.js'
import {RigidBody} from '../rigidbody/RigidBody.js'
import {PositionSetStrategy} from '../../object/component/Transform.js'
import {Render} from '../render/Render.js'

/**
 * MouseDrag — 鼠标弹簧拖拽组件。
 *
 * 按下物体附近时"抓住"，拖动期间用弹簧力拉向鼠标位置（不直接修改坐标）。
 * 力公式：F = k · (mousePos − objectPos)
 *
 * 对应 Java: input/ + control/ → 通过事件总线解耦输入，
 * 此处简化为引擎级单例 canvas 监听，重叠时按 Render.order 取最上层。
 *
 * 挂载于 COMPONENTS 阶段。
 *
 * @example
 * obj.addComponent(new MouseDrag(800, 15))  // 刚度800，抓取半径15（物理单位）
 */
export class MouseDrag extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** @type {Set<MouseDrag>} */
  static _instances = new Set()
  /** @type {import('../../Engine.js').Engine|null} */
  static _boundEngine = null
  /** @type {MouseDrag|null} */
  static _activeDrag = null

  /** 弹簧刚度 */
  stiffness
  /** 抓取半径（物理单位） */
  grabRadius

  /** 当前是否抓住 */
  _grabbed = false
  /** 鼠标物理坐标 */
  _mouseWorld = Vector2.zero()
  /** 抓取时物体锚点相对鼠标的偏移 */
  _grabOffset = Vector2.zero()
  /** 自定义命中检测，返回 true 表示可抓取 */
  _hitTest = null

  /**
   * @param {number} [stiffness=800] - 弹簧刚度
   * @param {number} [grabRadius=3] - 抓取半径（物理单位，仅默认圆形检测时使用）
   * @param {(world: Vector2) => boolean} [hitTest] - 自定义命中区域
   */
  constructor(stiffness = 800, grabRadius = 3, hitTest = null) {
    super()
    this.stiffness = stiffness
    this.grabRadius = grabRadius
    this._hitTest = hitTest
  }

  onAttach(gameObject) {
    super.onAttach(gameObject)
    const engine = gameObject._engine
    if (!engine?.canvas) return
    MouseDrag._instances.add(this)
    MouseDrag._bindInput(engine)
  }

  onDetach() {
    if (MouseDrag._activeDrag === this) {
      this._handleUp()
      MouseDrag._activeDrag = null
    }
    MouseDrag._instances.delete(this)
    super.onDetach()
  }

  static _bindInput(engine) {
    if (MouseDrag._boundEngine === engine) return
    MouseDrag._boundEngine = engine
    const canvas = engine.canvas
    canvas.addEventListener('mousedown', MouseDrag._onDown)
    canvas.addEventListener('mousemove', MouseDrag._onMove)
    canvas.addEventListener('mouseup', MouseDrag._onUp)
  }

  static _onDown = (e) => {
    const engine = MouseDrag._boundEngine
    if (!engine) return

    const rect = engine.canvas.getBoundingClientRect()
    const sx = e.clientX - rect.left
    const sy = e.clientY - rect.top
    const world = engine.screenToWorld(sx, sy)

    let topDrag = null
    let topKey = null
    for (const drag of MouseDrag._instances) {
      if (!drag.activate || drag.gameObject?.destroyed) continue
      if (drag.gameObject?._engine !== engine) continue
      if (!drag._testHit(world)) continue
      const key = drag._renderPickKey(engine)
      if (
        !topDrag
        || key.order > topKey.order
        || (key.order === topKey.order && key.index > topKey.index)
      ) {
        topDrag = drag
        topKey = key
      }
    }

    if (topDrag) {
      MouseDrag._activeDrag = topDrag
      topDrag._grabbed = true
      topDrag._mouseWorld = world
      topDrag._grabOffset = topDrag.gameObject.transform.position.sub(world)
      e.preventDefault()
    }
  }

  static _onMove = (e) => {
    MouseDrag._activeDrag?._handleMove(e, MouseDrag._boundEngine)
  }

  static _onUp = () => {
    if (MouseDrag._activeDrag) {
      MouseDrag._activeDrag._handleUp()
      MouseDrag._activeDrag = null
    }
  }

  _testHit(world) {
    if (this._hitTest) return this._hitTest(world)
    return world.distanceBetween(this.gameObject.transform.position) <= this.grabRadius
  }

  /**
   * 渲染拾取优先级：order 越大越靠上；同 order 时 renderExecutor 中索引越大越靠上。
   * @param {import('../../Engine.js').Engine} engine
   */
  _renderPickKey(engine) {
    let order = -Infinity
    let index = -1
    const list = engine.renderExecutor.components
    for (let i = 0; i < list.length; i++) {
      const r = list[i]
      if (r.gameObject !== this.gameObject || !r.activate) continue
      if (!(r instanceof Render)) continue
      const o = r.constructor.order ?? 0
      if (o > order || (o === order && i > index)) {
        order = o
        index = i
      }
    }
    return {order, index}
  }

  _handleMove(e, engine) {
    if (!this._grabbed) return
    const rect = engine.canvas.getBoundingClientRect()
    const sx = e.clientX - rect.left
    const sy = e.clientY - rect.top
    this._mouseWorld = engine.screenToWorld(sx, sy)
  }

  _handleUp() {
    this._grabbed = false
    this._grabOffset = Vector2.zero()
  }

  update(currentTime, deltaTime) {
    if (!this._grabbed) return
    const rb = this.gameObject.getComponent(RigidBody)
    if (rb?.isKinematic) {
      this.gameObject.transform.setPosition(
        this._mouseWorld.add(this._grabOffset),
        PositionSetStrategy.CLEAN_SPEED,
      )
      return
    }
    const objPos = this.gameObject.transform.position
    const force = this._mouseWorld.sub(objPos).mul(this.stiffness)
    if (rb) rb.addForce(force)
  }
}
