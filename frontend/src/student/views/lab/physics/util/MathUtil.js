/**
 * 快速反平方根 (Fast Inverse Square Root)
 * 著名的 Quake III Arena 算法。
 *
 * @param {number} x - 输入值
 * @returns {number} 1 / sqrt(x) 的近似值
 */
export function invSqrt(x) {
  const buffer = new ArrayBuffer(8)
  const floatView = new Float64Array(buffer)
  const longView = new BigInt64Array(buffer)

  const xHalf = 0.5 * x
  floatView[0] = x
  longView[0] = 0x5fe6ec85e7de30dan - (longView[0] >> 1n)
  let y = floatView[0]
  y = y * (1.5 - xHalf * y * y)
  y = y * (1.5 - xHalf * y * y)
  return y
}

export function sqrt(x) {
  if (x === 0) return 0
  return 1.0 / invSqrt(x)
}

/**
 * 弹簧缓和：在 |value| ≤ softZone 内用 smoothstep 将有效偏差从 0 平滑过渡到满值，
 * 减弱平衡点附近因高刚度引起的高频震荡。
 *
 * @param {number} value - 相对平衡点的偏差（位移 px 或弧度）
 * @param {number} softZone - 缓和区半宽，0 表示关闭
 * @returns {number}
 */
export function softSpringResponse(value, softZone) {
  if (softZone <= 0) return value
  const abs = Math.abs(value)
  if (abs >= softZone) return value
  const t = abs / softZone
  const factor = t * t * (3 - 2 * t)
  return value * factor
}

/** 弹簧约束默认最大施力（px·mass/s² 量级，与 RigidBody 默认质量配合） */
export const DEFAULT_MAX_SPRING_FORCE = 18000

/**
 * 限制向量模长，用于防止大位移时弹簧力过大。
 *
 * @param {import('./Vector2.js').Vector2} vector
 * @param {number} maxMagnitude - ≤0 表示不限制
 * @returns {import('./Vector2.js').Vector2}
 */
export function clampVectorMagnitude(vector, maxMagnitude) {
  if (maxMagnitude <= 0) return vector
  const mag = vector.length()
  if (mag <= maxMagnitude || mag < 1e-6) return vector
  return vector.mul(maxMagnitude / mag)
}
