import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {softSpringResponse, clampVectorMagnitude, DEFAULT_MAX_SPRING_FORCE} from '../../util/MathUtil.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/** @typedef {import('../../object/GameObject.js').GameObject} GameObject */

/**
 * SpringConstraint — 弹簧约束（胡克定律）。
 *
 * 两端均为显式 GameObject，挂载于 Link 预制件上。
 *
 * @example
 * link.addComponent(new SpringConstraint(objA, objB, 60, 200, 5))
 */
export class SpringConstraint extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** @type {GameObject} */
  endpointA
  /** @type {GameObject} */
  endpointB
  restLength
  stiffness
  damping
  /** 缓和区半宽（px）：平衡点附近回复力平滑衰减，减轻震荡 */
  softZone
  /** 单帧施加于端点的力上限，0 表示不限制 */
  maxForce
  /** @type {'both'|'A'|'B'} 受力端：both 双向，A/B 仅该端点受力 */
  reaction

  /**
   * @param {GameObject} endpointA
   * @param {GameObject} endpointB
   * @param {number} restLength
   * @param {number} [stiffness=200]
   * @param {number} [damping=5]
   * @param {number} [softZone=0]
   * @param {number} [maxForce=DEFAULT_MAX_SPRING_FORCE]
   * @param {'both'|'A'|'B'} [reaction='both']
   */
  constructor(endpointA, endpointB, restLength, stiffness = 200, damping = 5, softZone = 0, maxForce = DEFAULT_MAX_SPRING_FORCE, reaction = 'both') {
    super()
    this.endpointA = endpointA
    this.endpointB = endpointB
    this.restLength = restLength
    this.stiffness = stiffness
    this.damping = damping
    this.softZone = softZone
    this.maxForce = maxForce
    this.reaction = reaction
  }

  update(currentTime, deltaTime) {
    if (!this.endpointA || !this.endpointB) return
    const tA = this.endpointA.transform
    const tB = this.endpointB.transform

    const dir = tB.position.sub(tA.position)
    const dist = dir.length()
    if (dist < 0.001) return

    const normal = dir.mul(1 / dist)
    const displacement = dist - this.restLength
    const effectiveDisplacement = softSpringResponse(displacement, this.softZone)
    const springForce = normal.mul(this.stiffness * effectiveDisplacement)

    const relVel = tA.velocity.sub(tB.velocity)
    const relVelAlong = relVel.dot(normal)
    const dampForce = normal.mul(-this.damping * relVelAlong)
    const totalForce = clampVectorMagnitude(
      springForce.add(dampForce),
      this.maxForce,
    )

    const rbA = this.endpointA.getComponent(RigidBody)
    const rbB = this.endpointB.getComponent(RigidBody)
    if (this.reaction !== 'B' && rbA && !rbA.isKinematic) rbA.addForce(totalForce)
    if (this.reaction !== 'A' && rbB && !rbB.isKinematic) rbB.addForce(totalForce.negate())
  }
}
