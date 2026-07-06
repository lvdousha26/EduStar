import {GameObject} from '../physics/object/GameObject.js'
import {Component} from '../physics/object/Component.js'
import {UpdateStage} from '../physics/mechanism/UpdateStage.js'
import {PositionSetStrategy} from '../physics/object/component/Transform.js'
import {Vector2} from '../physics/util/Vector2.js'
import {RigidBody} from '../physics/component/rigidbody/RigidBody.js'
import {RoundCollider} from '../physics/component/collider/RoundCollider.js'
import {Link} from './link.js'
import {MouseDrag} from '../physics/component/control/MouseDrag.js'
import {Array2DRender} from '../physics/component/render/Array2DRender.js'
import {animSlingToPoint, attachZeroSpring} from './arrayList.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */

const DEFAULT_SPACING = 40
const DEFAULT_SLOT_RADIUS = 3
const DEFAULT_CELL_RATIO = 0.88

function slotPosition(origin, row, col, spacing) {
  return new Vector2(origin.x + col * spacing, origin.y + row * spacing)
}

/** 拖拽 Array2D 时同步各吸附点世界坐标 */
class Array2DSlotSync extends Component {
  static updateStage = UpdateStage.COMPONENTS

  update() {
    /** @type {Array2D} */
    const grid = this.gameObject
    grid.syncSlotPositions()
  }
}

/**
 * 二维数组（GameObject）：固定 rows × cols 网格，按 `[row][col]` 寻址。
 *
 * 默认挂载 kinematic RigidBody + MouseDrag，可整体拖拽。
 * 以 `anim` 前缀的方法返回 Promise，需在协程中 yield。
 */
export class Array2D extends GameObject {
  /** @type {number} */
  rows
  /** @type {number} */
  cols
  /** @type {number} */
  spacing
  /** @type {number} */
  cellWidth
  /** @type {number} */
  cellHeight
  /** @type {string} */
  label
  /** @type {import('../physics/object/GameObject.js').GameObject[][]} */
  slots
  /** @type {(import('../physics/object/GameObject.js').GameObject|null)[][]} */
  items
  /** @type {(Link|null)[][]} */
  links

  /**
   * @param {Engine} engine
   * @param {object} options
   * @param {number} options.rows
   * @param {number} options.cols
   * @param {Vector2} [options.position] - 左上角 (0,0) 槽位锚点
   * @param {number} [options.spacing]
   * @param {number} [options.slotRadius]
   * @param {number} [options.cellWidth]
   * @param {number} [options.cellHeight]
   * @param {string} [options.label]
   * @param {string} [options.color]
   * @param {string} [options.slotColor]
   * @param {number} [options.mouseDragStiffness]
   */
  constructor(engine, options) {
    const {
      rows,
      cols,
      position = Vector2.zero(),
      spacing = DEFAULT_SPACING,
      slotRadius = DEFAULT_SLOT_RADIUS,
      cellWidth = spacing * DEFAULT_CELL_RATIO,
      cellHeight = spacing * DEFAULT_CELL_RATIO,
      label = 'Matrix',
      color = '#888888',
      slotColor = '#cccccc',
      mouseDragStiffness = 600,
    } = options

    if (rows == null || cols == null || rows < 1 || cols < 1) {
      throw new Error('Array2D: 需指定 rows 与 cols，且均 >= 1')
    }

    super('array-2d', {position, color})

    this._engine = engine
    engine.objects.push(this)
    engine.updateExecutor.register(this.transform)

    this.rows = rows
    this.cols = cols
    this.spacing = spacing
    this.cellWidth = cellWidth
    this.cellHeight = cellHeight
    this.label = label

    this.slots = Array.from({length: rows}, () => [])
    this.items = Array.from({length: rows}, () => new Array(cols).fill(null))
    this.links = Array.from({length: rows}, () => new Array(cols).fill(null))

    for (let row = 0; row < rows; row++) {
      for (let col = 0; col < cols; col++) {
        const slot = engine.createGameObject(`array2d-slot-${row}-${col}`, {color: slotColor})
        slot.addComponent(new RoundCollider(slotRadius))
        slot.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
        this.slots[row][col] = slot
      }
    }

    this.syncSlotPositions()

    this.addComponent(new RigidBody({mass: 1, gravity: false, isKinematic: true}))
    this.addComponent(new MouseDrag(mouseDragStiffness, 0, (w) => this.containsPoint(w)))
    this.addComponent(new Array2DSlotSync())
    this.addComponent(new Array2DRender())
  }

  get capacity() {
    return this.rows * this.cols
  }

  isInBounds(row, col) {
    return row >= 0 && row < this.rows && col >= 0 && col < this.cols
  }

  /** 根据 transform.position 更新全部吸附点坐标 */
  syncSlotPositions() {
    const origin = this.transform.position
    for (let row = 0; row < this.rows; row++) {
      for (let col = 0; col < this.cols; col++) {
        this.slots[row][col].transform.setPosition(
          slotPosition(origin, row, col, this.spacing),
          PositionSetStrategy.CLEAN_SPEED,
        )
      }
    }
  }

  /** 判断世界坐标是否落在网格可视区域内（含标签留白） */
  containsPoint(world) {
    const padX = this.cellWidth * 0.6 + 24
    const padY = this.cellHeight * 0.6 + 20
    let minX = Infinity
    let minY = Infinity
    let maxX = -Infinity
    let maxY = -Infinity
    for (const row of this.slots) {
      for (const slot of row) {
        const p = slot.transform.position
        minX = Math.min(minX, p.x)
        minY = Math.min(minY, p.y)
        maxX = Math.max(maxX, p.x)
        maxY = Math.max(maxY, p.y)
      }
    }
    return world.x >= minX - padX && world.x <= maxX + padX
      && world.y >= minY - padY && world.y <= maxY + padY
  }

