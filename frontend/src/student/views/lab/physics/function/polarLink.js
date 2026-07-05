import {Link} from '../../prefabs/link.js'
import {Trigger} from '../component/trigger/Trigger.js'
import {heapAngle} from '../../prefabs/node.js'

/** @typedef {import('../../util/Vector2.js').Vector2} Vector2 */

function asEndpointB(targetOrGetter) {
  return typeof targetOrGetter === 'function' ? targetOrGetter : targetOrGetter
}

/** 父→子世界坐标连线的极角（度，0–360，与 PolarSpringConstraint 一致） */
export function polarAngleDeg(fromPos, toPos) {
  const dx = toPos.x - fromPos.x
  const dy = toPos.y - fromPos.y
  let deg = Math.atan2(dy, dx) * 180 / Math.PI
  if (deg < 0) deg += 360
  return deg
}

/**
 * 判断 target 是否已进入 anchor 周围的「极坐标槽位」。
 */
export function isAtPolarSlot(anchor, target, angleDeg, restLength, thresholds = {}) {
  const {
    angleThreshold = 50,
    distanceThreshold = Math.max(8, restLength * 0.25),
  } = thresholds
  const dx = target.transform.position.x - anchor.transform.position.x
  const dy = target.transform.position.y - anchor.transform.position.y
  const dist = Math.sqrt(dx * dx + dy * dy)
  if (dist < restLength * 0.4) return false

  let a = Math.atan2(dy, dx) * 180 / Math.PI
  if (a < 0) a += 360
  let diff = Math.abs(a - angleDeg)
  if (diff > 180) diff = 360 - diff
  if (diff >= angleThreshold) return false

  return Math.abs(dist - restLength) <= distanceThreshold
}

/** 两角度最小差（度，0–180） */
export function angleDiffDeg(aDeg, bDeg) {
  let diff = Math.abs(aDeg - bDeg)
  if (diff > 180) diff = 360 - diff
  return diff
}

/**
 * 堆下探专用到位判定：除角度/距离外，要求节点在 Y 上已落到父节点下方足够深度。
 * progressRatio === 1 时表示完整到位（最终落槽）；< 1 请用 isAtDescentStepProgress。
 */
export function isAtHeapDescentSlot(anchor, target, angleDeg, restLength, thresholds = {}) {
  const {
    angleThreshold = 40,
    distanceThreshold = 10,
    minDescentRatio = 0.62,
    minDistanceRatio = 0.45,
  } = thresholds

  const dx = target.transform.position.x - anchor.transform.position.x
  const dy = target.transform.position.y - anchor.transform.position.y
  const dist = Math.sqrt(dx * dx + dy * dy)

  if (dist < restLength * minDistanceRatio) return false
  if (dy < restLength * minDescentRatio) return false

  const currentAngle = polarAngleDeg(anchor.transform.position, target.transform.position)
  if (angleDiffDeg(currentAngle, angleDeg) >= angleThreshold) return false

  return Math.abs(dist - restLength) <= distanceThreshold
}

/**
 * 下探**中间步**到位：沿起始→目标方向走够 progressRatio（默认一半）即可切下一步。
 * 用于节点在树层之间逐步被拉过去，不必每步贴到子槽。
 */
export function isAtDescentStepProgress(anchor, target, targetAngleDeg, restLength, startAngleDeg, thresholds = {}) {
  const {
    progressRatio = 0.5,
    angleSlack = 40,
    minDistanceRatio = 0.18,
    minDescentDyRatio = 0.12,
  } = thresholds

  const anchorPos = anchor.transform.position
  const targetPos = target.transform.position
  const dx = targetPos.x - anchorPos.x
  const dy = targetPos.y - anchorPos.y
  const dist = Math.sqrt(dx * dx + dy * dy)

  if (dist < restLength * minDistanceRatio) return false
  if (dy < restLength * minDescentDyRatio) return false

  const currentAngle = polarAngleDeg(anchorPos, targetPos)
  const span = angleDiffDeg(startAngleDeg, targetAngleDeg)

  if (span < 8) {
    return dist >= restLength * progressRatio * 0.7
  }

  const remaining = angleDiffDeg(currentAngle, targetAngleDeg)
  const traveled = span - remaining
  const angleProgressOk = traveled >= span * progressRatio - 4
  const distProgressOk = dist >= restLength * progressRatio * 0.65
  const nearHalfAngle = remaining <= span * (1 - progressRatio) + angleSlack

  return angleProgressOk || (distProgressOk && nearHalfAngle)
}

/**
 * 创建**永久**极坐标 Link，维持树形布局。
 *
 * @returns {Link}
 */
export function attachPolarLink(anchor, target, options) {
  return Link.polar(anchor, asEndpointB(target), options)
}

/**
 * 用临时极坐标 Link 把 target 甩到指定槽位，到位后自动销毁 Link。
 *
 * @returns {Promise<void>}
 */
