import {GameObject} from '../physics/object/GameObject.js'
import {Component} from '../physics/object/Component.js'
import {UpdateStage} from '../physics/mechanism/UpdateStage.js'
import {PositionSetStrategy} from '../physics/object/component/Transform.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {RoundCollider} from '../physics/component/collider/RoundCollider.js'
import {Link} from './link.js'
import {Trigger} from '../physics/component/trigger/Trigger.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {ArrayListRender} from '../physics/component/render/ArrayListRender.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */

const DEFAULT_SPACING = 40
const DEFAULT_SLOT_RADIUS = 3
const DEFAULT_CELL_RATIO = 0.88
const DEFAULT_ARRIVAL_THRESHOLD = 5

/** @enum {string} */
export const ArrayListOrientation = {
  HORIZONTAL: 'horizontal',
  VERTICAL: 'vertical',
}

function inferOrientation(rows, cols) {
  if (rows === 1 && cols > 1) return ArrayListOrientation.HORIZONTAL
  if (cols === 1 && rows > 1) return ArrayListOrientation.VERTICAL
  return 'grid'
}

function resolveLayout(options) {
  const {rows, cols, capacity, orientation = ArrayListOrientation.HORIZONTAL} = options
  if (rows != null && cols != null) {
    const cap = rows * cols
    return {rows, cols, capacity: cap, orientation: inferOrientation(rows, cols)}
  }
  if (capacity != null) {
    if (rows != null) {
      const resolvedRows = rows
      const resolvedCols = Math.ceil(capacity / rows)
      return {
        rows: resolvedRows,
        cols: resolvedCols,
        capacity,
        orientation: inferOrientation(resolvedRows, resolvedCols),
      }
    }
    if (cols != null) {
      const resolvedCols = cols
      const resolvedRows = Math.ceil(capacity / cols)
      return {
        rows: resolvedRows,
        cols: resolvedCols,
        capacity,
        orientation: inferOrientation(resolvedRows, resolvedCols),
      }
    }
    if (orientation === ArrayListOrientation.VERTICAL) {
      return {rows: capacity, cols: 1, capacity, orientation: ArrayListOrientation.VERTICAL}
    }
    return {rows: 1, cols: capacity, capacity, orientation: ArrayListOrientation.HORIZONTAL}
  }
  throw new Error('ArrayList: 需指定 capacity，或同时指定 rows 与 cols')
}

function slotPosition(origin, row, col, spacing) {
  return new Vector2(origin.x + col * spacing, origin.y + row * spacing)
}

/** 拖拽 ArrayList 时同步各吸附点世界坐标 */
class ArrayListSlotSync extends Component {
  static updateStage = UpdateStage.COMPONENTS

  update() {
    /** @type {ArrayList} */
    const list = this.gameObject
    list.syncSlotPositions()
  }
}

/** target 是否已进入 anchor 附近 */
export function isAtPoint(anchor, target, threshold = DEFAULT_ARRIVAL_THRESHOLD) {
  return anchor.transform.position.distanceBetween(target.transform.position) <= threshold
}

/**
 * 用临时零长弹簧把 target 甩向 anchor，到位后自动卸掉约束。
 *
 * @returns {Promise<void>}
 */
