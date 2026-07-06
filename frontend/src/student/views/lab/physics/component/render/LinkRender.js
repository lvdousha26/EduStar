import {Render} from './Render.js'
import {SpringConstraint} from '../constraint/SpringConstraint.js'
import {PolarSpringConstraint} from '../constraint/PolarSpringConstraint.js'
import {DistanceConstraint} from '../constraint/DistanceConstraint.js'
import {hermiteTangents, strokeHermite} from '../../util/hermite.js'

/** @typedef {import('../../../prefabs/link.js').Link} Link */
/** @typedef {import('../../../prefabs/link.js').LinkVisualConfig} LinkVisualConfig */

function roundRect(ctx, x, y, w, h, r) {
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.lineTo(x + w - r, y)
  ctx.quadraticCurveTo(x + w, y, x + w, y + r)
  ctx.lineTo(x + w, y + h - r)
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h)
  ctx.lineTo(x + r, y + h)
  ctx.quadraticCurveTo(x, y + h, x, y + h - r)
  ctx.lineTo(x, y + r)
  ctx.quadraticCurveTo(x, y, x + r, y)
  ctx.closePath()
}

/** @type {Record<string, Partial<LinkVisualConfig>>} */
const VISUAL_PRESETS = {
  reference: {color: '#6366f1', lineWidth: 1.5, dashed: true, arrow: true},
  'tree-edge': {color: '#6b7280', lineWidth: 2, dashed: false, arrow: false},
  guide: {color: '#9ca3af', lineWidth: 1.5, dashed: [4, 4], arrow: false},
  debug: {},
  distance: {color: '#aaaaaa', lineWidth: 1.5, dashed: [5, 5], arrow: false},
  hermite: {color: '#c8ccd2', lineWidth: 1.25, dashed: [4, 4], arrow: false},
}

/**
 * @param {LinkVisualConfig|null|undefined} visual
 * @returns {LinkVisualConfig|null}
 */
function resolveVisualStyle(visual) {
  if (!visual) return null
  const preset = VISUAL_PRESETS[visual.style ?? 'tree-edge'] ?? VISUAL_PRESETS['tree-edge']
  return {...preset, ...visual}
}

/**
 * LinkRender — 绘制 Link 预制件两端之间的连线与可选引用标签。
 */
export class LinkRender extends Render {
  static order = 20

