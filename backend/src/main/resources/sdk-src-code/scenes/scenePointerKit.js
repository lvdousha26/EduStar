import {Pointer, Vector2} from '../physics/index.js'
import {PositionSetStrategy} from '../physics/object/component/Transform.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('../prefabs/pointer.js').Pointer} PointerType */

/** 标签右缘到内容左缘的间距（世界坐标） */
const DEFAULT_GAP = 64

/** 竖直间距 36px，相对锚点 centerY */
export const POINTER_Y = {
  slot0: -52,
  slot1: -16,
  slot2: 20,
  slot3: 56,
  slot4: 92,
  slot5: 128,
}

/** @typedef {{ left: number, right: number, top: number, bottom: number, centerY: number }} ContentBounds */

function validIndex(idx, cap) {
  return idx != null && idx >= 0 && idx < cap
}

/**
 * @param {Iterable<{ transform: { position: Vector2 } }>} points
 * @returns {ContentBounds|null}
 */
function boundsFromPoints(points) {
  let left = Infinity
  let right = -Infinity
  let top = Infinity
  let bottom = -Infinity
  let n = 0
  for (const obj of points) {
    const p = obj.transform.position
    left = Math.min(left, p.x)
    right = Math.max(right, p.x)
    top = Math.min(top, p.y)
    bottom = Math.max(bottom, p.y)
    n++
  }
  if (n === 0) return null
  return {left, right, top, bottom, centerY: (top + bottom) / 2}
}

/** @param {import('../prefabs/arrayList.js').ArrayList|null} list */
export function arrayListBounds(list) {
  if (!list?.capacity) return null
  return boundsFromPoints(list.slots)
}

/** @param {import('../prefabs/heap.js').Heap|null} heap */
export function heapBounds(heap) {
  if (!heap?.capacity) return null
  return boundsFromPoints(heap.slots)
}

/** @param {import('../prefabs/array2d.js').Array2D|null} grid */
export function gridBounds(grid) {
  if (!grid) return null
  /** @type {import('../physics/object/GameObject.js').GameObject[]} */
  const points = []
  for (let r = 0; r < grid.rows; r++) {
    for (let c = 0; c < grid.cols; c++) {
      points.push(grid.slots[r][c])
    }
  }
  return boundsFromPoints(points)
}

/** @param {import('../prefabs/bst.js').BstTree|null} bst */
export function bstBounds(bst) {
  if (!bst) return null
  const slots = bst.slots.filter(Boolean)
  if (slots.length > 0) return boundsFromPoints(slots)
  const o = bst.transform.position
  const half = bst.layout.width / 2
  return {left: o.x - half, right: o.x + half, top: o.y, bottom: o.y, centerY: o.y}
}

/** @param {import('../prefabs/linkedList.js').LinkedList|null} list */
export function linkedListBounds(list) {
  if (!list) return null
  const n = Math.max(list.size(), 1)
  /** @type {Vector2[]} */
  const points = []
  for (let i = 0; i < n; i++) {
    points.push(list.slotPosition(i))
  }
  let left = Infinity
  let right = -Infinity
  let top = Infinity
  let bottom = -Infinity
  for (const p of points) {
    left = Math.min(left, p.x)
    right = Math.max(right, p.x)
    top = Math.min(top, p.y)
    bottom = Math.max(bottom, p.y)
  }
  return {left, right, top, bottom, centerY: (top + bottom) / 2}
}

/** @param {...ContentBounds|null} parts */
export function mergeContentBounds(...parts) {
  const valid = parts.filter(Boolean)
  if (valid.length === 0) {
    return {left: -80, right: 80, top: 0, bottom: 0, centerY: 0}
  }
  return {
    left: Math.min(...valid.map(b => b.left)),
    right: Math.max(...valid.map(b => b.right)),
    top: Math.min(...valid.map(b => b.top)),
    bottom: Math.max(...valid.map(b => b.bottom)),
    centerY: valid.reduce((s, b) => s + b.centerY, 0) / valid.length,
  }
}

/**
 * @param {ContentBounds} bounds
 * @param {{ gap?: number, centerY?: number }} [options]
 */
export function pointerAnchorFromBounds(bounds, options = {}) {
  const gap = options.gap ?? DEFAULT_GAP
  return {
    x: bounds.left - gap,
    centerY: options.centerY ?? bounds.centerY,
  }
}

/**
 * 场景内 Pointer 集合：锚点随舞台内容左缘动态计算，避免与数组/网格重叠。
 */
export class ScenePointerBag {
  /** @type {PointerType[]} */
  #ptrs = []
  /** @type {{ ptr: PointerType, yOffset: number }[]} */
  #entries = []
  #anchorX = -120
  #centerY = 0
  /** @type {(() => void)|null} */
  #refreshAnchorFn = null

  destroy() {
    for (const p of this.#ptrs) {
      if (!p.destroyed) p.destroy()
    }
    this.#ptrs.length = 0
    this.#entries.length = 0
    this.#refreshAnchorFn = null
  }

