import {GameObject} from '../physics/object/GameObject.js'
import {Component} from '../physics/object/Component.js'
import {UpdateStage} from '../physics/mechanism/UpdateStage.js'
import {PositionSetStrategy} from '../physics/object/component/Transform.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {RoundCollider} from '../physics/component/collider/RoundCollider.js'
import {Link} from './link.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {LinkedListRender} from '../physics/component/render/LinkedListRender.js'
import {animSlingToPoint, attachZeroSpring} from './arrayList.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('../physics/object/GameObject.js').GameObject} GameObjectType */

const DEFAULT_SPACING = 40
const DEFAULT_SLOT_RADIUS = 3
const DEFAULT_CELL_RATIO = 0.88
const DEFAULT_MAX_SIZE = 32

/** @enum {string} */
export const LinkedListOrientation = {
  HORIZONTAL: 'horizontal',
  VERTICAL: 'vertical',
}

function slotOffset(index, spacing, orientation) {
  if (orientation === LinkedListOrientation.VERTICAL) {
    return new Vector2(0, index * spacing)
  }
  return new Vector2(index * spacing, 0)
}

/** 拖拽 LinkedList 时同步各吸附点世界坐标 */
class LinkedListSlotSync extends Component {
  static updateStage = UpdateStage.COMPONENTS

  update() {
    /** @type {LinkedList} */
    const list = this.gameObject
    list.syncSlotPositions()
  }
}

/**
 * 链表预制件（GameObject）：底层为紧凑数组 + 吸附点，API 与 ArrayList 类似（下标访问）。
 *
 * - 不预分配固定槽位，长度随节点增减动态变化
 * - next 引用线可视化链表连接
 * - 挂载的 Node 等外部 GameObject 由调用方持有；脱离链表后由调用方 destroy
 */
export class LinkedList extends GameObject {
  /** @type {GameObjectType[]} */
  slots = []
  /** @type {GameObjectType[]} */
  items = []
  /** @type {(import('./link.js').Link|null)[]} */
  links = []
  /** @type {(import('./link.js').Link|null)[]} */
  nextLinks = []
  /** @type {number} 可选高亮下标，-1 表示无（由场景设置，如外部指针） */
  highlightIndex = -1
  /** @type {number} 暂不绘制 items[i]→items[i+1] 的 next 线，-1 表示无 */
  _suppressedNextEdge = -1
  /** @type {number} */
  maxSize
  /** @type {number} */
  spacing
  /** @type {number} */
  cellWidth
  /** @type {number} */
  cellHeight
  /** @type {string} */
  label
  /** @type {'horizontal' | 'vertical'} */
  orientation

  /**
   * @param {Engine} engine
   * @param {object} [options]
   * @param {number} [options.maxSize]
   * @param {'horizontal' | 'vertical'} [options.orientation]
   * @param {Vector2} [options.position] - 表头（首节点）锚点
   * @param {number} [options.spacing]
   * @param {number} [options.slotRadius]
   * @param {number} [options.cellWidth]
   * @param {number} [options.cellHeight]
   * @param {string} [options.label]
   * @param {string} [options.color]
   * @param {string} [options.slotColor]
   * @param {number} [options.mouseDragStiffness]
   */
  constructor(engine, options = {}) {
    const {
      position = Vector2.zero(),
      spacing = DEFAULT_SPACING,
      slotRadius = DEFAULT_SLOT_RADIUS,
      cellWidth = spacing * DEFAULT_CELL_RATIO,
      cellHeight = spacing * DEFAULT_CELL_RATIO,
      maxSize = DEFAULT_MAX_SIZE,
      orientation = LinkedListOrientation.HORIZONTAL,
      label = 'Linked List',
      color = '#888888',
      slotColor = '#cccccc',
      mouseDragStiffness = 600,
    } = options

    super('linked-list', {position, color})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.maxSize = maxSize
    this.spacing = spacing
    this.cellWidth = cellWidth
    this.cellHeight = cellHeight
    this.label = label
    this.orientation = orientation
    this._slotRadius = slotRadius

    this.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    this.addComponent(new MouseDrag(mouseDragStiffness, 0, (w) => this.containsPoint(w)))
    this.addComponent(new LinkedListSlotSync())
    this.addComponent(new LinkedListRender())
  }

