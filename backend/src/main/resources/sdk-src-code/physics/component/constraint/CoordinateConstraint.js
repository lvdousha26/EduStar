import {Constraint} from '../../physics/Constraint.js'
import {Vector2} from '../../util/Vector2.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/**
 * CoordinateConstraint — 坐标约束（力导向）。
 *
 * 挂在父物体上，每帧通过回调获取目标物体，将父子互相推开或拉近，
 * 使目标维持在父物体的相对坐标 (offsetX, offsetY) 位置。
 *
 * - 位置修正按质量反比分配，双方都会移动
 * - 同时修正 positionRecord，避免 Verlet 积分产生伪速度
 * - 回调每帧动态执行，不预存目标引用；返回 null/undefined 时静默跳过
 *
 * @example
 * // 左孩子：offsetX 为负 → 维持在父物体左下
 * parent.addComponent(new CoordinateConstraint(() => parent.leftChild, -20, 35))
 *
 * // 右孩子：offsetX 为正 → 维持在父物体右下
 * parent.addComponent(new CoordinateConstraint(() => parent.rightChild, 20, 35))
 */
export class CoordinateConstraint extends Constraint {

  /** @type {function(): (import('../../object/GameObject.js').GameObject|null|undefined)} */
  getTarget

  /** 水平偏移（正=右，负=左） */
  offsetX
  /** 垂直偏移（正=下，负=上） */
  offsetY
  /** 刚度 [0-1]，每迭代步修正误差的比例，默认 0.5 */
  stiffness

  /**
   * @param {function(): import('../../object/GameObject.js').GameObject} getTarget
   * @param {number} [offsetX=0]
   * @param {number} [offsetY=0]
   * @param {number} [stiffness=0.5]
   */
  constructor(getTarget, offsetX = 0, offsetY = 0, stiffness = 0.5) {
    super()
    this.getTarget = getTarget
    this.offsetX = offsetX
    this.offsetY = offsetY
    this.stiffness = stiffness
  }

  update(currentTime, deltaTime) {
    if (!this.gameObject) return

    const target = this.getTarget()
    if (!target || !target.transform) return

    const parentPos = this.gameObject.transform.position
    const childPos = target.transform.position

    // 目标应该在的位置
    const desired = new Vector2(
      parentPos.x + this.offsetX,
      parentPos.y + this.offsetY
    )

    // 误差向量
    const error = desired.sub(childPos)
    const errLen = error.length()
    if (errLen < 0.001) return

    const correction = error.mul(this.stiffness)

    // 质量反比分配
    const rbA = this.gameObject.getComponent(RigidBody)
    const rbB = target.getComponent(RigidBody)
    const invMassA = (rbA && !rbA.isKinematic) ? 1 / rbA.mass : 0
    const invMassB = (rbB && !rbB.isKinematic) ? 1 / rbB.mass : 0
    const totalInvMass = invMassA + invMassB
    if (totalInvMass < 1e-12) return

    // 父物体：沿误差反方向移动
    if (invMassA > 0) {
      const ratio = invMassA / totalInvMass
      const adj = correction.mul(ratio)
      this.gameObject.transform.position = this.gameObject.transform.position.sub(adj)
      this.gameObject.transform.positionRecord = this.gameObject.transform.positionRecord.sub(adj)
    }

    // 子物体：沿误差方向移动
    if (invMassB > 0) {
      const ratio = invMassB / totalInvMass
      const adj = correction.mul(ratio)
      target.transform.position = target.transform.position.add(adj)
      target.transform.positionRecord = target.transform.positionRecord.add(adj)
    }
  }
}

