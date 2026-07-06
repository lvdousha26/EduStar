import {Render} from './Render.js'

/** @typedef {import('../../../prefabs/pointer.js').Pointer} Pointer */

const COLOR_NULL = '#9ca3af'
const COLOR_LINE = '#8b6f7b'
const COLOR_BOX_FILL = '#faf8f9'
const COLOR_BOX_STROKE = '#c4b5c0'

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
 * PointerRender — 指针圆角矩形；Hermite 连线由 LinkRender 负责；空指针时在接线端显示 ∅。
 */
export class PointerRender extends Render {
  static order = 25

  /** @param {import('../../../render/RenderContext.js').RenderContext} rc */
  render(rc) {
    /** @type {Pointer} */
    const ptr = this.gameObject
    if (!ptr) return

    const {ctx, scale} = rc
    const center = rc.toScreen(ptr.transform.position)
    const w = ptr.width * scale
    const h = ptr.height * scale
    const x = center.px - w / 2
    const y = center.py - h / 2
    const anchor = rc.toScreen(ptr.anchorPosition())
    const isNull = ptr.isNull()
    const accent = isNull ? COLOR_NULL : (ptr.color || COLOR_LINE)

    if (isNull) {
      this.#drawNullPort(ctx, anchor.px, anchor.py, scale, accent)
    }

    ctx.fillStyle = 'rgba(0,0,0,0.06)'
    roundRect(ctx, x + 1, y + 1, w, h, 4)
    ctx.fill()

    ctx.fillStyle = COLOR_BOX_FILL
    ctx.strokeStyle = isNull ? COLOR_NULL : COLOR_BOX_STROKE
    ctx.lineWidth = 1.25
    roundRect(ctx, x, y, w, h, 4)
    ctx.fill()
    ctx.stroke()

    const fontSize = Math.max(9, h * 0.58)
    ctx.font = `700 ${fontSize}px "Consolas", "Microsoft YaHei", monospace`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillStyle = accent
    ctx.fillText(ptr.label, center.px, center.py)
  }

  /** 接线端空集符号（右边缘外侧） */
  #drawNullPort(ctx, ax, ay, scale, color) {
    const gap = Math.max(4, scale * 1.2)
    const fontSize = Math.max(10, scale * 2.2)
    ctx.font = `${fontSize}px "Microsoft YaHei", sans-serif`
    ctx.textAlign = 'left'
    ctx.textBaseline = 'middle'
    ctx.fillStyle = color
    ctx.fillText('∅', ax + gap, ay)
  }
}
