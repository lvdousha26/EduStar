import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'

/**
 * RoundCollider 组件 — 圆形碰撞体。
 * 对应 Java: physics/component/RoundCollider.java
 *
 * ⚠️ 碰撞检测因性能问题暂时跳过。
 */
export class RoundCollider extends Component {
  static updateStage = UpdateStage.COLLISION

  radius
  isTriggered

  constructor(radius) {
    super()
    this.radius = radius
    this.isTriggered = false
  }
}
