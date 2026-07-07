/** @typedef {import('../physics/util/Vector2.js').Vector2} Vector2 */
/** @typedef {import('../physics/Engine.js').Engine} Engine */

/**
 * 渲染上下文 — 每帧传给各 Render 组件。
 */
export class RenderContext {
  /** @type {CanvasRenderingContext2D} */
  ctx
  /** @type {Engine} */
  engine
  /** @type {number} */
  width
  /** @type {number} */
  height
  /** @type {number} */
  scale
  /** @type {{ originX: number, originY: number, scale: number }} */
  viewport

  /**
   * @param {CanvasRenderingContext2D} ctx
   * @param {Engine} engine
   * @param {number} width
   * @param {number} height
   */
  constructor(ctx, engine, width, height) {
    this.ctx = ctx
    this.engine = engine
    this.width = width
    this.height = height
    this.viewport = engine.viewport
    this.scale = engine.viewport.scale
  }

  /** @param {Vector2} physPos */
  toScreen(physPos) {
    return {
      px: this.viewport.originX + physPos.x * this.scale,
      py: this.viewport.originY + physPos.y * this.scale,
    }
  }
}
