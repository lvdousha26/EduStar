import {Component} from '../Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'
import {Vector2} from '../../util/Vector2.js'

export const PositionSetStrategy = Object.freeze({
  CLEAN_SPEED: 'CLEAN_SPEED',
  HOLD_SPEED: 'HOLD_SPEED',
  POSITION_ONLY: 'POSITION_ONLY'
})

/**
 * Transform 组件 — Verlet 积分器。
 * 对应 Java: object/component/Transform.java
 *
 * 公式：x(t+dt) = 2·x(t) − x(t−dt) + a·dt²
 */
export class Transform extends Component {
  static updateStage = UpdateStage.UPDATE

  position
  positionRecord
  acceleration
  velocity

  constructor() {
    super()
    this.position = Vector2.zero()
    this.positionRecord = Vector2.zero()
    this.acceleration = Vector2.zero()
    this.velocity = Vector2.zero()
  }

  addAcceleration(acc) { this.acceleration = this.acceleration.add(acc) }

  setPosition(pos, strategy = PositionSetStrategy.CLEAN_SPEED) {
    switch (strategy) {
      case PositionSetStrategy.CLEAN_SPEED:
        this.position = pos; this.positionRecord = pos; break
      case PositionSetStrategy.HOLD_SPEED: {
        const d = pos.sub(this.position)
        this.position = pos; this.positionRecord = this.positionRecord.add(d); break
      }
      case PositionSetStrategy.POSITION_ONLY:
        this.position = pos; break
      default:
        this.position = pos; this.positionRecord = pos
    }
  }

  update(currentTime, deltaTime) {
    const dt2 = deltaTime * deltaTime
    const newPos = this.position.mul(2).sub(this.positionRecord).add(this.acceleration.mul(dt2))
    this.positionRecord = this.position
    this.position = newPos
    if (deltaTime > 1e-12) {
      this.velocity = this.position.sub(this.positionRecord).mul(1.0 / deltaTime)
    }
    this.acceleration = Vector2.zero()
  }
}