export function animSlingToPoint(anchor, target, options = {}) {
  const {
    stiffness = 200,
    damping = 12,
    softZone = 4,
    maxForce,
    threshold = DEFAULT_ARRIVAL_THRESHOLD,
    timeout = 8,
    render = true,
    snapOnArrive = true,
    minSlingDistance = 1,
  } = options

  const dist = anchor.transform.position.distanceBetween(target.transform.position)
  if (dist <= minSlingDistance) {
    if (snapOnArrive) {
      target.transform.setPosition(
        anchor.transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    } else {
      target.transform.setPosition(
        target.transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }
    return Promise.resolve()
  }

  const link = Link.spring(anchor, target, {
    restLength: 0,
    stiffness,
    damping,
    softZone,
    maxForce,
    visual: render ? {style: 'debug'} : null,
  })

  return new Promise((resolve) => {
    let settled = false

    const finish = () => {
      if (settled) return
      settled = true
      link.destroy()
      if (snapOnArrive) {
        target.transform.setPosition(
          anchor.transform.position.copy(),
          PositionSetStrategy.CLEAN_SPEED,
        )
      } else {
        target.transform.setPosition(
          target.transform.position.copy(),
          PositionSetStrategy.CLEAN_SPEED,
        )
      }
      resolve()
    }

    link.addComponent(new Trigger(
      () => isAtPoint(anchor, target, threshold),
      () => finish(),
      {once: true},
    ))

    if (timeout > 0) {
      setTimeout(finish, timeout * 1000)
    }
  })
}

/**
 * 创建**永久**零长弹簧 Link，维持物体与吸附点重合。
 *
 * @returns {Link}
 */
export function attachZeroSpring(anchor, target, options = {}) {
  const {stiffness = 300, damping = 8, softZone = 4, maxForce, render = false} = options
  return Link.spring(anchor, target, {
    restLength: 0,
    stiffness,
    damping,
    softZone,
    maxForce,
    visual: render ? {style: 'debug'} : null,
  })
}

/**
 * 数组物体（GameObject）：自身可挂组件，内部含一组吸附点槽位。
 *
 * - 一维横向：`{ capacity: N }` 或 `{ capacity: N, orientation: 'horizontal' }`
 * - 一维竖向：`{ capacity: N, orientation: 'vertical' }`
 * - 二维：`{ rows: R, cols: C }`，下标按行优先 `index = row * cols + col`
 *
 * 默认挂载 kinematic RigidBody + MouseDrag，可整体拖拽。
 * 以 `anim` 前缀的方法返回 Promise，需在协程中 yield。
 */
export class ArrayList extends GameObject {
  /** @type {import('../physics/object/GameObject.js').GameObject[]} */
  slots
  /** @type {(import('../physics/object/GameObject.js').GameObject|null)[]} */
  items
  /** @type {(Link|null)[]} */
  links
  /** @type {number} */
  rows
  /** @type {number} */
  cols
  /** @type {number} */
  capacity
  /** @type {number} */
  spacing
  /** @type {number} */
  cellWidth
  /** @type {number} */
  cellHeight
  /** @type {string} */
  label
  /** @type {'horizontal' | 'vertical' | 'grid'} */
  orientation

  /**
   * @param {Engine} engine
   * @param {object} [options]
   * @param {number} [options.capacity]
   * @param {number} [options.rows]
   * @param {number} [options.cols]
   * @param {'horizontal' | 'vertical'} [options.orientation] - 一维数组排列方向，默认横向
   * @param {Vector2} [options.position] - 第 0 槽位锚点（左上角）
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
      label = 'Array',
      color = '#888888',
      slotColor = '#cccccc',
      mouseDragStiffness = 600,
    } = options

    const {rows, cols, capacity, orientation} = resolveLayout(options)

    super('array-list', {position, color})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.rows = rows
    this.cols = cols
    this.capacity = capacity
    this.spacing = spacing
    this.cellWidth = cellWidth
    this.cellHeight = cellHeight
    this.label = label
    this.orientation = orientation

    this.slots = []
    this.items = new Array(capacity).fill(null)
    this.links = new Array(capacity).fill(null)

    for (let i = 0; i < capacity; i++) {
      const slot = engine.createGameObject(`array-slot-${i}`, {color: slotColor})
      slot.addComponent(new RoundCollider(slotRadius))
      slot.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
      this.slots.push(slot)
    }

    this.syncSlotPositions()

    this.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    this.addComponent(new MouseDrag(mouseDragStiffness, 0, (w) => this.containsPoint(w)))
    this.addComponent(new ArrayListSlotSync())
    this.addComponent(new ArrayListRender())
  }

  /** 根据 transform.position 更新全部吸附点坐标 */
  syncSlotPositions() {
    const origin = this.transform.position
    for (let i = 0; i < this.capacity; i++) {
      const row = Math.floor(i / this.cols)
      const col = i % this.cols
      this.slots[i].transform.setPosition(
        slotPosition(origin, row, col, this.spacing),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }
  }

  /** 判断世界坐标是否落在列表可视区域内（含标签留白） */
  containsPoint(world) {
    const padX = this.cellWidth * 0.6
    const padY = this.cellHeight * 0.6 + 20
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

  indexToRowCol(index) {
    return {row: Math.floor(index / this.cols), col: index % this.cols}
  }

  rowColToIndex(row, col) {
    return row * this.cols + col
  }

  size() {
    return this.items.filter(x => x != null).length
  }

  get(index) {
    return this.items[index] ?? null
  }

  animSetAt(index, item, options) {
    return this.#mountAt(index, item, options)
  }

  async animInsertAt(index, item, options = {}) {
    const {shift = true, ...mountOptions} = options
    if (index < 0 || index >= this.capacity) {
      throw new RangeError(`animInsertAt: index ${index} 超出容量 ${this.capacity}`)
    }

    const existing = this.#findItemIndex(item)
    if (existing !== -1) this.#detachAt(existing)

    if (shift) {
      for (let i = this.capacity - 1; i > index; i--) {
        if (this.items[i - 1]) {
          await this.#shiftItem(i - 1, i, mountOptions)
        } else {
          this.#detachAt(i)
        }
      }
    }

    return this.#mountAt(index, item, mountOptions)
  }

  async animRemoveAt(index, options = {}) {
    const {shift = true, ...rest} = options
    if (index < 0 || index >= this.capacity) return null

    const item = this.items[index]
    if (!item) return null

    this.#detachAt(index)

    if (shift) {
      for (let i = index; i < this.capacity - 1; i++) {
        if (this.items[i + 1]) {
          await this.#shiftItem(i + 1, i, rest)
        } else {
          this.#detachAt(i)
          break
        }
      }
    }

    return item
  }

  async animSwap(i, j, options = {}) {
    if (i === j) return

    const itemI = this.items[i]
    const itemJ = this.items[j]

    this.#detachAt(i)
    this.#detachAt(j)

    const tasks = []
    if (itemJ != null) tasks.push(this.#mountAt(i, itemJ, options))
    if (itemI != null) tasks.push(this.#mountAt(j, itemI, options))
    await Promise.all(tasks)
  }

  animAppend(item, options) {
    const index = this.items.indexOf(null)
    if (index === -1) throw new Error('animAppend: 数组已满')
    return this.animSetAt(index, item, options)
  }

  animPrepend(item, options) {
    return this.animInsertAt(0, item, options)
  }

  animPop(options) {
    for (let i = this.capacity - 1; i >= 0; i--) {
      if (this.items[i]) return this.animRemoveAt(i, options)
    }
    return Promise.resolve(null)
  }

  animShift(options) {
    for (let i = 0; i < this.capacity; i++) {
      if (this.items[i]) return this.animRemoveAt(i, options)
    }
    return Promise.resolve(null)
  }

  /** 右侧元素整体左移填满空位 */
  animShiftAllLeft(options = {}) {
    return this.#shiftAllLeft(options)
  }

  /**
   * 整体平移数组（槽位 + 已挂载节点），用于打字机式左/右移。
   * @param {Vector2} offset
   */
  animSlideBy(offset, options = {}) {
    return this.#slideBy(offset, options)
  }

  async #shiftAllLeft(options = {}) {
    for (let i = 0; i < this.capacity - 1; i++) {
      if (this.items[i + 1]) {
        await this.#shiftItem(i + 1, i, options)
      }
    }
  }

  async #slideBy(offset, options = {}) {
    const {steps = 14, stepDelay = 0.022} = options
    if (steps <= 0 || (offset.x === 0 && offset.y === 0)) return

    const dx = offset.x / steps
    const dy = offset.y / steps

    for (let s = 0; s < steps; s++) {
      const p = this.transform.position
      this.transform.setPosition(
        new Vector2(p.x + dx, p.y + dy),
        PositionSetStrategy.CLEAN_SPEED,
      )
      this.syncSlotPositions()
      this.#syncMountedItemsToSlots()
      await new Promise((resolve) => setTimeout(resolve, stepDelay * 1000))
    }
  }

  #syncMountedItemsToSlots() {
    for (let i = 0; i < this.capacity; i++) {
      const item = this.items[i]
      if (item && this.links[i]) {
        item.transform.setPosition(
          this.slots[i].transform.position.copy(),
          PositionSetStrategy.CLEAN_SPEED,
        )
      }
    }
  }

  async animClear(options = {}) {
    for (let i = this.capacity - 1; i >= 0; i--) {
      if (this.items[i]) await this.animRemoveAt(i, {...options, shift: false})
    }
  }

  onDestroy() {
    for (const link of this.links) link?.destroy()
    for (const item of this.items) item?.destroy()
    for (const slot of this.slots) slot?.destroy()
    this.links.fill(null)
    this.items.fill(null)
    this.slots.length = 0
  }

  #findItemIndex(item) {
    return this.items.indexOf(item)
  }

  #detachAt(index) {
    if (index < 0 || index >= this.capacity) return
    if (this.links[index]) {
      this.links[index].destroy()
      this.links[index] = null
    }
    this.items[index] = null
  }

  async #mountAt(index, item, options) {
    const {
      sling = true,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
      maxForce,
    } = options ?? {}

    const prev = this.#findItemIndex(item)
    if (prev !== -1 && prev !== index) this.#detachAt(prev)
    this.#detachAt(index)

    this.items[index] = item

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
    return this.links[index]
  }

  async #shiftItem(fromIndex, toIndex, options) {
    const item = this.items[fromIndex]
    if (!item) return

    this.#detachAt(fromIndex)

    const {
      sling = true,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
      maxForce,
    } = options ?? {}

    if (sling) {
      await animSlingToPoint(this.slots[toIndex], item, {
        stiffness: slingStiffness,
        damping,
        softZone,
        maxForce,
      })
    } else {
      item.transform.setPosition(
        this.slots[toIndex].transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }

    this.items[toIndex] = item
    this.links[toIndex] = attachZeroSpring(this.slots[toIndex], item, {
      stiffness: linkStiffness,
      damping,
      softZone,
      maxForce,
    })
  }
}

/** 工厂函数，等价于 `new ArrayList(engine, options)` */
export function createList(engine, options) {
  return new ArrayList(engine, options)
}
