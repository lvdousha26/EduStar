import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'

/**
 * Trigger — 条件触发器组件。
 *
 * 检测 condition 的上升沿（false→true），触发时执行 callback。
 *
 * - once=true：触发一次后 autoDispose（自销毁）
 * - once=false：每次 condition 从 false 变 true 都触发（上升沿触发，不会每帧重复）
 *
 * 挂载于 COMPONENTS 阶段。
 *
 * @example
 * // 距离小于10时打印一次
 * obj.addComponent(new Trigger(
 *   (self) => self.transform.position.length() < 10,
 *   (self) => console.log('进入范围'),
 *   { once: true }
 * ))
 */
export class Trigger extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** @type {(gameObject: import('../../object/GameObject.js').GameObject) => boolean} */
  _condition
  /** @type {(gameObject: import('../../object/GameObject.js').GameObject) => void} */
  _callback
  /** 是否单次 */
  _once
  /** 上一帧条件状态 */
  _wasTrue = false

  /**
   * @param {(gameObject: import('../../object/GameObject.js').GameObject) => boolean} condition
   * @param {(gameObject: import('../../object/GameObject.js').GameObject) => void} callback
   * @param {object} [options]
   * @param {boolean} [options.once=false] - true=单次后自毁，false=每次上升沿触发
   */
  constructor(condition, callback, options = {}) {
    super()
    this._condition = condition
    this._callback = callback
    this._once = options.once ?? false
  }

  update(currentTime, deltaTime) {
    const isTrue = this._condition(this.gameObject)

    if (isTrue && !this._wasTrue) {
      // 上升沿
      this._callback(this.gameObject)
      if (this._once) {
        this.autoDispose = true
      }
    }

    this._wasTrue = isTrue
  }
}