  rowColToIndex(row, col) {
    return row * this.cols + col
  }

  indexToRowCol(index) {
    return {row: Math.floor(index / this.cols), col: index % this.cols}
  }

  size() {
    let count = 0
    for (let row = 0; row < this.rows; row++) {
      for (let col = 0; col < this.cols; col++) {
        if (this.items[row][col] != null) count++
      }
    }
    return count
  }

  get(row, col) {
    if (!this.isInBounds(row, col)) return null
    return this.items[row][col] ?? null
  }

  animSetAt(row, col, item, options) {
    this.#assertInBounds(row, col, 'animSetAt')
    return this.#mountAt(row, col, item, options)
  }

  animRemoveAt(row, col, options = {}) {
    this.#assertInBounds(row, col, 'animRemoveAt')
    const item = this.items[row][col]
    if (!item) return Promise.resolve(null)
    this.#detachAt(row, col)
    return Promise.resolve(item)
  }

  async animSwap(r1, c1, r2, c2, options = {}) {
    this.#assertInBounds(r1, c1, 'animSwap')
    this.#assertInBounds(r2, c2, 'animSwap')
    if (r1 === r2 && c1 === c2) return

    const itemA = this.items[r1][c1]
    const itemB = this.items[r2][c2]

    this.#detachAt(r1, c1)
    this.#detachAt(r2, c2)

    const tasks = []
    if (itemB != null) tasks.push(this.#mountAt(r1, c1, itemB, options))
    if (itemA != null) tasks.push(this.#mountAt(r2, c2, itemA, options))
    await Promise.all(tasks)
  }

  async animSwapRows(rowA, rowB, options = {}) {
    this.#assertRow(rowA, 'animSwapRows')
    this.#assertRow(rowB, 'animSwapRows')
    if (rowA === rowB) return

    const tasks = []
    for (let col = 0; col < this.cols; col++) {
      tasks.push(this.animSwap(rowA, col, rowB, col, options))
    }
    await Promise.all(tasks)
  }

  async animSwapCols(colA, colB, options = {}) {
    this.#assertCol(colA, 'animSwapCols')
    this.#assertCol(colB, 'animSwapCols')
    if (colA === colB) return

    const tasks = []
    for (let row = 0; row < this.rows; row++) {
      tasks.push(this.animSwap(row, colA, row, colB, options))
    }
    await Promise.all(tasks)
  }

  async animClear(options = {}) {
    const tasks = []
    for (let row = 0; row < this.rows; row++) {
      for (let col = 0; col < this.cols; col++) {
        if (this.items[row][col]) {
          tasks.push(this.animRemoveAt(row, col, options))
        }
      }
    }
    await Promise.all(tasks)
  }

  /** 按行优先顺序填充下一个空槽 */
  animAppend(item, options) {
    for (let row = 0; row < this.rows; row++) {
      for (let col = 0; col < this.cols; col++) {
        if (!this.items[row][col]) {
          return this.animSetAt(row, col, item, options)
        }
      }
    }
    throw new Error('animAppend: 二维数组已满')
  }

  onDestroy() {
    for (const row of this.links) {
      for (const link of row) link?.destroy()
    }
    for (const row of this.items) {
      for (const item of row) item?.destroy()
    }
    for (const row of this.slots) {
      for (const slot of row) slot?.destroy()
    }
    this.links.length = 0
    this.items.length = 0
    this.slots.length = 0
  }

  #assertInBounds(row, col, method) {
    if (!this.isInBounds(row, col)) {
      throw new RangeError(`${method}: (${row}, ${col}) 超出范围 ${this.rows}×${this.cols}`)
    }
  }

  #assertRow(row, method) {
    if (row < 0 || row >= this.rows) {
      throw new RangeError(`${method}: row ${row} 超出范围 0..${this.rows - 1}`)
    }
  }

  #assertCol(col, method) {
    if (col < 0 || col >= this.cols) {
      throw new RangeError(`${method}: col ${col} 超出范围 0..${this.cols - 1}`)
    }
  }

  #findItemPosition(item) {
    for (let row = 0; row < this.rows; row++) {
      for (let col = 0; col < this.cols; col++) {
        if (this.items[row][col] === item) return {row, col}
      }
    }
    return null
  }

  #detachAt(row, col) {
    if (!this.isInBounds(row, col)) return
    if (this.links[row][col]) {
      this.links[row][col].destroy()
      this.links[row][col] = null
    }
    this.items[row][col] = null
  }

  async #mountAt(row, col, item, options) {
    const {
      sling = true,
      slingStiffness = 400,
      linkStiffness = 300,
      damping = 8,
      softZone = 4,
    } = options ?? {}

    const prev = this.#findItemPosition(item)
    if (prev && (prev.row !== row || prev.col !== col)) {
      this.#detachAt(prev.row, prev.col)
    }
    this.#detachAt(row, col)

    this.items[row][col] = item

    if (sling) {
      await animSlingToPoint(this.slots[row][col], item, {
        stiffness: slingStiffness,
        damping,
        softZone,
      })
    } else {
      item.transform.setPosition(
        this.slots[row][col].transform.position.copy(),
        PositionSetStrategy.CLEAN_SPEED,
      )
    }

    this.links[row][col] = attachZeroSpring(this.slots[row][col], item, {
      stiffness: linkStiffness,
      damping,
      softZone,
    })
    return this.links[row][col]
  }
}

/** 工厂函数，等价于 `new Array2D(engine, options)` */
export function createArray2D(engine, options) {
  return new Array2D(engine, options)
}
