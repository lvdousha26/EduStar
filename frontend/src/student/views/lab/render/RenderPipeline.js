import {RenderContext} from './RenderContext.js'
import {Render} from '../physics/component/render/Render.js'

const GRID_SIZE = 40

function drawStage(rc) {
  const {ctx, engine, width, height} = rc

  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, width, height)

  ctx.strokeStyle = '#e8e8e8'
  ctx.lineWidth = 0.5
  const worldOrigin = engine.worldToScreen(0, 0)
  const ox = worldOrigin.x % GRID_SIZE
  const oy = worldOrigin.y % GRID_SIZE
  for (let x = ox; x < width; x += GRID_SIZE) {
    ctx.beginPath()
    ctx.moveTo(x, 0)
    ctx.lineTo(x, height)
    ctx.stroke()
  }
  for (let y = oy; y < height; y += GRID_SIZE) {
    ctx.beginPath()
    ctx.moveTo(0, y)
    ctx.lineTo(width, y)
    ctx.stroke()
  }

  const o = engine.worldToScreen(0, 0)
  ctx.strokeStyle = '#cccccc'
  ctx.lineWidth = 1
  ctx.beginPath()
  ctx.moveTo(o.x, 0)
  ctx.lineTo(o.x, height)
  ctx.stroke()
  ctx.beginPath()
  ctx.moveTo(0, o.y)
  ctx.lineTo(width, o.y)
  ctx.stroke()
}

/**
 * 执行一帧渲染：舞台背景 + 按 order 排序的全部 Render 组件。
 *
 * @param {import('../physics/Engine.js').Engine} engine
 * @param {CanvasRenderingContext2D} ctx
 * @param {number} width
 * @param {number} height
 */
export function renderFrame(engine, ctx, width, height) {
  const rc = new RenderContext(ctx, engine, width, height)
  drawStage(rc)

  const renders = engine.renderExecutor.components
    .filter((c) => c instanceof Render && c.activate && c.gameObject)
    .sort((a, b) => a.constructor.order - b.constructor.order)

  for (const r of renders) {
    r.render(rc)
  }
}
