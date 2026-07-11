import {Constraint} from '../../physics/Constraint.js'
import {Vector2} from '../../util/Vector2.js'
import {PositionSetStrategy} from '../../object/component/Transform.js'

/**
 * AngleConstraint — 角度约束。
 *
 * 挂在父物体上，直接将 target 投影到父物体的指定角度射线上，保留当前距离。
 * 不修改距离，不移动父物体，不产生力，纯几何约束。
 *
 * - 角度以度为单位，0°=正右，90°=正下（屏幕坐标系 Y 轴向下）
 * - 使用 CLEAN_SPEED 设位置，无速度累积
 * - 回调每帧动态执行，不预存目标引用；返回 null/undefined 时静默跳过
 *
 * @example
 * // 约束左孩子在父物体左下 120° 方向
 * parent.addComponent(new AngleConstraint(() => parent.leftChild, 120))
 *
 * // 约束右孩子在父物体右下 60° 方向
 * parent.addComponent(new AngleConstraint(() => parent.rightChild, 60))
 */
export class AngleConstraint extends Constraint {

  /** @type {function(): (import('../../object/GameObject.js').GameObject|null|undefined)} */
  getTarget

  /** 目标角度（度），0=正右，90=正下 */
  angle

  /** 预计算的方向向量 */
  _dirX = 1
  _dirY = 0

  /**
   * @param {function(): import('../../object/GameObject.js').GameObject} getTarget
   * @param {number} [angle=90] - 目标角度（度）
   */
  constructor(getTarget, angle = 90) {
    super()
    this.getTarget = getTarget
    this.angle = angle
    this._updateDirection()
  }

  /** 根据角度更新方向向量 */
  _updateDirection() {
    const rad = this.angle * Math.PI / 180
    this._dirX = Math.cos(rad)
    this._dirY = Math.sin(rad)
  }

  /** 修改目标角度 */
  setAngle(angle) {
    this.angle = angle
    this._updateDirection()
  }

  update(currentTime, deltaTime) {
    if (!this.gameObject) return

    const target = this.getTarget()
    if (!target || !target.transform) return

    const parentPos = this.gameObject.transform.position
    const childPos = target.transform.position

    // 当前距离
    let dist = childPos.distanceBetween(parentPos)
    if (dist < 0.001) dist = 0.001

    // 直接投影到射线上：保留距离，只改角度
    const desired = new Vector2(
      parentPos.x + this._dirX * dist,
      parentPos.y + this._dirY * dist
    )

    target.transform.setPosition(desired, PositionSetStrategy.CLEAN_SPEED)
  }
}