  size() {
    return this.items.length
  }

  isEmpty() {
    return this.items.length === 0
  }

  /** @param {number} index */
  get(index) {
    return this.items[index] ?? null
  }

  /** @returns {GameObjectType|null} */
  head() {
    return this.items[0] ?? null
  }

  /** @returns {GameObjectType|null} */
  tail() {
    return this.items[this.items.length - 1] ?? null
  }

  /**
   * 第 index 个槽位的世界坐标（0..size；size 表示尾后虚拟位）。
   * @param {number} index
   */
  slotPosition(index) {
    const origin = this.transform.position
    const offset = slotOffset(index, this.spacing, this.orientation)
    return new Vector2(origin.x + offset.x, origin.y + offset.y)
  }

  /** 隐藏 items[index]→items[index+1] 的 next 线（插入动画等临时断线） */
  suppressNextEdge(index) {
    this._suppressedNextEdge = index
    if (index >= 0 && index < this.nextLinks.length) {
      this.nextLinks[index]?.destroy()
      this.nextLinks[index] = null
    }
  }

  clearSuppressedNextEdge() {
    this._suppressedNextEdge = -1
  }

  /** 重建全部 next 引用线（直链） */
  rebuildNextLinks() {
    this._suppressedNextEdge = -1
    this.#syncNextLinks()
  }

  animInsertAt(index, item, options = {}) {
    return this.#insertAt(index, item, options)
  }

  animRemoveAt(index, options = {}) {
    return this.#removeAt(index, options)
  }

  animPushFront(item, options = {}) {
    return this.#insertAt(0, item, options)
  }

  animPushBack(item, options = {}) {
    return this.#insertAt(this.items.length, item, options)
  }

  async animPopFront(options = {}) {
    if (this.isEmpty()) return null
    return this.#removeAt(0, options)
  }

  async animPopBack(options = {}) {
    if (this.isEmpty()) return null
    return this.#removeAt(this.items.length - 1, options)
  }

  async animClear(options = {}) {
    while (this.items.length > 0) {
      await this.#removeAt(this.items.length - 1, {...options, shift: false})
    }
    this.highlightIndex = -1
  }

  syncSlotPositions() {
    const origin = this.transform.position
    for (let i = 0; i < this.slots.length; i++) {
      const offset = slotOffset(i, this.spacing, this.orientation)
      this.slots[i].transform.setPosition(
        new Vector2(origin.x + offset.x, origin.y + offset.y),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }
    this.#syncMountedItemsToSlots()
  }

  containsPoint(world) {
    if (this.slots.length === 0) {
      const p = this.transform.position
      const pad = this.cellWidth
      return world.x >= p.x - pad && world.x <= p.x + pad
        && world.y >= p.y - pad && world.y <= p.y + pad
    }

    const padX = this.cellWidth * 0.6
    const padY = this.cellHeight * 0.6 + 20
    let minX = Infinity
    let minY = Infinity
    let maxX = -Infinity
    let maxY = -Infinity
    for (const slot of this.slots) {
      const pt = slot.transform.position
      minX = Math.min(minX, pt.x)
      minY = Math.min(minY, pt.y)
      maxX = Math.max(maxX, pt.x)
      maxY = Math.max(maxY, pt.y)
    }
    return world.x >= minX - padX && world.x <= maxX + padX
      && world.y >= minY - padY && world.y <= maxY + padY
  }

  onDestroy() {
    for (const link of this.links) link?.destroy()
    for (const link of this.nextLinks) link?.destroy()
    for (const slot of this.slots) slot?.destroy()
    this.links.length = 0
    this.nextLinks.length = 0
    this.items.length = 0
    this.slots.length = 0
  }

  async #insertAt(index, item, options = {}) {
    const {syncNextLinks = true, ...mountOptions} = options
    if (this.items.length >= this.maxSize) {
      throw new Error(`链表已达上限 ${this.maxSize}`)
    }
    if (index < 0 || index > this.items.length) {
      throw new RangeError(`animInsertAt: index ${index} 非法`)
    }

    const existing = this.#findItemIndex(item)
    if (existing !== -1) await this.#removeAt(existing, {...mountOptions, shift: false})

    const slot = this.#createSlot(index)
    this.slots.splice(index, 0, slot)
    this.items.splice(index, 0, item)
    this.links.splice(index, 0, null)
    this.syncSlotPositions()

    if (this.highlightIndex >= index && this.highlightIndex !== -1) {
      this.highlightIndex += 1
    }

    await this.#mountAt(index, item, mountOptions)
    if (syncNextLinks) this.#syncNextLinks()
    return item
  }

