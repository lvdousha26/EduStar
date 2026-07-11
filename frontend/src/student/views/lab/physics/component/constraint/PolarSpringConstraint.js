import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {softSpringResponse, clampVectorMagnitude, DEFAULT_MAX_SPRING_FORCE} from '../../util/MathUtil.js'
import {Vector2} from '../../util/Vector2.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/** @typedef {import('../../object/GameObject.js').GameObject} GameObject */

/**
 * 极坐标柔性约束 — 角弹簧 + 径向弹簧，两端均为显式 endpoint。
 *
 * endpointB 可传 GameObject 或 () => GameObject（堆槽位尚未赋值时使用）。
 */
export class PolarSpringConstraint extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** @type {GameObject} */
  endpointA
  /** @type {GameObject|null} */
  endpointB = null
  /** @type {() => GameObject|null} */
  getEndpointB

  angle
  restLength
  angleStiffness
  distanceStiffness
  angleDamping
  distanceDamping
  /** 角度缓和区半宽（度） */
  angleSoftZone
  /** 径向缓和区半宽（px） */
  distanceSoftZone
  /** 施加于子节点的合力上限，0 表示不限制 */
  maxForce
  /** @type {'both'|'A'|'B'} 受力端：B 为子节点 endpointB */
  reaction

  _targetRad = Math.PI / 2

  /**
   * @param {GameObject} endpointA
   * @param {GameObject|function(): GameObject|null} endpointBOrGetter
   * @param {number|object} [angle=90]
   * @param {number} [restLength=60]
   * @param {number} [stiffness=300]
   * @param {number} [angleDamping=10]
   * @param {number} [distanceDamping=5]
   */
  constructor(endpointA, endpointBOrGetter, angle = 90, restLength = 60, stiffness = 300, angleDamping = 10, distanceDamping = 5) {
    super()
    this.endpointA = endpointA
    this._initEndpointB(endpointBOrGetter)

    if (typeof angle === 'object' && angle !== null) {
      const options = angle
      const s = options.stiffness ?? 300
      this.angle = options.angle ?? 90
      this.restLength = options.restLength ?? options.distance ?? 60
      this.angleStiffness = options.angleStiffness ?? s
      this.distanceStiffness = options.distanceStiffness ?? s
      this.angleDamping = options.angleDamping ?? 10
      this.distanceDamping = options.distanceDamping ?? 5
      this.angleSoftZone = options.angleSoftZone ?? 0
      this.distanceSoftZone = options.distanceSoftZone ?? 0
      this.maxForce = options.maxForce ?? DEFAULT_MAX_SPRING_FORCE
      this.reaction = options.reaction ?? 'both'
    } else {
      this.angle = angle
      this.restLength = restLength
      this.angleStiffness = stiffness
      this.distanceStiffness = stiffness
      this.angleDamping = angleDamping
      this.distanceDamping = distanceDamping
      this.angleSoftZone = 0
      this.distanceSoftZone = 0
      this.maxForce = DEFAULT_MAX_SPRING_FORCE
      this.reaction = 'both'
    }

    this._updateTargetRad()
  }

  _initEndpointB(endpointBOrGetter) {
    if (typeof endpointBOrGetter === 'function') {
      this.getEndpointB = endpointBOrGetter
      this.endpointB = null
    } else {
      this.endpointB = endpointBOrGetter
      this.getEndpointB = () => this.endpointB
    }
  }

  resolveEndpointB() {
    return this.getEndpointB?.() ?? null
  }

  _updateTargetRad() {
    this._targetRad = this.angle * Math.PI / 180
  }

  setAngle(angle) {
    this.angle = angle
    this._updateTargetRad()
  }

  setRestLength(restLength) {
    this.restLength = restLength
  }

  update(_currentTime, _deltaTime) {
    if (!this.endpointA) return

    const endpointB = this.resolveEndpointB()
    if (!endpointB?.transform) return

    const anchorTransform = this.endpointA.transform
    const targetTransform = endpointB.transform
    const parentPos = anchorTransform.position
    const childPos = targetTransform.position

    const dx = childPos.x - parentPos.x
    const dy = childPos.y - parentPos.y
    const dist = Math.sqrt(dx * dx + dy * dy)

    let radialX
    let radialY
    if (dist < 1) {
      radialX = Math.cos(this._targetRad)
      radialY = Math.sin(this._targetRad)
    } else {
      radialX = dx / dist
      radialY = dy / dist
    }

    let forceOnChild = Vector2.zero()
    const effectiveDist = Math.max(dist, 1)

    const currentAngle = dist < 1 ? this._targetRad : Math.atan2(dy, dx)
    let angleDiff = this._targetRad - currentAngle
    while (angleDiff > Math.PI) angleDiff -= 2 * Math.PI
    while (angleDiff < -Math.PI) angleDiff += 2 * Math.PI
    if (Math.abs(Math.abs(angleDiff) - Math.PI) < 0.001) angleDiff = Math.PI

    if (Math.abs(angleDiff) >= 1e-6) {
      const angleSoftZoneRad = this.angleSoftZone * Math.PI / 180
      const effectiveAngleDiff = softSpringResponse(angleDiff, angleSoftZoneRad)
      const tangentForce = this.angleStiffness * effectiveAngleDiff
      const relVel = targetTransform.velocity.sub(anchorTransform.velocity)
      const tangentVel = -radialY * relVel.x + radialX * relVel.y
      const dampForce = -this.angleDamping * tangentVel / effectiveDist
      const totalTangent = tangentForce + dampForce
      forceOnChild = forceOnChild.add(new Vector2(-radialY * totalTangent, radialX * totalTangent))
    }

    const displacement = effectiveDist - this.restLength
    const effectiveDisplacement = softSpringResponse(displacement, this.distanceSoftZone)
    const relVelAnchorToTarget = anchorTransform.velocity.sub(targetTransform.velocity)
    const relVelAlong = relVelAnchorToTarget.x * radialX + relVelAnchorToTarget.y * radialY
    const radialMag = -this.distanceStiffness * effectiveDisplacement - this.distanceDamping * relVelAlong
    forceOnChild = forceOnChild.add(new Vector2(radialX * radialMag, radialY * radialMag))
    forceOnChild = clampVectorMagnitude(forceOnChild, this.maxForce)

    const rbA = this.endpointA.getComponent(RigidBody)
    const rbB = endpointB.getComponent(RigidBody)
    if (this.reaction !== 'B' && rbA && !rbA.isKinematic) rbA.addForce(forceOnChild.negate())
    if (this.reaction !== 'A' && rbB && !rbB.isKinematic) rbB.addForce(forceOnChild)
  }
}
