import {GameObject} from '../physics/object/GameObject.js'
import {Component} from '../physics/object/Component.js'
import {UpdateStage} from '../physics/mechanism/UpdateStage.js'
import {PositionSetStrategy} from '../physics/object/component/Transform.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {RoundCollider} from '../physics/component/collider/RoundCollider.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {Link} from './link.js'
import {animSlingToPoint, attachZeroSpring} from './arrayList.js'
import {animOneWaySlingToPoint} from '../physics/function/polarLink.js'
import {HeapRender} from '../physics/component/render/HeapRender.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('./node.js').Node} Node */

const DEFAULT_SLOT_RADIUS = 3
const DEFAULT_WIDTH = 220
const DEFAULT_LEVEL_HEIGHT = 48
const DEFAULT_SPREAD = 42

/** @typedef {{ origin: Vector2, width: number, levelHeight: number, spread?: number }} HeapLayout */

/** 层序下标 i 所在层深（根为 0） */
export function heapIndexDepth(i) {
  return Math.floor(Math.log2(i + 1))
}

/** 层序下标的父下标 */
export function heapParentIndex(i) {
  return Math.floor((i - 1) / 2)
}

/** 左/右子层序下标 */
export function heapChildIndex(parentIndex, side) {
  return side === 'left' ? 2 * parentIndex + 1 : 2 * parentIndex + 2
}

/** 层序下标 → 世界坐标（完全二叉树布局：同层等分宽度） */
export function heapSlotPosition(i, layout) {
  const {origin, width, levelHeight} = layout
  const depth = heapIndexDepth(i)
  const firstAtDepth = (1 << depth) - 1
  const posInLevel = i - firstAtDepth
  const nodesAtLevel = 1 << depth
  const x = origin.x + ((2 * posInLevel + 1) / (2 * nodesAtLevel)) * width - width / 2
  const y = origin.y + depth * levelHeight
  return new Vector2(x, y)
}

/** 创建 kinematic 吸附点 */
export function createHeapSlot(engine, name, position, slotRadius = DEFAULT_SLOT_RADIUS) {
  const slot = engine.createGameObject(name, {position, color: '#cccccc'})
  slot.addComponent(new RoundCollider(slotRadius))
  slot.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
  return slot
}

/** 拖拽 Heap 时同步各吸附点世界坐标 */
class HeapSlotSync extends Component {
  static updateStage = UpdateStage.COMPONENTS

  update() {
    /** @type {Heap} */
    const heap = this.gameObject
    heap.syncSlotPositions()
  }
}

/**
 * 完全二叉堆预制件：层序槽位 + 零长弹簧定位 + 纯渲染父子边。
 */
export class Heap extends GameObject {
  /** @type {import('../physics/object/GameObject.js').GameObject[]} */
  slots
  /** @type {(Node|null)[]} */
  items
  /** @type {(Link|null)[]} */
  anchorLinks
  /** @type {(Link|null)[]} */
  renderEdges
  /** @type {Link|null} */
  _descentGuide = null
  /** @type {number} */
  capacity
  /** @type {HeapLayout} */
  layout
  /** @type {string} */
  label

  /**
   * @param {Engine} engine
   * @param {object} options
   * @param {number} options.capacity
   * @param {Vector2} [options.position]
   * @param {number} [options.width]
   * @param {number} [options.levelHeight]
   * @param {number} [options.spread]
   * @param {string} [options.label]
   * @param {number} [options.mouseDragStiffness]
   */
  constructor(engine, options = {}) {
    const {
      capacity,
      position = Vector2.zero(),
      width = DEFAULT_WIDTH,
      levelHeight = DEFAULT_LEVEL_HEIGHT,
      spread = DEFAULT_SPREAD,
      label = 'Heap',
      mouseDragStiffness = 600,
    } = options

    if (!capacity || capacity < 1) {
      throw new Error('Heap: capacity 须 >= 1')
    }

    super('heap', {position, color: '#888888'})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.capacity = capacity
    this.label = label
    this.layout = {origin: position.copy(), width, levelHeight, spread}

    this.slots = []
    this.items = new Array(capacity).fill(null)
    this.anchorLinks = new Array(capacity).fill(null)
    this.renderEdges = new Array(capacity).fill(null)

    for (let i = 0; i < capacity; i++) {
      this.slots.push(createHeapSlot(engine, `heap-slot-${i}`, heapSlotPosition(i, this.layout)))
    }

    this.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    this.addComponent(new MouseDrag(mouseDragStiffness, 0, (w) => this.containsPoint(w)))
    this.addComponent(new HeapSlotSync())
    this.addComponent(new HeapRender())
  }

  syncSlotPositions() {
    const origin = this.transform.position
    this.layout.origin = origin.copy()
    for (let i = 0; i < this.capacity; i++) {
      const pos = heapSlotPosition(i, this.layout)
      this.slots[i].transform.setPosition(pos, PositionSetStrategy.CLEAN_SPEED)
      const item = this.items[i]
      if (item && this.anchorLinks[i]) {
        item.transform.setPosition(pos.copy(), PositionSetStrategy.CLEAN_SPEED)
      }
    }
  }

