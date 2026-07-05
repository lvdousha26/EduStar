import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {Vector2} from '../../util/Vector2.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/**
 * SoftAngleConstraint — 柔性角度约束（角弹簧）。
 *
 * 挂在父物体上，对 target 施加切向力，像弹簧一样将其旋转拉回到指定角度射线。
 * 距离完全自由，只对角度偏差施加回复力。
 *
 * - 正常情况走最短路径（哪边近往哪边转）
 * - 正对面（180°）时强制逆时针转，打破对称死点
 * - 力等大反向施加于父子双方
 * - 回调每帧动态执行，不预存目标引用；返回 null/undefined 时静默跳过
 *
 * @example
 * parent.addComponent(new SoftAngleConstraint(() => parent.leftChild, 120, 300, 10))
 * parent.addComponent(new SoftAngleConstraint(() => parent.rightChild, 60, 300, 10))
 */
export class SoftAngleConstraint extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** @type {function(): (import('../../object/GameObject.js').GameObject|null|undefined)} */
  getTarget

  /** 目标角度（度），0=正右，90=正下 */
  angle
  /** 刚度（力/弧度），默认 300 */
  stiffness
  /** 角阻尼，默认 10 */
  damping

  /** 预计算的方向向量（仅用于 atan2 参考，实际用角度差） */
  _targetRad = Math.PI / 2

  /**
   * @param {function(): import('../../object/GameObject.js').GameObject} getTarget
   * @param {number} [angle=90] - 目标角度（度）
   * @param {number} [stiffness=300] - 刚度
   * @param {number} [damping=10] - 阻尼
   */
  constructor(getTarget, angle = 90, stiffness = 300, damping = 10) {
    super()
    this.getTarget = getTarget
    this.angle = angle
    this.stiffness = stiffness
    this.damping = damping
    this._updateTargetRad()
  }

  _updateTargetRad() {
    this._targetRad = this.angle * Math.PI / 180
  }

  setAngle(angle) {
    this.angle = angle
    this._updateTargetRad()
  }

  update(currentTime, deltaTime) {
    if (!this.gameObject) return

    const target = this.getTarget()
    if (!target || !target.transform) return

    const parentPos = this.gameObject.transform.position
    const childPos = target.transform.position

    const dx = childPos.x - parentPos.x
    const dy = childPos.y - parentPos.y
    const dist = Math.sqrt(dx * dx + dy * dy)
    if (dist < 0.001) return

    // 当前角度 (atan2 返回 [-PI, PI])
    const currentAngle = Math.atan2(dy, dx)

    // 角度差，归一化到 [-PI, PI]
    let angleDiff = this._targetRad - currentAngle
    while (angleDiff > Math.PI) angleDiff -= 2 * Math.PI
    while (angleDiff < -Math.PI) angleDiff += 2 * Math.PI

    // 正对面（180°）：强制逆时针（正方向）
    if (Math.abs(Math.abs(angleDiff) - Math.PI) < 0.001) {
      angleDiff = Math.PI
    }

    if (Math.abs(angleDiff) < 1e-6) return

    // 切向力 = 刚度 × 角度差（弧度）
    const tangentForce = this.stiffness * angleDiff

    // 角阻尼：切向相对速度 / 距离
    const relVel = target.transform.velocity.sub(this.gameObject.transform.velocity)
    const radialX = dx / dist
    const radialY = dy / dist
    const tangentVel = -radialY * relVel.x + radialX * relVel.y  // 逆时针切向分量
    const dampForce = -this.damping * tangentVel / dist

    const totalForce = tangentForce + dampForce

    // 切向方向（逆时针 = 径向逆时针转90°）
    const tangentX = -radialY
    const tangentY = radialX

    const force = new Vector2(tangentX * totalForce, tangentY * totalForce)

    // 等大反向施加
    const rbA = this.gameObject.getComponent(RigidBody)
    const rbB = target.getComponent(RigidBody)
    if (rbA && !rbA.isKinematic) rbA.addForce(force.negate())
    if (rbB && !rbB.isKinematic) rbB.addForce(force)
  }
}