export function animSlingTo(anchor, target, options) {
  const {
    angle,
    distance,
    stiffness = 400,
    angleStiffness,
    distanceStiffness,
    angleThreshold = 50,
    distanceThreshold = Math.max(8, distance * 0.25),
    angleDamping = 8,
    distanceDamping = 8,
    angleSoftZone = 0,
    distanceSoftZone = 0,
    maxForce,
    reaction = 'both',
    timeout = 1.5,
    forceTimeout = true,
    arrivalCheck,
    minDescentRatio,
    minDistanceRatio,
  } = options

  const polarThresholds = {
    angleThreshold,
    distanceThreshold,
    minDescentRatio,
    minDistanceRatio,
  }
  const atSlot = arrivalCheck
    ?? ((a, t) => isAtPolarSlot(a, t, angle, distance, polarThresholds))

  const link = Link.polar(anchor, target, {
    angle,
    restLength: distance,
    stiffness,
    angleStiffness,
    distanceStiffness,
    angleDamping,
    distanceDamping,
    angleSoftZone,
    distanceSoftZone,
    maxForce,
    reaction,
    visual: null,
  })

  return new Promise((resolve) => {
    let settled = false
    const finish = () => {
      if (settled) return
      settled = true
      link.destroy()
      resolve()
    }

    link.addComponent(new Trigger(
      () => atSlot(anchor, target),
      finish,
      {once: true},
    ))

    if (timeout > 0) {
      setTimeout(() => {
        if (forceTimeout || atSlot(anchor, target)) finish()
      }, timeout * 1000)
    }
  })
}

/**
 * 单向极坐标甩动：仅对 target（endpointB）施力，用于沿路径下探时避免拉动已有节点。
 *
 * @returns {Promise<void>}
 */
export function animOneWaySlingTo(anchor, target, options) {
  return animSlingTo(anchor, target, {...options, reaction: 'B'})
}

/**
 * 沿左/右子方向单向甩动（spread 估算方向，用于 Node 极坐标挂载）。
 */
export function animOneWaySlingToChild(anchor, target, side, options = {}) {
  const {
    spread = 45,
    distance = 50,
    showGuide = false,
    descent = true,
    ...rest
  } = options
  const angle = heapAngle(side, spread)
  const slingOpts = {
    angle,
    distance,
    ...rest,
  }
  if (descent) {
    slingOpts.arrivalCheck = (a, t) => isAtHeapDescentSlot(a, t, angle, distance, {
      angleThreshold: rest.angleThreshold,
      distanceThreshold: rest.distanceThreshold,
      minDescentRatio: rest.minDescentRatio,
      minDistanceRatio: rest.minDistanceRatio,
    })
    slingOpts.forceTimeout = false
    slingOpts.timeout = rest.timeout ?? 0
  }
  const sling = animOneWaySlingTo(anchor, target, slingOpts)
  if (!showGuide) return sling

  const guide = Link.reference(anchor, target, {style: 'guide'})
  return sling.finally(() => guide.destroy())
}

/**
 * 单向甩向**真实槽位**（角度/距离由 anchor→targetPos 计算，与 heapSlotPosition 一致）。
 * @param {import('../object/GameObject.js').GameObject} anchor
 * @param {import('../object/GameObject.js').GameObject} target
 * @param {Vector2} targetWorldPos
 */
export function animOneWaySlingToPoint(anchor, target, targetWorldPos, options = {}) {
  const fromPos = anchor.transform.position
  const angle = polarAngleDeg(fromPos, targetWorldPos)
  const distance = fromPos.distanceBetween(targetWorldPos)
  const startAngleDeg = polarAngleDeg(fromPos, target.transform.position)
  const {
    showGuide = false,
    descent = true,
    angleMargin = 20,
    angleThreshold,
    progressRatio = 0.5,
    ...rest
  } = options
  const resolvedThreshold = angleThreshold ?? angleMargin
  const slingOpts = {
    angle,
    distance,
    angleThreshold: resolvedThreshold,
    ...rest,
  }
  if (descent) {
    const progressThresholds = {
      progressRatio,
      angleSlack: rest.angleSlack ?? resolvedThreshold + 20,
      minDistanceRatio: rest.minDistanceRatio ?? 0.18,
      minDescentDyRatio: rest.minDescentDyRatio ?? 0.12,
    }
    slingOpts.arrivalCheck = progressRatio >= 1
      ? (a, t) => isAtHeapDescentSlot(a, t, angle, distance, {
        angleThreshold: resolvedThreshold,
        distanceThreshold: rest.distanceThreshold,
        minDescentRatio: rest.minDescentRatio,
        minDistanceRatio: rest.minDistanceRatio,
      })
      : (a, t) => isAtDescentStepProgress(a, t, angle, distance, startAngleDeg, progressThresholds)
    slingOpts.forceTimeout = false
    slingOpts.timeout = rest.timeout ?? 0
  }
  const sling = animOneWaySlingTo(anchor, target, slingOpts)
  if (!showGuide) return sling

  const guide = Link.reference(anchor, target, {style: 'guide'})
  return sling.finally(() => guide.destroy())
}
