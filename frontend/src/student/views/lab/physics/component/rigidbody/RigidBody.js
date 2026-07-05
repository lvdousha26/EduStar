import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {Vector2} from '../../util/Vector2.js'

const GRAVITY_COEFFICIENT = 9.8

/**
 * RigidBody 组件 — 刚体物理属性。
 * 对应 Java: physics/component/RigidBody.java
 */
export class RigidBody extends Component {
  static updateStage = UpdateStage.PHYSICS

  mass
  gravity
  isKinematic
  forces

  /**
   * @param {object} [opts]
   * @param {number} [opts.mass=1]
   * @param {boolean} [opts.gravity=false]
   * @param {boolean} [opts.isKinematic=false]
   */
  constructor(opts = {}) {
    super()
    this.mass = opts.mass ?? 1.0
    this.gravity = opts.gravity ?? false
    this.isKinematic = opts.isKinematic ?? false
    this.forces = []
  }

  addForce(force) { this.forces.push(force) }

  update(currentTime, deltaTime) {
    let total = Vector2.zero()
    for (const f of this.forces) total = total.add(f)
    if (this.gravity) total = total.add(new Vector2(0, GRAVITY_COEFFICIENT * this.mass))
    const acc = total.mul(1.0 / this.mass)
    if (!this.isKinematic && this.gameObject) {
      this.gameObject.transform.addAcceleration(acc)
    }
    this.forces = []
  }
}
