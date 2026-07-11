import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'

/** @typedef {import('../../../render/RenderContext.js').RenderContext} RenderContext */

/**
 * Render — 渲染组件基类。
 *
 * 挂载到 GameObject 上，由 Engine.renderFrame 在每帧绘制阶段调用 render()。
 * 不参与物理 update；通过 static order 控制绘制顺序（小先画）。
 */
export class Render extends Component {
  static updateStage = UpdateStage.RENDER

  /** 绘制顺序，越小越靠底 */
  static order = 0

  /**
   * @param {RenderContext} rc
   */
  render(rc) {}
}
