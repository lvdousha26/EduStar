import {Render} from './Render.js'

/** @typedef {import('../../../prefabs/arrayList.js').ArrayList} ArrayList */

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
 * ArrayListRender — 数组列表 UI（外框、槽位格子、下标）。
 *
 * 槽位上的元素由各自的 NodeRender 负责，此处只画列表结构。
 */
export class ArrayListRender extends Render {
  static order = 10

  /** @param {import('../../../render/RenderContext.js').RenderContext} rc */
  render(rc) {
    /** @type {ArrayList} */
    const list = this.gameObject
    if (!list?.slots?.length) return

    const {ctx, scale} = rc
    const cw = list.cellWidth * scale
    const ch = list.cellHeight * scale
    const idxGap = Math.max(4, scale * 1.2)
    const bracketGap = Math.max(6, scale * 1.5)
    const fontSize = Math.max(10, cw * 0.24)
    const idxFontSize = Math.max(9, cw * 0.2)

    /** @type {{ x: number, y: number, w: number, h: number, index: number, occupied: boolean }[]} */
    const cells = []

    for (let i = 0; i < list.capacity; i++) {
      const pos = rc.toScreen(list.slots[i].transform.position)
      cells.push({
        x: pos.px - cw / 2,
        y: pos.py - ch / 2,
        w: cw,
        h: ch,
        index: i,
        occupied: list.items[i] != null,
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

    ctx.fillStyle = 'rgba(0,0,0,0.06)'
    roundRect(ctx, outer.x + 2, outer.y + 2, outer.w, outer.h, 8)
    ctx.fill()

    ctx.fillStyle = '#f8f9fb'
    ctx.strokeStyle = '#4a5568'
    ctx.lineWidth = 2
    roundRect(ctx, outer.x, outer.y, outer.w, outer.h, 8)
    ctx.fill()
    ctx.stroke()

    const orientation = list.orientation
    const isVertical = orientation === 'vertical'
    const isHorizontal = orientation === 'horizontal'
    const stackLabelSize = isHorizontal || isVertical
    const labelY = outer.y - idxGap - idxFontSize - 2
    const sizeY = outer.y + outer.h + bracketGap + idxGap

    for (const cell of cells) {
      ctx.fillStyle = cell.occupied ? '#e8f0fe' : '#ffffff'
      ctx.strokeStyle = cell.occupied ? '#7baaf7' : '#d1d5db'
      ctx.lineWidth = 1.5
      roundRect(ctx, cell.x, cell.y, cell.w, cell.h, 5)
      ctx.fill()
      ctx.stroke()

      ctx.fillStyle = '#6b7280'
      ctx.font = `${idxFontSize}px "Microsoft YaHei", sans-serif`
      if (isVertical) {
        ctx.textAlign = 'right'
        ctx.textBaseline = 'middle'
        ctx.fillText(String(cell.index), cell.x - idxGap, cell.y + cell.h / 2)
      } else {
        ctx.textAlign = 'center'
        ctx.textBaseline = 'bottom'
        ctx.fillText(String(cell.index), cell.x + cell.w / 2, cell.y - idxGap)
      }
    }

    ctx.strokeStyle = '#4a5568'
    ctx.lineWidth = 2.5
    ctx.lineCap = 'round'

    if (isHorizontal) {
      const lx = outer.x - bracketGap
      ctx.beginPath()
      ctx.moveTo(lx, outer.y + 6)
      ctx.lineTo(lx, outer.y + outer.h - 6)
      ctx.stroke()

      const rx = outer.x + outer.w + bracketGap
      ctx.beginPath()
      ctx.moveTo(rx, outer.y + 6)
      ctx.lineTo(rx, outer.y + outer.h - 6)
      ctx.stroke()
    } else if (isVertical) {
      const ty = outer.y - bracketGap
      ctx.beginPath()
      ctx.moveTo(outer.x + 6, ty)
      ctx.lineTo(outer.x + outer.w - 6, ty)
      ctx.stroke()

      const by = outer.y + outer.h + bracketGap
      ctx.beginPath()
      ctx.moveTo(outer.x + 6, by)
      ctx.lineTo(outer.x + outer.w - 6, by)
      ctx.stroke()
    }

    ctx.fillStyle = '#374151'
    ctx.font = `600 ${fontSize}px "Microsoft YaHei", sans-serif`
    if (isHorizontal || isVertical) {
      ctx.textAlign = 'center'
      ctx.textBaseline = 'bottom'
      ctx.fillText(list.label, outer.x + outer.w / 2, labelY)
    } else {
      ctx.textAlign = 'left'
      ctx.textBaseline = 'bottom'
      ctx.fillText(list.label, outer.x, labelY)
    }

    ctx.fillStyle = '#9ca3af'
    ctx.font = `${idxFontSize}px "Microsoft YaHei", sans-serif`
    if (stackLabelSize) {
      ctx.textAlign = 'center'
      ctx.textBaseline = 'top'
      ctx.fillText(`size ${list.size()} / ${list.capacity}`, outer.x + outer.w / 2, sizeY)
    } else {
      ctx.textAlign = 'right'
      ctx.textBaseline = 'bottom'
      ctx.fillText(`size ${list.size()} / ${list.capacity}`, outer.x + outer.w, labelY)
    }
  }
}
