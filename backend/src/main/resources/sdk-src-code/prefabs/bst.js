import {GameObject} from '../physics/object/GameObject.js'
import {Component} from '../physics/object/Component.js'
import {UpdateStage} from '../physics/mechanism/UpdateStage.js'
import {PositionSetStrategy} from '../physics/object/component/Transform.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {Link} from './link.js'
import {animSlingToPoint, attachZeroSpring} from './arrayList.js'
import {animOneWaySlingToPoint} from '../physics/function/polarLink.js'
import {
  createHeapSlot,
  heapSlotPosition,
  heapChildIndex,
} from './heap.js'
import {HeapRender} from '../physics/component/render/HeapRender.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('./node.js').Node} Node */
/** @typedef {import('./heap.js').HeapLayout} BstLayout */

const DEFAULT_WIDTH = 220
const DEFAULT_LEVEL_HEIGHT = 48
const DEFAULT_SPREAD = 42

/** @typedef {{ node: Node, slot: import('../physics/object/GameObject.js').GameObject, heapIndex: number, anchorLink?: Link, left?: BstEntry, right?: BstEntry }} BstEntry */

class BstSlotSync extends Component {
  static updateStage = UpdateStage.COMPONENTS

  update() {
    /** @type {BstTree} */
    const bst = this.gameObject
    bst.syncSlotPositions()
  }
}

/**
 * 二叉排序树预制件：稀疏层序下标 + heapSlotPosition 网格布局。
 *
 * 下探/落槽与 Heap 共用同一套槽位坐标；柔性约束目标角由父→子真实连线计算。
 */
export class BstTree extends GameObject {
  /** @type {BstEntry|null} */
  root = null
  /** @type {Link|null} */
  _descentGuide = null
  /** @type {BstLayout} */
  layout
  /** @type {string} */
  label
  /** @type {number} */
  maxHeapIndex
  /** @type {Map<number, BstEntry>} */
  _entries = new Map()
  /** @type {Link[]} */
  _renderEdges = []

  /**
   * @param {Engine} engine
   * @param {object} [options]
   * @param {Vector2} [options.position]
   * @param {number} [options.width]
   * @param {number} [options.levelHeight]
   * @param {number} [options.spread]
   * @param {string} [options.label]
   * @param {number} [options.mouseDragStiffness]
   * @param {number} [options.maxHeapIndex]
   */
  constructor(engine, options = {}) {
    const {
      position = Vector2.zero(),
      width = DEFAULT_WIDTH,
      levelHeight = DEFAULT_LEVEL_HEIGHT,
      spread = DEFAULT_SPREAD,
      label = 'BST',
      mouseDragStiffness = 600,
      maxHeapIndex = (1 << 14) - 1,
    } = options

    super('bst-tree', {position, color: '#888888'})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.label = label
    this.maxHeapIndex = maxHeapIndex
    this.layout = {origin: position.copy(), width, levelHeight, spread}

    this.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    this.addComponent(new MouseDrag(mouseDragStiffness, 0, (w) => this.containsPoint(w)))
    this.addComponent(new BstSlotSync())
    this.addComponent(new HeapRender())
  }

  get slots() {
    if (this._entries.size === 0) return []
    const maxIdx = Math.max(...this._entries.keys())
    const arr = new Array(maxIdx + 1).fill(null)
    for (const [i, entry] of this._entries) arr[i] = entry.slot
    return arr
  }

  get items() {
    if (this._entries.size === 0) return []
    const maxIdx = Math.max(...this._entries.keys())
    const arr = new Array(maxIdx + 1).fill(null)
    for (const [i, entry] of this._entries) arr[i] = entry.node
    return arr
  }

  size() {
    return this._entries.size
  }

  get capacity() {
    if (this._entries.size === 0) return 0
    return Math.max(...this._entries.keys()) + 1
  }

  syncSlotPositions() {
    const origin = this.transform.position
    this.layout.origin = origin.copy()
    for (const entry of this._entries.values()) {
      const pos = heapSlotPosition(entry.heapIndex, this.layout)
      entry.slot.transform.setPosition(pos, PositionSetStrategy.CLEAN_SPEED)
      if (entry.anchorLink && entry.node) {
        entry.node.transform.setPosition(pos.copy(), PositionSetStrategy.CLEAN_SPEED)
      }
    }
  }

  setDescentGuide(parentSlot, item) {
    this.clearDescentGuide()
    this._descentGuide = Link.reference(parentSlot, item, {style: 'guide'})
  }

  clearDescentGuide() {
    if (this._descentGuide) {
      this._descentGuide.destroy()
      this._descentGuide = null
    }
  }

  containsPoint(world) {
    if (this._entries.size === 0) {
      const o = this.layout.origin
      const pad = this.layout.width * 0.3
      return world.x >= o.x - pad && world.x <= o.x + pad
        && world.y >= o.y - pad && world.y <= o.y + pad * 2
    }
    const padX = this.layout.width * 0.55
    const padY = this.layout.levelHeight * 0.6
    let minX = Infinity
    let minY = Infinity
    let maxX = -Infinity
    let maxY = -Infinity
    for (const entry of this._entries.values()) {
      const p = entry.slot.transform.position
      minX = Math.min(minX, p.x)
      minY = Math.min(minY, p.y)
      maxX = Math.max(maxX, p.x)
      maxY = Math.max(maxY, p.y)
    }
    return world.x >= minX - padX && world.x <= maxX + padX
      && world.y >= minY - padY && world.y <= maxY + padY
  }

