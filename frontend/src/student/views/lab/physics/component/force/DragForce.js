import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/**
 * DragForce — 速度平方阻力（空气阻力）。
 * 公式：F = −k · |v| · v
 *
 * 默认系数 3，对质量 5 的物体：速度 1→0.1 约 1 秒，之后渐近趋零。
 */
export class DragForce extends Component {
  static updateStage = UpdateStage.COMPONENTS

  coefficient

  constructor(coefficient = 1) {
    super()
    this.coefficient = coefficient
  }

  update(currentTime, deltaTime) {
    const v = this.gameObject.transform.velocity
    const speed = v.length()
    if (speed < 1e-6) return
    const drag = v.mul(-this.coefficient * speed)
    const rb = this.gameObject.getComponent(RigidBody)
    if (rb && !rb.isKinematic) rb.addForce(drag)
  }
}