  /** @param {ContentBounds} bounds @param {{ gap?: number, centerY?: number }} [options] */
  setAnchor(bounds, options = {}) {
    const anchor = pointerAnchorFromBounds(bounds, options)
    this.#anchorX = anchor.x
    this.#centerY = anchor.centerY
    this.#repositionAll()
  }

  /** @param {import('../prefabs/arrayList.js').ArrayList|null} list @param {{ gap?: number, centerY?: number }} [options] */
  setAnchorFromArrayList(list, options) {
    this.#refreshAnchorFn = () => {
      const b = arrayListBounds(list)
      if (b) this.setAnchor(b, options)
    }
    this.#refreshAnchorFn()
  }

  /** @param {import('../prefabs/heap.js').Heap|null} heap @param {{ gap?: number, centerY?: number }} [options] */
  setAnchorFromHeap(heap, options) {
    this.#refreshAnchorFn = () => {
      const b = heapBounds(heap)
      if (b) this.setAnchor(b, options)
    }
    this.#refreshAnchorFn()
  }

  /** @param {import('../prefabs/heap.js').Heap|null} heap @param {import('../prefabs/arrayList.js').ArrayList|null} list @param {{ gap?: number, centerY?: number }} [options] */
  setAnchorFromHeapAndArrayList(heap, list, options) {
    this.#refreshAnchorFn = () => {
      this.setAnchor(mergeContentBounds(heapBounds(heap), arrayListBounds(list)), options)
    }
    this.#refreshAnchorFn()
  }

  /** @param {import('../prefabs/array2d.js').Array2D|null} grid @param {{ gap?: number, centerY?: number }} [options] */
  setAnchorFromGrid(grid, options) {
    this.#refreshAnchorFn = () => {
      const b = gridBounds(grid)
      if (b) this.setAnchor(b, options)
    }
    this.#refreshAnchorFn()
  }

  /** @param {import('../prefabs/array2d.js').Array2D[]} grids @param {{ gap?: number, centerY?: number }} [options] */
  setAnchorFromGrids(grids, options) {
    this.#refreshAnchorFn = () => {
      this.setAnchor(mergeContentBounds(...grids.map(gridBounds)), options)
    }
    this.#refreshAnchorFn()
  }

  /** @param {import('../prefabs/bst.js').BstTree|null} bst @param {import('../prefabs/arrayList.js').ArrayList|null} list @param {{ gap?: number, centerY?: number }} [options] */
  setAnchorFromBstAndArrayList(bst, list, options) {
    this.#refreshAnchorFn = () => {
      this.setAnchor(mergeContentBounds(bstBounds(bst), arrayListBounds(list)), options)
    }
    this.#refreshAnchorFn()
  }

  refreshAnchor() {
    this.#refreshAnchorFn?.()
  }

  #ptrPosition(yOffset) {
    return new Vector2(this.#anchorX, this.#centerY + yOffset)
  }

  #repositionAll() {
    for (const {ptr, yOffset} of this.#entries) {
      ptr.transform.setPosition(this.#ptrPosition(yOffset), PositionSetStrategy.CLEAN_SPEED)
    }
  }

  #register(engine, label, yOffset, color, target) {
    const ptr = new Pointer(engine, {
      label,
      position: this.#ptrPosition(yOffset),
      color,
      target,
    })
    this.#ptrs.push(ptr)
    this.#entries.push({ptr, yOffset})
    return ptr
  }

  addArraySlot(engine, label, getList, getIndex, y, color) {
    return this.#register(engine, label, y, color, () => {
      const list = getList()
      const idx = getIndex()
      if (!list || !validIndex(idx, list.capacity)) return null
      return list.slots[idx] ?? null
    })
  }

  addHeapSlot(engine, label, getHeap, getIndex, y, color) {
    return this.#register(engine, label, y, color, () => {
      const heap = getHeap()
      const idx = getIndex()
      if (!heap || !validIndex(idx, heap.capacity)) return null
      return heap.slots[idx] ?? null
    })
  }

  addGridSlot(engine, label, getGrid, getRow, getCol, y, color) {
    return this.#register(engine, label, y, color, () => {
      const grid = getGrid()
      const r = getRow()
      const c = getCol()
      if (!grid || !validIndex(r, grid.rows) || !validIndex(c, grid.cols)) return null
      return grid.slots[r]?.[c] ?? null
    })
  }

  addTarget(engine, label, getTarget, y, color) {
    return this.#register(engine, label, y, color, getTarget)
  }
}

/** 链表场景 p/prev 标签竖直间距 */
export const LINKED_LIST_POINTER_Y = {p: -36, prev: 12}

/**
 * @param {import('../prefabs/linkedList.js').LinkedList} list
 * @param {{ gap?: number }} [options]
 */
export function linkedListPointerAnchor(list, options = {}) {
  const bounds = linkedListBounds(list)
  if (!bounds) return {x: -176, centerY: 0}
  const gap = options.gap ?? DEFAULT_GAP
  return {x: bounds.left - gap, centerY: bounds.centerY}
}
