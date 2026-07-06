import {GameObject} from '../physics/object/GameObject.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {PointerRender} from '../physics/component/render/PointerRender.js'
import {Link} from './link.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('../physics/object/GameObject.js').GameObject} GameObjectType */
/** @typedef {import('./link.js').Link} LinkType */

/** 与默认 Node 直径一致（radius 6 × 2） */
const DEFAULT_HEIGHT = 12
const DEFAULT_MIN_WIDTH = 20
const CHAR_WIDTH_EST = 6.5
const H_PAD = 10
/** 指针连线：淡灰虚线，与标签色分离 */
const POINTER_LINE_COLOR = '#c8ccd2'
const POINTER_LINE_DASH = [4, 4]

/**
 * 指针预制件：圆角矩形标签 + Link Hermite 曲线指向目标；空指针时在接线端显示 ∅。
 *
 * - 曲线由 `Link.hermite` 绘制（style: 'hermite'）
 * - `transform.position` 为矩形中心；曲线起点为右边缘中点
 */
export class Pointer extends GameObject {
  /** @type {string} */
  label
  /** @type {number} */
  height
  /** @type {number} */
  width
  /** @type {GameObjectType|null} */
  target = null
  /** @type {(() => GameObjectType|null)|null} */
  _targetGetter = null
  /** @type {LinkType|null} */
  _link = null

  /**
   * @param {Engine} engine
   * @param {object} [options]
   * @param {string} [options.label='p']
   * @param {Vector2} [options.position]
   * @param {number} [options.height]
   * @param {number} [options.width]
   * @param {string} [options.color]
   * @param {number} [options.mouseDragStiffness]
   * @param {GameObjectType|(() => GameObjectType|null)|null} [options.target]
   */
  constructor(engine, options = {}) {
    const {
      label = 'p',
      position = Vector2.zero(),
      height = DEFAULT_HEIGHT,
      width,
      color,
      mouseDragStiffness = 600,
      target = null,
    } = options

    super(`pointer-${label}`, {position, color: color ?? '#8b6f7b'})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.label = label
    this.height = height
    this.width = width ?? Math.max(DEFAULT_MIN_WIDTH, label.length * CHAR_WIDTH_EST + H_PAD)

    this.setTarget(target)
    this.#mountLink()

    this.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    this.addComponent(new MouseDrag(mouseDragStiffness, 0, (w) => this.containsPoint(w)))
    this.addComponent(new PointerRender())
  }

  isNull() {
    return !this.resolveTarget()
  }

  /** @returns {GameObjectType|null} */
  resolveTarget() {
    const t = this._targetGetter ? this._targetGetter() : this.target
    if (!t || t.destroyed) return null
    return t
  }

  /**
   * @param {GameObjectType|(() => GameObjectType|null)|null} targetOrGetter
   */
  setTarget(targetOrGetter) {
    if (typeof targetOrGetter === 'function') {
      this._targetGetter = targetOrGetter
      this.target = null
    } else {
      this._targetGetter = null
      this.target = targetOrGetter
    }
  }

  /** @returns {Vector2} 右边缘中点（Hermite 起点） */
  anchorPosition() {
    const p = this.transform.position
    return new Vector2(p.x + this.width / 2, p.y)
  }

  /** @param {Vector2} world */
  containsPoint(world) {
    const p = this.transform.position
    const hw = this.width / 2
    const hh = this.height / 2
    return world.x >= p.x - hw && world.x <= p.x + hw
      && world.y >= p.y - hh && world.y <= p.y + hh
  }

  onDestroy() {
    this._link?.destroy()
    this._link = null
  }

  #mountLink() {
    this._link = Link.hermite(this, () => this.resolveTarget(), {
      color: POINTER_LINE_COLOR,
      lineWidth: 1.25,
      dashed: POINTER_LINE_DASH,
      pointerLine: true,
      anchorA: () => this.anchorPosition(),
      tangentA: () => Vector2.unitX(),
    })
  }
}

/** @param {Engine} engine @param {object} [options] */
export function createPointer(engine, options) {
  return new Pointer(engine, options)
}
