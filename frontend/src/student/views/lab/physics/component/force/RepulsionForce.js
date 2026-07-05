import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/**
 * RepulsionForce — 两体间斥力。
 * 公式：F = strength / d²，双方等大反向。
 */
export class RepulsionForce extends Component {
  static updateStage = UpdateStage.COMPONENTS

  target
  strength

  /**
   * @param {import('../../object/GameObject.js').GameObject} target
   * @param {number} [strength=1000]
   */
  constructor(target, strength = 1000) {
    super()
    this.target = target
    this.strength = strength
  }

  update(currentTime, deltaTime) {
    const myPos = this.gameObject.transform.position
    const tPos = this.target.transform.position
    const dir = myPos.sub(tPos)
    const ds = dir.lengthSquared()
    if (ds < 0.01) return

    const force = dir.mul(this.strength / (ds * Math.sqrt(ds))) // F = dir * (k/d²)

    const myRb = this.gameObject.getComponent(RigidBody)
    if (myRb && !myRb.isKinematic) myRb.addForce(force)

    const tRb = this.target.getComponent(RigidBody)
    if (tRb && !tRb.isKinematic) tRb.addForce(force.negate())
  }
}

