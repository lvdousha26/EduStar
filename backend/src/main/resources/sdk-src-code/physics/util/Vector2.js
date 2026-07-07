import {invSqrt} from './MathUtil.js'

/**
 * 二维向量（不可变风格，所有运算返回新 Vector2）。
 * 对应 Java: util/Vector2.java
 */
export class Vector2 {
  x
  y

  static ZERO_DELTA = 1e-12

  constructor(x, y) {
    this.x = x
    this.y = y
  }

  static zero()  { return new Vector2(0, 0) }
  static unitX() { return new Vector2(1, 0) }
  static unitY() { return new Vector2(0, 1) }

  negate()       { return new Vector2(-this.x, -this.y) }
  add(v)         { return new Vector2(this.x + v.x, this.y + v.y) }
  sub(v)         { return new Vector2(this.x - v.x, this.y - v.y) }
  mul(f)         { return new Vector2(this.x * f, this.y * f) }
  mulComponents(v) { return new Vector2(this.x * v.x, this.y * v.y) }
  dot(v)         { return this.x * v.x + this.y * v.y }
  cross(v)       { return this.x * v.y - this.y * v.x }

  lengthSquared() { return this.x * this.x + this.y * this.y }

  length() {
    const ls = this.lengthSquared()
    if (ls < Vector2.ZERO_DELTA) return 0
    return ls * invSqrt(ls)
  }

  distanceBetween(other) {
    const dx = this.x - other.x, dy = this.y - other.y
    const ds = dx * dx + dy * dy
    if (ds < Vector2.ZERO_DELTA) return 0
    return ds * invSqrt(ds)
  }

  normalize() {
    const ls = this.lengthSquared()
    if (ls < Vector2.ZERO_DELTA) {
      const a = Math.random() * 2 * Math.PI
      return new Vector2(Math.cos(a), Math.sin(a))
    }
    const il = invSqrt(ls)
    return new Vector2(this.x * il, this.y * il)
  }

  projectionOnto(v) {
    const vs = v.lengthSquared()
    if (vs < Vector2.ZERO_DELTA) return Vector2.zero()
    return v.mul(this.dot(v) / vs)
  }

  isZero()  { return this.lengthSquared() < Vector2.ZERO_DELTA }
  copy()    { return new Vector2(this.x, this.y) }
  toString() { return `(${this.x}, ${this.y})` }
}
