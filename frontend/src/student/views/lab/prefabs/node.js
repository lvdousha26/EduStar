import {GameObject} from '../physics/object/GameObject.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {RoundCollider} from '../physics/component/collider/RoundCollider.js'
import {DragForce} from '../physics/component/force/DragForce.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {NodeValue} from '../physics/component/data/NodeValue.js'
import {NodeRender} from '../physics/component/render/NodeRender.js'
import {animSlingTo, attachPolarLink} from '../physics/function/polarLink.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('./link.js').Link} PolarSpringLink */

const DEFAULT_RADIUS = 6
const DEFAULT_MASS = 5
const DEFAULT_MOUSE_DRAG_STIFFNESS = 600
const DEFAULT_HEAP_SPREAD = 45
const DEFAULT_HEAP_DISTANCE = 50

/** 算法演示默认节点色（与数值无关，避免大数偏色干扰比较/交换等高亮） */
export const DEFAULT_NODE_COLOR = '#4A90D9'

/** 值映射到 HSL 色相（小=暖，大=冷）；仅在有意的可视化场景手动传入 Node.color 时使用 */
export function hslForValue(v) {
  const h = ((1000 - v) / 1000) * 240
  return `hsl(${h}, 65%, 55%)`
}

export function heapAngle(side, spread = DEFAULT_HEAP_SPREAD) {
  return side === 'left' ? 90 + spread : 90 - spread
}

/** 堆树左/右子节点的目标槽位世界坐标（与 animMount*Child 一致） */
export function heapChildSlotPosition(parentPos, side, spread = DEFAULT_HEAP_SPREAD, distance = DEFAULT_HEAP_DISTANCE) {
  const rad = heapAngle(side, spread) * Math.PI / 180
  return new Vector2(
    parentPos.x + distance * Math.cos(rad),
    parentPos.y + distance * Math.sin(rad),
  )
}

/**
 * 圆形数值节点（GameObject）：自带数值、碰撞、刚体、拖拽与渲染。
 *
 * 堆场景可挂载 leftChild / rightChild，并用 anim* 方法完成插入动画。
 * 以 `anim` 前缀的方法返回 Promise，需在协程中 yield。
 */
export class Node extends GameObject {
  /** @type {number} */
  value
  /** @type {number} */
  index
  /** @type {Node|null} */
  leftChild = null
  /** @type {Node|null} */
  rightChild = null
  /** @type {Link|null} */
  leftLink = null
  /** @type {Link|null} */
  rightLink = null

  /**
   * @param {Engine} engine
   * @param {object} options
   * @param {number} options.value
   * @param {number} options.index
   * @param {boolean} [options.isKinematic=false]
   * @param {Vector2} [options.position]
   * @param {number} [options.radius]
   * @param {number} [options.mass]
   * @param {number} [options.mouseDragStiffness]
   * @param {number} [options.dragCoefficient=2]
   */
  constructor(engine, options) {
    const {
      value,
      index,
      isKinematic = false,
      position = Vector2.zero(),
      radius = DEFAULT_RADIUS,
      mass = DEFAULT_MASS,
      mouseDragStiffness = DEFAULT_MOUSE_DRAG_STIFFNESS,
      dragCoefficient = 2,
    } = options

    super(`node-${index}`, {position, color: options.color ?? DEFAULT_NODE_COLOR})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.value = value
    this.index = index

    this.addComponent(new NodeValue(value, index))
    this.addComponent(new RoundCollider(radius))
    this.addComponent(new RigidBody({mass, gravity: false, isKinematic}))
    if (!isKinematic) this.addComponent(new DragForce(dragCoefficient))
    this.addComponent(new MouseDrag(mouseDragStiffness, 6))
    this.addComponent(new NodeRender())
  }

  onDestroy() {
    this.leftLink?.destroy()
    this.rightLink?.destroy()
    this.leftLink = null
    this.rightLink = null
  }

  setValue(value) {
    this.value = value
    const nv = this.getComponent(NodeValue)
    if (nv) nv.value = value
  }

  setIndex(index) {
    this.index = index
    const nv = this.getComponent(NodeValue)
    if (nv) nv.index = index
  }

  /** 沿左/右子方向甩动（下探动画，不写入拓扑） */
  animSlingToChild(child, side, options = {}) {
    const {spread = DEFAULT_HEAP_SPREAD, distance = DEFAULT_HEAP_DISTANCE, ...rest} = options
    return animSlingTo(this, child, {
      angle: heapAngle(side, spread),
      distance,
      ...rest,
    })
  }

  /** child 成为本节点的左孩子：甩动 → 写入拓扑 → 挂永久极坐标链接 */
  animMountLeftChild(child, options) {
    return this.#mountHeapChild(child, 'left', options)
  }

  /** child 成为本节点的右孩子 */
  animMountRightChild(child, options) {
    return this.#mountHeapChild(child, 'right', options)
  }

  /**
   * @param {'left'|'right'} side
   * @returns {Promise<PolarSpringLink>}
   */
  async #mountHeapChild(child, side, options = {}) {
    const {
      spread = DEFAULT_HEAP_SPREAD,
      distance = DEFAULT_HEAP_DISTANCE,
      sling = true,
      slingStiffness = 400,
      linkStiffness = 200,
      angleStiffness,
      distanceStiffness,
      angleThreshold = 50,
      angleDamping = 8,
      distanceDamping = 8,
      angleSoftZone = 0,
      distanceSoftZone = 0,
      maxForce,
    } = options

    const angle = heapAngle(side, spread)
    const childKey = side === 'left' ? 'leftChild' : 'rightChild'
    const linkKey = side === 'left' ? 'leftLink' : 'rightLink'

    if (this[linkKey]) {
      this[linkKey].destroy()
      this[linkKey] = null
    }

    if (sling) {
      await animSlingTo(this, child, {
        angle,
        distance,
        stiffness: slingStiffness,
        angleStiffness,
        distanceStiffness,
        angleThreshold,
        angleDamping,
        distanceDamping,
        angleSoftZone,
        distanceSoftZone,
        maxForce,
      })
    }

    this[childKey] = child

    this[linkKey] = attachPolarLink(this, child, {
      angle,
      restLength: distance,
      stiffness: linkStiffness,
      angleStiffness,
      distanceStiffness,
      angleDamping,
      distanceDamping,
      angleSoftZone,
      distanceSoftZone,
      maxForce,
    })
    return this[linkKey]
  }
}

/** 工厂函数，等价于 `new Node(engine, options)` */
export function createNode(engine, options) {
  return new Node(engine, options)
}
