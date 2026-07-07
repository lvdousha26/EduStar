import {Constraint} from '../../physics/Constraint.js'
import {PositionSetStrategy} from '../../object/component/Transform.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/** @typedef {import('../../object/GameObject.js').GameObject} GameObject */

/**
 * DistanceConstraint — 保持两体间固定距离。
 * 两端均为显式 GameObject，挂载于 Link 预制件上。
 */
export class DistanceConstraint extends Constraint {
  /** @type {GameObject} */
  endpointA
  /** @type {GameObject} */
  endpointB
  transformA
  transformB
  distance
  rigidBodyA
  rigidBodyB

  /**
   * @param {GameObject} endpointA
   * @param {GameObject} endpointB
   * @param {number} distance
   */
  constructor(endpointA, endpointB, distance) {
    super()
    this.endpointA = endpointA
    this.endpointB = endpointB
    this.transformA = endpointA.transform
    this.transformB = endpointB.transform
    this.distance = distance
    this.rigidBodyA = endpointA.getComponent(RigidBody) || null
    this.rigidBodyB = endpointB.getComponent(RigidBody) || null
  }

  update(currentTime, deltaTime) {
    const tA = this.transformA
    const tB = this.transformB
    if (!tA || !tB) return
    const mA = this.rigidBodyA ? this.rigidBodyA.mass : 1
    const mB = this.rigidBodyB ? this.rigidBodyB.mass : 1
    const kA = this.rigidBodyA ? this.rigidBodyA.isKinematic : false
    const kB = this.rigidBodyB ? this.rigidBodyB.isKinematic : false

    const cur = tA.position.distanceBetween(tB.position)
    if (Math.abs(cur * cur - this.distance * this.distance) < 0.1) return

    const differ = cur - this.distance
    const dir = tB.position.sub(tA.position).normalize()
    const tm = mA + mB
    const rA = kA ? 0 : mB / tm
    const rB = kB ? 0 : mA / tm

    if (!kA) tA.setPosition(tA.position.add(dir.mul(differ * rA)), PositionSetStrategy.POSITION_ONLY)
    if (!kB) tB.setPosition(tB.position.add(dir.mul(-differ * rB)), PositionSetStrategy.POSITION_ONLY)
  }
}
