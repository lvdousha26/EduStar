import {Component} from '../object/Component.js'
import {UpdateStage} from '../mechanism/UpdateStage.js'

/**
 * 约束基类。
 * 对应 Java: physics/Constraint.java
 */
export class Constraint extends Component {
  static updateStage = UpdateStage.CONSTRAINT

  /** 全部迭代完成后调用，做最终速度修正 */
  finalize(currentTime, deltaTime) {}
}
