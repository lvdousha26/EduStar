import {Render} from './Render.js'

/** @typedef {import('../../../prefabs/linkedList.js').LinkedList} LinkedList */

const COLOR_HEADER = '#64748b'
const COLOR_HIGHLIGHT = 'rgba(139, 111, 123, 0.08)'

function roundRect(ctx, x, y, w, h, r) {
  const rad = Math.min(r, w / 2, h / 2)
  ctx.beginPath()
  ctx.moveTo(x + rad, y)
  ctx.lineTo(x + w - rad, y)
  ctx.arcTo(x + w, y, x + w, y + rad, rad)
  ctx.lineTo(x + w, y + h - rad)
  ctx.arcTo(x + w, y + h, x + w - rad, y + h, rad)
  ctx.lineTo(x + rad, y + h)
  ctx.arcTo(x, y + h, x, y + h - rad, rad)
  ctx.lineTo(x, y + rad)
  ctx.arcTo(x, y, x + rad, y, rad)
  ctx.closePath()
}

/**
 * LinkedListRender — 链表 UI：动态节点格、header（左侧→右短箭头）。
 *
 * 节点圆由 NodeRender 绘制；next 箭头由 LinkRender 绘制。
 */
export class LinkedListRender extends Render {
  static order = 10

  /** @param {import('../../../render/RenderContext.js').RenderContext} rc */
  render(rc) {
    /** @type {LinkedList} */
    const list = this.gameObject
    if (!list) return

    const {ctx, scale} = rc
    const cw = list.cellWidth * scale
    const ch = list.cellHeight * scale
    const bracketGap = Math.max(6, scale * 1.5)
    const fontSize = Math.max(10, cw * 0.24)
    const idxFontSize = Math.max(9, cw * 0.2)
    const labelGap = Math.max(8, scale * 1.6)

    const size = list.size()
    const origin = rc.toScreen(list.transform.position)

    if (size === 0) {
      this.#renderEmptyList(ctx, list, origin, cw, ch, fontSize, idxFontSize, labelGap, Math.max(5, scale * 1.4))
      return
    }

    /** @type {{ x: number, y: number, w: number, h: number }[]} */
    const cells = []
    for (let i = 0; i < size; i++) {
      const pos = rc.toScreen(list.slots[i].transform.position)
      cells.push({
        x: pos.px - cw / 2,
        y: pos.py - ch / 2,
        w: cw,
        h: ch,
      })
    }

    const pad = Math.max(1, scale * 0.35)
    let minX = cells[0].x
    let minY = cells[0].y
    let maxX = cells[0].x + cells[0].w
    let maxY = cells[0].y + cells[0].h
    for (const cell of cells) {
      minX = Math.min(minX, cell.x)
      minY = Math.min(minY, cell.y)
      maxX = Math.max(maxX, cell.x + cell.w)
      maxY = Math.max(maxY, cell.y + cell.h)
    }

    const outer = {
      x: minX - pad,
      y: minY - pad,
      w: maxX - minX + pad * 2,
      h: maxY - minY + pad * 2,
    }

    this.#drawOuterFrame(ctx, outer)

    for (const cell of cells) {
      ctx.fillStyle = '#ffffff'
      ctx.strokeStyle = '#94a3b8'
      ctx.lineWidth = 1.25
      roundRect(ctx, cell.x, cell.y, cell.w, cell.h, 4)
      ctx.fill()
      ctx.stroke()
    }

    if (list.highlightIndex >= 0 && cells[list.highlightIndex]) {
      const cell = cells[list.highlightIndex]
      ctx.fillStyle = COLOR_HIGHLIGHT
      roundRect(ctx, cell.x, cell.y, cell.w, cell.h, 4)
      ctx.fill()
    }

    this.#renderHeaderPointer(ctx, cells[0], idxFontSize, Math.max(5, scale * 1.4))

    ctx.fillStyle = '#374151'
    ctx.font = `600 ${fontSize}px "Microsoft YaHei", sans-serif`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'bottom'
    ctx.fillText(list.label, outer.x + outer.w / 2, outer.y - labelGap)

    ctx.fillStyle = '#9ca3af'
    ctx.font = `${idxFontSize}px "Microsoft YaHei", sans-serif`
    ctx.textAlign = 'right'
    ctx.textBaseline = 'top'
    ctx.fillText(`size ${size}`, outer.x + outer.w, outer.y + outer.h + bracketGap)
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #renderEmptyList(ctx, list, origin, cw, ch, fontSize, idxFontSize, labelGap, idxGap) {
    const x = origin.px - cw / 2
    const y = origin.py - ch / 2
    const outer = {x: x - 1, y: y - 1, w: cw + 2, h: ch + 2}

    this.#drawOuterFrame(ctx, outer)

    ctx.fillStyle = '#ffffff'
    ctx.strokeStyle = '#94a3b8'
    ctx.lineWidth = 1.25
    roundRect(ctx, x, y, cw, ch, 4)
    ctx.fill()
    ctx.stroke()

    ctx.fillStyle = '#b0b8c4'
    ctx.font = `${idxFontSize}px "Microsoft YaHei", sans-serif`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillText('∅', x + cw / 2, y + ch / 2)

    this.#renderHeaderPointer(ctx, {x, y, w: cw, h: ch}, idxFontSize, idxGap)

    ctx.fillStyle = '#374151'
    ctx.font = `600 ${fontSize}px "Microsoft YaHei", sans-serif`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'bottom'
    ctx.fillText(list.label, origin.px, y - labelGap)
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #drawOuterFrame(ctx, outer) {
    ctx.fillStyle = 'rgba(0,0,0,0.04)'
    roundRect(ctx, outer.x + 1, outer.y + 1, outer.w, outer.h, 6)
    ctx.fill()

    ctx.fillStyle = '#fafbfc'
    ctx.strokeStyle = '#cbd5e1'
    ctx.lineWidth = 1.5
    roundRect(ctx, outer.x, outer.y, outer.w, outer.h, 6)
    ctx.fill()
    ctx.stroke()
  }

  /**
   * header：首格左侧（边框外），短箭头向右指向首格。
   *
   * @param {CanvasRenderingContext2D} ctx
   * @param {{ x: number, y: number, w: number, h: number }} firstCell
   */
  #renderHeaderPointer(ctx, firstCell, fontSize, gap) {
    const color = COLOR_HEADER
    const cellMidY = firstCell.y + firstCell.h / 2
    const cellLeft = firstCell.x
    const arrowRight = cellLeft - 3
    const arrowLeft = arrowRight - Math.max(8, fontSize * 0.65)
    const labelRight = arrowLeft - gap * 0.45

    ctx.font = `600 ${fontSize}px "Consolas", "Microsoft YaHei", monospace`
    ctx.textAlign = 'right'
    ctx.textBaseline = 'middle'
    ctx.fillStyle = color
    ctx.fillText('header', labelRight, cellMidY)

    const arrowLen = arrowRight - arrowLeft
    if (arrowLen < 4) return

    ctx.strokeStyle = color
    ctx.fillStyle = color
    ctx.lineWidth = 1.5
    ctx.lineCap = 'round'

    ctx.beginPath()
    ctx.moveTo(arrowLeft, cellMidY)
    ctx.lineTo(arrowRight, cellMidY)
    ctx.stroke()

    const head = 4
    ctx.beginPath()
    ctx.moveTo(arrowRight + head * 0.35, cellMidY)
    ctx.lineTo(arrowRight - head * 0.5, cellMidY - head)
    ctx.lineTo(arrowRight - head * 0.5, cellMidY + head)
    ctx.closePath()
    ctx.fill()
  }
}