  /** @param {import('../../../render/RenderContext.js').RenderContext} rc */
  render(rc) {
    /** @type {Link} */
    const link = this.gameObject
    if (!link?.endpointA) return

    const endpointB = link.resolveEndpointB()
    if (!endpointB) return

    const a = rc.toScreen(link.endpointA.transform.position)
    const b = rc.toScreen(endpointB.transform.position)
    const {ctx} = rc

    const style = resolveVisualStyle(link.visual)
    if (!style) return

    if (style.style === 'debug') {
      this.#renderDebugStrain(ctx, link, endpointB, a, b)
      return
    }

    if (style.style === 'hermite') {
      if (style.pointerLine && link._engine && !link._engine.showPointerLines) return
      this.#renderHermite(ctx, rc, link, endpointB, style)
      return
    }

    this.#renderStyledLine(ctx, a, b, style)
    if (style.label) {
      this.#renderLabel(ctx, a, b, style.label)
    }
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #renderHermite(ctx, rc, link, endpointB, style) {
    const aWorld = style.anchorA?.() ?? link.endpointA.transform.position
    const bWorld = style.anchorB?.() ?? endpointB.transform.position
    const a = rc.toScreen(aWorld)
    const b = rc.toScreen(bWorld)

    let startDir = {x: 1, y: 0}
    if (style.tangentA) {
      const t = style.tangentA()
      const len = Math.hypot(t.x, t.y) || 1
      startDir = {x: t.x / len, y: t.y / len}
    }

    let endDir
    if (style.tangentB) {
      const t = style.tangentB()
      const len = Math.hypot(t.x, t.y) || 1
      endDir = {x: t.x / len, y: t.y / len}
    }

    const {m0, m1} = hermiteTangents(
      {x: a.px, y: a.py},
      {x: b.px, y: b.py},
      startDir,
      endDir,
      {
        strength: style.hermiteStrength ?? 0.35,
        minLen: style.hermiteMinLen ?? 12,
        maxLen: style.hermiteMaxLen ?? 80,
        tangentRatio: style.hermiteTangentRatio,
      },
    )

    ctx.strokeStyle = style.color ?? '#8b6f7b'
    ctx.lineWidth = style.lineWidth ?? 1.5
    ctx.setLineDash(Array.isArray(style.dashed) ? style.dashed : style.dashed ? [5, 5] : [])
    strokeHermite(ctx, {x: a.px, y: a.py}, m0, {x: b.px, y: b.py}, m1)
    ctx.setLineDash([])
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #renderStyledLine(ctx, a, b, style) {
    ctx.strokeStyle = style.color ?? '#6b7280'
    ctx.lineWidth = style.lineWidth ?? 2
    ctx.setLineDash(Array.isArray(style.dashed) ? style.dashed : style.dashed ? [5, 5] : [])

    let endX = b.px
    let endY = b.py
    if (style.arrow) {
      const dx = b.px - a.px
      const dy = b.py - a.py
      const len = Math.hypot(dx, dy) || 1
      const inset = Math.min(10, len * 0.15)
      endX = b.px - (dx / len) * inset
      endY = b.py - (dy / len) * inset
    }

    ctx.beginPath()
    ctx.moveTo(a.px, a.py)
    ctx.lineTo(endX, endY)
    ctx.stroke()
    ctx.setLineDash([])

    if (style.arrow) {
      this.#drawArrowhead(ctx, endX, endY, b.px, b.py, style.color ?? '#6366f1')
    }
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #drawArrowhead(ctx, fromX, fromY, toX, toY, color) {
    const angle = Math.atan2(toY - fromY, toX - fromX)
    const size = 7
    ctx.fillStyle = color
    ctx.beginPath()
    ctx.moveTo(toX, toY)
    ctx.lineTo(
      toX - size * Math.cos(angle - Math.PI / 6),
      toY - size * Math.sin(angle - Math.PI / 6),
    )
    ctx.lineTo(
      toX - size * Math.cos(angle + Math.PI / 6),
      toY - size * Math.sin(angle + Math.PI / 6),
    )
    ctx.closePath()
    ctx.fill()
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #renderLabel(ctx, a, b, label) {
    const mx = (a.px + b.px) / 2
    const my = (a.py + b.py) / 2
    const dx = b.px - a.px
    const dy = b.py - a.py
    const len = Math.hypot(dx, dy) || 1
    const nx = -dy / len
    const ny = dx / len
    const offset = 10
    const lx = mx + nx * offset
    const ly = my + ny * offset

    const fontSize = 11
    ctx.font = `${fontSize}px "Microsoft YaHei", monospace, sans-serif`
    const padX = 4
    const padY = 2
    const textW = ctx.measureText(label).width
    const boxW = textW + padX * 2
    const boxH = fontSize + padY * 2

    ctx.fillStyle = 'rgba(255, 255, 255, 0.88)'
    ctx.strokeStyle = 'rgba(99, 102, 241, 0.35)'
    ctx.lineWidth = 1
    roundRect(ctx, lx - boxW / 2, ly - boxH / 2, boxW, boxH, 3)
    ctx.fill()
    ctx.stroke()

    ctx.fillStyle = '#4338ca'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillText(label, lx, ly)
  }

  /** @param {CanvasRenderingContext2D} ctx */
  #renderDebugStrain(ctx, link, endpointB, a, b) {
    const distance = link.getComponent(DistanceConstraint)
    if (distance) {
      ctx.strokeStyle = '#aaaaaa'
      ctx.lineWidth = 1.5
      ctx.setLineDash([5, 5])
      ctx.beginPath()
      ctx.moveTo(a.px, a.py)
      ctx.lineTo(b.px, b.py)
      ctx.stroke()
      ctx.setLineDash([])
      return
    }

    const spring = link.getComponent(SpringConstraint)
    const polar = link.getComponent(PolarSpringConstraint)
    const restLength = spring?.restLength ?? polar?.restLength ?? 0

    const cur = link.endpointA.transform.position.distanceBetween(endpointB.transform.position)
    const strain = restLength < 0.001
      ? Math.min(1, cur / 10)
      : (cur - restLength) / restLength
    const t = Math.max(-1, Math.min(1, strain * 5))
    const r = Math.floor(t > 0 ? 200 + t * 55 : 100)
    const g = Math.floor(180 - Math.abs(t) * 100)
    const bCol = Math.floor(t < 0 ? 200 - t * 55 : 100)

    ctx.strokeStyle = `rgb(${r},${g},${bCol})`
    ctx.lineWidth = 2
    ctx.setLineDash([])
    ctx.beginPath()
    ctx.moveTo(a.px, a.py)
    ctx.lineTo(b.px, b.py)
    ctx.stroke()
  }
}
