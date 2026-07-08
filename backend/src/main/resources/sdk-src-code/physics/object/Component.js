import {UpdateStage} from '../mechanism/UpdateStage.js'

/**
 * 组件基类 — 所有可挂载到 GameObject 的行为单元。
 *
 * 对应 Java: object/Component.java
 */
export class Component {
  /** 子类必须覆盖：声明执行阶段 */
  static updateStage = UpdateStage.COMPONENTS

  activate = true
  autoDispose = false
  gameObject = null

  /** @param {number} currentTime @param {number} deltaTime */
  update(currentTime, deltaTime) {}

  onAttach(gameObject) { this.gameObject = gameObject }
  onDetach()           { this.gameObject = null }

  getSibling(componentClass) {
    return this.gameObject ? this.gameObject.getComponent(componentClass) : null
  }
}
