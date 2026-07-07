/** @typedef {{ x: number, y: number }} Point2 */

/**
 * 三次 Hermite 控制点转 Canvas cubic Bézier 控制点。
 * P(t): (2t³-3t²+1)P₀ + (t³-2t²+t)M₀ + (-2t³+3t²)P₁ + (t³-t²)M₁
 *
 * @param {Point2} p0
 * @param {Point2} m0
 * @param {Point2} p1
 * @param {Point2} m1
 * @returns {{ c0: Point2, c1: Point2, c2: Point2, c3: Point2 }}
 */
export function hermiteToBezier(p0, m0, p1, m1) {
  return {
    c0: p0,
    c1: {x: p0.x + m0.x / 3, y: p0.y + m0.y / 3},
    c2: {x: p1.x - m1.x / 3, y: p1.y - m1.y / 3},
    c3: p1,
  }
}

/**
 * 按端点距离估算 Hermite 切线长度（世界/屏幕坐标均可）。
 *
 * @param {number} distance
 * @param {number} [strength=0.35]
 * @param {number} [minLen=12]
 * @param {number} [maxLen=80]
 */
export function hermiteTangentLength(distance, strength = 0.35, minLen = 12, maxLen = 80) {
  const d = distance > 1e-6 ? distance : minLen
  return Math.min(maxLen, Math.max(minLen, d * strength))
}

/**
 * @param {Point2} p0
 * @param {Point2} p1
 * @param {Point2} startDir - 起点切线方向（单位向量）
 * @param {Point2} [endDir] - 终点切线方向，默认 p0→p1
 * @param {number | { strength?: number, minLen?: number, maxLen?: number, tangentRatio?: number }} [strengthOrOpts=0.35]
 */
export function hermiteTangents(p0, p1, startDir, endDir, strengthOrOpts = 0.35) {
  const dx = p1.x - p0.x
  const dy = p1.y - p0.y
  const dist = Math.hypot(dx, dy)

  const opts = typeof strengthOrOpts === 'number'
    ? {strength: strengthOrOpts}
    : strengthOrOpts
  const {
    strength = 0.35,
    minLen = 12,
    maxLen = 80,
    tangentRatio,
  } = opts

  let len
  if (tangentRatio != null) {
    len = Math.max(minLen, dist * tangentRatio)
    if (maxLen != null && maxLen > 0) len = Math.min(maxLen, len)
  } else {
    len = hermiteTangentLength(dist, strength, minLen, maxLen)
  }

  let ex = endDir?.x ?? 0
  let ey = endDir?.y ?? 0
  if (!endDir) {
    if (dist > 1e-6) {
      ex = dx / dist
      ey = dy / dist
    } else {
      ex = 1
      ey = 0
    }
  }

  return {
    m0: {x: startDir.x * len, y: startDir.y * len},
    m1: {x: ex * len, y: ey * len},
  }
}

/**
 * @param {CanvasRenderingContext2D} ctx
 * @param {Point2} p0
 * @param {Point2} m0
 * @param {Point2} p1
 * @param {Point2} m1
 */
export function strokeHermite(ctx, p0, m0, p1, m1) {
  const {c0, c1, c2, c3} = hermiteToBezier(p0, m0, p1, m1)
  ctx.beginPath()
  ctx.moveTo(c0.x, c0.y)
  ctx.bezierCurveTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
  ctx.stroke()
}

/**
 * 画布坐标（y 向下）：从 +x 轴逆时针测量角度。
 * @param {number} degrees
 */
export function unitDirectionScreenDeg(degrees) {
  const rad = degrees * Math.PI / 180
  return {x: Math.cos(rad), y: -Math.sin(rad)}
}

/** 跳过中间节点时的跳线切线：起点斜右上 60°，终点对称从左上进入 */
export function jumpSkipTangentDirs() {
  return {
    start: unitDirectionScreenDeg(60),
    end: unitDirectionScreenDeg(-60),
  }
}