  /**
   * @param {number} value
   * @returns {{ isRoot: true, targetIndex: 0 } | { isRoot: false, overflow?: true, path: { from: BstEntry, fromIndex: number, side: 'left'|'right' }[], parent: BstEntry, parentIndex: number, side: 'left'|'right', targetIndex: number }}
   */
  planInsert(value) {
    if (!this.root) return {isRoot: true, targetIndex: 0}

    /** @type {{ from: BstEntry, fromIndex: number, side: 'left'|'right' }[]} */
    const path = []
    let idx = 0
    let current = this.root

    while (true) {
      const goLeft = value < current.node.value
      const side = goLeft ? 'left' : 'right'
      const nextIdx = heapChildIndex(idx, side)
      if (nextIdx > this.maxHeapIndex) {
        return {isRoot: false, overflow: true, path, parent: current, parentIndex: idx, side, targetIndex: nextIdx}
      }

      const next = goLeft ? current.left : current.right
      if (!next) {
        return {isRoot: false, path, parent: current, parentIndex: idx, side, targetIndex: nextIdx}
      }
      path.push({from: current, fromIndex: idx, side})
      idx = nextIdx
      current = next
    }
  }

  /**
   * 沿父→子真实槽位甩动（目标角/距离由 heapSlotPosition 决定）。
   * @param {BstEntry} fromEntry
   * @param {Node} item
   * @param {'left'|'right'} side
   */
  animDescendStep(fromEntry, item, side, options = {}) {
    const childIndex = heapChildIndex(fromEntry.heapIndex, side)
    const targetPos = heapSlotPosition(childIndex, this.layout)
    const {showGuide: _ignored, ...rest} = options
    return animOneWaySlingToPoint(fromEntry.slot, item, targetPos, {
      showGuide: false,
      ...rest,
    })
  }

  animMountRoot(item, mountOpts = {}) {
    return this.#mountAtIndex(0, item, null, null, mountOpts)
  }

  animMountChild(parentEntry, side, heapIndex, item, mountOpts = {}) {
    return this.#mountAtIndex(heapIndex, item, parentEntry, side, mountOpts)
  }

  async #mountAtIndex(heapIndex, item, parentEntry, side, options = {}) {
    const {
      sling = heapIndex > 0,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
      maxForce,
    } = options

    const slotPos = heapSlotPosition(heapIndex, this.layout)
    const slot = createHeapSlot(this._engine, `bst-slot-${item.index}`, slotPos)

    if (parentEntry) this.setDescentGuide(parentEntry.slot, item)

    if (sling) {
      await animSlingToPoint(slot, item, {
        stiffness: slingStiffness,
        damping,
        softZone,
        maxForce,
        render: false,
        snapOnArrive: false,
        minSlingDistance: 0.8,
      })
    } else {
      item.transform.setPosition(slotPos.copy(), PositionSetStrategy.CLEAN_SPEED)
    }

    const anchorLink = attachZeroSpring(slot, item, {stiffness: linkStiffness, damping, softZone, maxForce})
    this.clearDescentGuide()

    if (parentEntry) {
      this._renderEdges.push(Link.reference(parentEntry.slot, slot, {style: 'tree-edge'}))
    }

    const entry = {node: item, slot, heapIndex, anchorLink}
    this._entries.set(heapIndex, entry)

    if (heapIndex === 0) {
      this.root = entry
    } else if (parentEntry && side) {
      if (side === 'left') {
        parentEntry.left = entry
        parentEntry.node.leftChild = item
      } else {
        parentEntry.right = entry
        parentEntry.node.rightChild = item
      }
    }
  }

  animDescendAndMount(value, item, descendOpts = {}, mountOpts = {}) {
    const plan = this.planInsert(value)
    if (plan.isRoot) {
      return this.animMountRoot(item, {sling: false, ...mountOpts})
    }
    if (plan.overflow) return Promise.reject(new Error('BST overflow'))
    return this.#runDescentPath(plan, item, descendOpts, mountOpts)
  }

  async #runDescentPath(plan, item, descendOpts, mountOpts) {
    for (const step of plan.path) {
      this.setDescentGuide(step.from.slot, item)
      await this.animDescendStep(step.from, item, step.side, descendOpts)
    }
    this.setDescentGuide(plan.parent.slot, item)
    await this.#mountAtIndex(plan.targetIndex, item, plan.parent, plan.side, mountOpts)
  }

  onDestroy() {
    this.clearDescentGuide()
    for (const edge of this._renderEdges) edge?.destroy()
    for (const entry of this._entries.values()) {
      entry.anchorLink?.destroy()
      entry.slot?.destroy()
      entry.node?.destroy()
    }
    this._entries.clear()
    this._renderEdges = []
    this.root = null
  }
}

/** @param {Engine} engine @param {object} options */
export function createBstTree(engine, options) {
  return new BstTree(engine, options)
}