  async #removeAt(index, options = {}) {
    const {shift = true, syncNextLinks = true, onDetached} = options
    if (index < 0 || index >= this.items.length) return null

    const node = this.items[index]
    this.#detachAt(index)
    this.links.splice(index, 1)

    this.items.splice(index, 1)
    const slot = this.slots.splice(index, 1)[0]
    slot?.destroy()

    this.syncSlotPositions()

    onDetached?.(node)

    if (this.highlightIndex === index) {
      this.highlightIndex = shift && index < this.items.length ? index : -1
    } else if (this.highlightIndex > index) {
      this.highlightIndex -= 1
    }

    if (shift && index < this.items.length) {
      for (let i = index; i < this.items.length; i++) {
        await this.#shiftItem(i, options)
      }
    }

    if (syncNextLinks) this.#syncNextLinks()
    return node
  }

  #findItemIndex(item) {
    return this.items.indexOf(item)
  }

  #createSlot(index) {
    const slot = this._engine.createGameObject(`linked-slot-${index}`, {color: '#cccccc'})
    slot.addComponent(new RoundCollider(this._slotRadius))
    slot.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    return slot
  }

  #detachAt(index) {
    if (this.links[index]) {
      this.links[index].destroy()
      this.links[index] = null
    }
  }

  async #mountAt(index, item, options = {}) {
    const {
      sling = true,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
      maxForce,
    } = options

    this.#detachAt(index)

    if (sling) {
      await animSlingToPoint(this.slots[index], item, {
        stiffness: slingStiffness,
        damping,
        softZone,
        maxForce,
      })
    } else {
      item.transform.setPosition(
        this.slots[index].transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }

    this.links[index] = attachZeroSpring(this.slots[index], item, {
      stiffness: linkStiffness,
      damping,
      softZone,
      maxForce,
    })
  }

  async #shiftItem(index, options = {}) {
    const item = this.items[index]
    if (!item) return

    this.#detachAt(index)

    const {
      sling = true,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
      maxForce,
    } = options

    if (sling) {
      await animSlingToPoint(this.slots[index], item, {
        stiffness: slingStiffness,
        damping,
        softZone,
        maxForce,
      })
    } else {
      item.transform.setPosition(
        this.slots[index].transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }

    this.links[index] = attachZeroSpring(this.slots[index], item, {
      stiffness: linkStiffness,
      damping,
      softZone,
      maxForce,
    })
  }

  #syncMountedItemsToSlots() {
    for (let i = 0; i < this.items.length; i++) {
      const item = this.items[i]
      if (item && this.links[i]) {
        item.transform.setPosition(
          this.slots[i].transform.position.copy(),
          PositionSetStrategy.CLEAN_SPEED,
        )
      }
    }
  }

  #syncNextLinks() {
    for (const link of this.nextLinks) link?.destroy()
    this.nextLinks.length = 0

    for (let i = 0; i < this.items.length - 1; i++) {
      if (i === this._suppressedNextEdge) {
        this.nextLinks.push(null)
        continue
      }
      const link = Link.reference(this.items[i], this.items[i + 1], {
        style: 'reference',
        color: '#6366f1',
        arrow: true,
        dashed: false,
        label: i === 0 ? 'next' : undefined,
      })
      this.nextLinks.push(link)
    }
  }
}

/** 工厂函数，等价于 `new LinkedList(engine, options)` */
export function createLinkedList(engine, options) {
  return new LinkedList(engine, options)
}
