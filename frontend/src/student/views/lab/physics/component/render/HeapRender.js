import {Render} from './Render.js'
import {heapSlotPosition} from '../../../prefabs/heap.js'

/** @typedef {import('../../../prefabs/heap.js').Heap} Heap */

/**
 * HeapRender — 堆 UI：标签与槽位小圆点。
 *
 * 节点与树边由 NodeRender / LinkRender 负责。
 * BstTree 的 slots 为稀疏数组，空位用 layout 推算坐标绘制占位点。
 */
export class HeapRender extends Render {
  static order = 10

  /** @param {import('../../../render/RenderContext.js').RenderContext} rc */
  render(rc) {
    /** @type {Heap} */
    const heap = this.gameObject
    if (!heap?.slots?.length) return

    const {ctx, scale} = rc
    const dotR = Math.max(2, scale * 0.8)
    const fontSize = Math.max(10, scale * 2.2)
    const layout = heap.layout

    let minX = Infinity
    let minY = Infinity
    let maxX = -Infinity
    let maxY = -Infinity

    for (let i = 0; i < heap.slots.length; i++) {
      const slot = heap.slots[i]
      const occupied = heap.items[i] != null
      const worldPos = slot?.transform.position
        ?? (layout ? heapSlotPosition(i, layout) : null)
      if (!worldPos) continue

      const pos = rc.toScreen(worldPos)
      minX = Math.min(minX, pos.px)
      minY = Math.min(minY, pos.py)
      maxX = Math.max(maxX, pos.px)
      maxY = Math.max(maxY, pos.py)

      ctx.fillStyle = occupied ? 'rgba(123, 170, 247, 0.35)' : 'rgba(200, 200, 200, 0.25)'
      ctx.beginPath()
      ctx.arc(pos.px, pos.py, dotR, 0, Math.PI * 2)
      ctx.fill()
    }

    const nodeR = Math.max(4, 6 * scale)
    const labelGap = Math.max(8, scale * 1.4)
    const sizeGap = Math.max(10, scale * 2)
    /** BST 层数少时最底一层节点仍占满 nodeR，额外下移 size 行 */
    const sizeExtra = heap.name === 'bst-tree' ? Math.max(6, scale * 1.2) : 0
    const rootWorld = heap.slots[0]?.transform.position
      ?? (layout ? heapSlotPosition(0, layout) : null)
    if (!rootWorld || !Number.isFinite(minX)) return

    const rootPos = rc.toScreen(rootWorld)

    ctx.fillStyle = '#374151'
    ctx.font = `600 ${fontSize}px "Microsoft YaHei", sans-serif`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'bottom'
    ctx.fillText(heap.label, rootPos.px, rootPos.py - nodeR - labelGap)

    ctx.fillStyle = '#9ca3af'
    ctx.font = `${Math.max(9, fontSize * 0.85)}px "Microsoft YaHei", sans-serif`
    ctx.textBaseline = 'top'
    ctx.fillText(
      `size ${heap.size()} / ${heap.capacity}`,
      (minX + maxX) / 2,
      maxY + nodeR + sizeGap + sizeExtra,
    )
  }
}