  containsPoint(world) {
    const padX = this.layout.width * 0.55
    const padY = this.layout.levelHeight * 0.6
    let minX = Infinity
    let minY = Infinity
    let maxX = -Infinity
    let maxY = -Infinity
    for (const slot of this.slots) {
      const p = slot.transform.position
      minX = Math.min(minX, p.x)
      minY = Math.min(minY, p.y)
      maxX = Math.max(maxX, p.x)
      maxY = Math.max(maxY, p.y)
    }
    return world.x >= minX - padX && world.x <= maxX + padX
      && world.y >= minY - padY && world.y <= maxY + padY
  }

  size() {
    return this.items.filter(x => x != null).length
  }

  get(index) {
    return this.items[index] ?? null
  }

  parentIndex(i) {
    return heapParentIndex(i)
  }

  setDescentGuide(parentAnchor, item) {
    this.clearDescentGuide()
    this._descentGuide = Link.reference(parentAnchor, item, {style: 'guide'})
    return this._descentGuide
  }

  clearDescentGuide() {
    if (this._descentGuide) {
      this._descentGuide.destroy()
      this._descentGuide = null
    }
  }

  animSetAt(index, item, options) {
    return this.#mountAt(index, item, options)
  }

  animSwap(i, j, options = {}) {
    return this.#swapAt(i, j, options)
  }

  async #swapAt(i, j, options = {}) {
    if (i === j) return

    const itemI = this.items[i]
    const itemJ = this.items[j]

    this.#detachAt(i)
    this.#detachAt(j)

    const swapOpts = {...options, skipRenderEdge: true, clearGuide: false}
    const tasks = []
    if (itemJ != null) tasks.push(this.#mountAt(i, itemJ, swapOpts))
    if (itemI != null) tasks.push(this.#mountAt(j, itemI, swapOpts))
    await Promise.all(tasks)
  }

  animDescendAndMount(index, item, descendOpts = {}, mountOpts = {}) {
    if (index === 0) {
      return this.#mountAt(0, item, {sling: false, ...mountOpts})
    }

    const path = []
    let i = index
    while (i > 0) {
      const p = heapParentIndex(i)
      path.push({parent: p, side: i % 2 === 1 ? 'left' : 'right'})
      i = p
    }
    path.reverse()

    return this.#runDescendPath(path, index, item, descendOpts, mountOpts)
  }

  async #runDescendPath(path, index, item, descendOpts, mountOpts) {
    for (const step of path) {
      this.setDescentGuide(this.slots[step.parent], item)
      await this.animDescendStep(step.parent, item, step.side, descendOpts)
    }
    this.setDescentGuide(this.slots[this.parentIndex(index)], item)
    return this.#mountAt(index, item, mountOpts)
  }

  /** 沿父→子真实槽位甩动（目标角/距离由 heapSlotPosition 决定） */
  animDescendStep(fromIndex, item, side, options = {}) {
    const childIndex = heapChildIndex(fromIndex, side)
    const targetPos = heapSlotPosition(childIndex, this.layout)
    const {showGuide: _ignored, ...rest} = options
    return animOneWaySlingToPoint(this.slots[fromIndex], item, targetPos, {
      showGuide: false,
      ...rest,
    })
  }

  addRenderEdge(childIndex) {
    if (childIndex <= 0) return null
    const parentIndex = this.parentIndex(childIndex)
    if (this.renderEdges[childIndex]) {
      this.renderEdges[childIndex].destroy()
    }
    const edge = Link.reference(this.slots[parentIndex], this.slots[childIndex], {style: 'tree-edge'})
    this.renderEdges[childIndex] = edge
    return edge
  }

  removeRenderEdge(childIndex) {
    if (this.renderEdges[childIndex]) {
      this.renderEdges[childIndex].destroy()
      this.renderEdges[childIndex] = null
    }
  }

  onDestroy() {
    this.clearDescentGuide()
    for (const link of this.anchorLinks) link?.destroy()
    for (const edge of this.renderEdges) edge?.destroy()
    for (const item of this.items) item?.destroy()
    for (const slot of this.slots) slot?.destroy()
    this.anchorLinks.fill(null)
    this.renderEdges.fill(null)
    this.items.fill(null)
    this.slots.length = 0
  }

  #detachAt(index) {
    if (index < 0 || index >= this.capacity) return
    if (this.anchorLinks[index]) {
      this.anchorLinks[index].destroy()
      this.anchorLinks[index] = null
    }
    this.items[index] = null
  }

  #findItemIndex(item) {
    return this.items.indexOf(item)
  }

  async #mountAt(index, item, options) {
    const {
      sling = true,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
      maxForce,
      skipRenderEdge = false,
      clearGuide = true,
    } = options ?? {}

    const prev = this.#findItemIndex(item)
    if (prev !== -1 && prev !== index) this.#detachAt(prev)
    this.#detachAt(index)

    if (sling) {
      await animSlingToPoint(this.slots[index], item, {
        stiffness: slingStiffness,
        damping,
        softZone,
        maxForce,
        render: false,
        snapOnArrive: false,
        minSlingDistance: 0.8,
      })
    } else {
      item.transform.setPosition(
        this.slots[index].transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }

    this.items[index] = item
    if (typeof item.setIndex === 'function') item.setIndex(index)

    this.anchorLinks[index] = attachZeroSpring(this.slots[index], item, {
      stiffness: linkStiffness,
      damping,
      softZone,
      maxForce,
    })

    if (index > 0 && !skipRenderEdge) this.addRenderEdge(index)
    if (clearGuide) this.clearDescentGuide()
    return this.anchorLinks[index]
  }
}

/** @param {Engine} engine @param {object} options */
export function createHeap(engine, options) {
  return new Heap(engine, options)
}
