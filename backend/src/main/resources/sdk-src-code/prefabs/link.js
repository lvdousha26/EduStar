import {GameObject} from '../physics/object/GameObject.js'
import {Vector2} from '../physics/util/Vector2.js'
import {SpringConstraint} from '../physics/component/constraint/SpringConstraint.js'
import {PolarSpringConstraint} from '../physics/component/constraint/PolarSpringConstraint.js'
import {DistanceConstraint} from '../physics/component/constraint/DistanceConstraint.js'
import {LinkRender} from '../physics/component/render/LinkRender.js'

/** @typedef {import('../physics/Engine.js').Engine} Engine */
/** @typedef {import('../physics/object/GameObject.js').GameObject} GameObject */

/** @typedef {'reference'|'tree-edge'|'guide'|'debug'|'distance'|'hermite'} LinkVisualStyle */

/**
 * @typedef {object} LinkVisualConfig
 * @property {string} [label] - 引用名或关系标题
 * @property {LinkVisualStyle} [style='tree-edge']
 * @property {string} [color]
 * @property {number} [lineWidth]
 * @property {boolean|number[]} [dashed]
 * @property {boolean} [arrow]
 * @property {() => Vector2} [anchorA] - Hermite 起点（世界坐标），默认 endpointA 中心
 * @property {() => Vector2} [anchorB] - Hermite 终点，默认 endpointB 中心
 * @property {() => Vector2} [tangentA] - 起点切线方向，默认正右
 * @property {() => Vector2} [tangentB] - 终点切线方向，默认沿 anchorA→anchorB
 * @property {number} [hermiteStrength=0.35] - 切线长度相对距离的比例
 * @property {number} [hermiteTangentRatio] - 若设则 len = dist×ratio（跳线等强弯曲）
 * @property {number} [hermiteMinLen=12]
 * @property {number} [hermiteMaxLen=80]
 * @property {boolean} [pointerLine] - 算法指针连线，可全局隐藏
 */

/**
 * @typedef {object} LinkConnectOptions
 * @property {LinkVisualConfig|null} [visual]
 * @property {LinkForceConfig|null} [force]
 * @property {boolean} [render] - 兼容旧 API：`true` 等价于 `visual: { style: 'debug' }`
 */

/** @typedef {LinkConnectOptions & object} LinkForceConfig */

let _linkSerial = 0

function resolveEngine(endpointA, endpointB) {
  const engine = endpointA._engine ?? endpointB?._engine
  if (!engine) throw new Error('Link: endpoint 缺少 engine 引用')
  return engine
}

/** 从旧式 options 中提取 force 参数（去掉 visual / render 相关键） */
function stripConnectKeys(options) {
  const {
    visual: _v,
    force: _f,
    render: _r,
    label: _l,
    color: _c,
    style: _s,
    lineWidth: _lw,
    dashed: _d,
    arrow: _a,
    ...rest
  } = options
  return rest
}

/**
 * 解析 visual 配置：显式 `visual` 优先，其次兼容 `render` 布尔与 distance 默认虚线。
 * @param {LinkConnectOptions & object} options
 * @param {'spring'|'polar'|'distance'|null} forceType
 * @returns {LinkVisualConfig|null}
 */
function resolveVisual(options, forceType) {
  if (options.visual === null) return null
  if (options.visual) return options.visual

  const {render, label, color, style, lineWidth, dashed, arrow} = options
  if (render === true) {
    return {style: 'debug', label, color, lineWidth, dashed, arrow}
  }
  if (render === false) return null
  if (forceType === 'distance') return {style: 'distance'}
  return null
}

/**
 * Link — 连接两个端点的预制件。
 *
 * 视觉（visual）与物理（force）正交组合：
 * - visual：画线表示关系/引用，可选 label
 * - force：spring / polar / distance 参与布局
 */
export class Link extends GameObject {
  /** @type {GameObject} */
  endpointA
  /** @type {GameObject|null} */
  endpointB
  /** @type {LinkVisualConfig|null} */
  visual = null
  /** @type {'spring'|'polar'|'distance'|null} */
  forceType = null
  /** @type {(() => GameObject|null)|null} */
  _endpointBGetter = null

  /**
   * @param {Engine} engine
   * @param {GameObject} endpointA
   * @param {GameObject|function(): GameObject|null} endpointBOrGetter
   * @param {LinkConnectOptions & object} [options]
   */
  constructor(engine, endpointA, endpointBOrGetter, options = {}) {
    super(`link-${++_linkSerial}`, {position: Vector2.zero()})

    this._engine = engine
    engine.objects.push(this)

    this.endpointA = endpointA
    this._endpointBGetter = typeof endpointBOrGetter === 'function' ? endpointBOrGetter : null
    this.endpointB = this._endpointBGetter ? null : endpointBOrGetter

    const force = options.force ?? null
    this.forceType = force?.type ?? null

    if (force) {
      this.#mountForce(endpointA, endpointBOrGetter, force)
    } else if (typeof endpointBOrGetter !== 'function') {
      this.endpointB = endpointBOrGetter
    }

    this.visual = resolveVisual(options, this.forceType)
    if (this.visual) this.addComponent(new LinkRender())
  }

  /** @deprecated 兼容 LinkRender 旧分支，请改用 visual / forceType */
  get kind() {
    if (this.forceType) return this.forceType
    return 'visual'
  }

  /**
   * @param {GameObject} endpointA
   * @param {GameObject|function(): GameObject|null} endpointBOrGetter
   * @param {LinkForceConfig} force
   */
  #mountForce(endpointA, endpointBOrGetter, force) {
    const {type, ...params} = force

    if (type === 'spring') {
      const {restLength = 0, stiffness = 200, damping = 5, softZone = 0, maxForce, reaction = 'both'} = params
      this.addComponent(new SpringConstraint(
        endpointA,
        endpointBOrGetter,
        restLength,
        stiffness,
        damping,
        softZone,
        maxForce,
        reaction,
      ))
    } else if (type === 'polar') {
      const {
        angle = 90,
        restLength = params.distance ?? 60,
        stiffness = 300,
        angleDamping = 10,
        distanceDamping = 8,
        angleStiffness,
        distanceStiffness,
        angleSoftZone = 0,
        distanceSoftZone = 0,
        maxForce,
        reaction = 'both',
      } = params
      this.addComponent(new PolarSpringConstraint(endpointA, endpointBOrGetter, {
        angle,
        restLength,
        stiffness,
        angleDamping,
        distanceDamping,
        angleStiffness,
        distanceStiffness,
        angleSoftZone,
        distanceSoftZone,
        maxForce,
        reaction,
      }))
    } else if (type === 'distance') {
      const {distance} = params
      this.addComponent(new DistanceConstraint(endpointA, endpointBOrGetter, distance))
    }
  }

  /** 解析 endpointB（支持 polar / 纯视觉 getter） */
  resolveEndpointB() {
    const polar = this.getComponent(PolarSpringConstraint)
    if (polar) return polar.resolveEndpointB()
    if (this._endpointBGetter) {
      const b = this._endpointBGetter()
      return b && !b.destroyed ? b : null
    }
    return this.endpointB
  }

  /** 获取挂载的 constraint 组件 */
  get constraint() {
    return this.getComponent(SpringConstraint)
      ?? this.getComponent(PolarSpringConstraint)
      ?? this.getComponent(DistanceConstraint)
  }

  /**
   * 统一入口：visual 与 force 可单独或组合指定。
   * @param {GameObject} endpointA
   * @param {GameObject|function(): GameObject|null} endpointBOrGetter
   * @param {LinkConnectOptions & object} [options]
   */
  static connect(endpointA, endpointBOrGetter, options = {}) {
    const endpointB = typeof endpointBOrGetter === 'function' ? null : endpointBOrGetter
    const engine = resolveEngine(endpointA, endpointB ?? endpointA)
    return new Link(engine, endpointA, endpointBOrGetter, options)
  }

  /** 纯关系/引用线，无物理约束 */
  static reference(endpointA, endpointB, options = {}) {
    const {label, color, style = 'tree-edge', lineWidth, dashed, arrow, ...rest} = options
    return Link.connect(endpointA, endpointB, {
      visual: {label, color, style, lineWidth, dashed, arrow},
      ...rest,
    })
  }

  /**
   * Hermite 曲线连接；endpointB 可为 getter（如指针空目标时不绘制）。
   * anchor/tangent getter 可写在 options 或 options.visual 内。
   */
  static hermite(endpointA, endpointBOrGetter, options = {}) {
    const {
      visual,
      label,
      color,
      lineWidth,
      dashed,
      anchorA,
      anchorB,
      tangentA,
      tangentB,
      hermiteStrength,
      hermiteTangentRatio,
      hermiteMinLen,
      hermiteMaxLen,
      pointerLine,
      ...rest
    } = options
    return Link.connect(endpointA, endpointBOrGetter, {
      visual: {
        style: 'hermite',
        label,
        color,
        lineWidth,
        dashed,
        anchorA,
        anchorB,
        tangentA,
        tangentB,
        hermiteStrength,
        hermiteTangentRatio,
        hermiteMinLen,
        hermiteMaxLen,
        pointerLine,
        ...visual,
      },
      ...rest,
    })
  }

  /** @deprecated 使用 Link.reference */
  static renderOnly(endpointA, endpointB, options = {}) {
    return Link.reference(endpointA, endpointB, options)
  }

  /** @param {GameObject} endpointA @param {GameObject} endpointB */
  static spring(endpointA, endpointB, options = {}) {
    const {visual, force, ...rest} = options
    return Link.connect(endpointA, endpointB, {
      force: force ?? {type: 'spring', ...stripConnectKeys(rest)},
      visual,
      render: options.render,
      label: options.label,
      color: options.color,
      style: options.style,
      lineWidth: options.lineWidth,
      dashed: options.dashed,
      arrow: options.arrow,
    })
  }

  /** @param {GameObject} endpointA @param {GameObject|function(): GameObject|null} endpointBOrGetter */
  static polar(endpointA, endpointBOrGetter, options = {}) {
    const {visual, force, ...rest} = options
    return Link.connect(endpointA, endpointBOrGetter, {
      force: force ?? {type: 'polar', ...stripConnectKeys(rest)},
      visual,
      render: options.render,
      label: options.label,
      color: options.color,
      style: options.style,
      lineWidth: options.lineWidth,
      dashed: options.dashed,
      arrow: options.arrow,
    })
  }

  /** @param {GameObject} endpointA @param {GameObject} endpointB */
  static distance(endpointA, endpointB, options = {}) {
    const {visual, force, distance, ...rest} = options
    return Link.connect(endpointA, endpointB, {
      force: force ?? {type: 'distance', distance, ...stripConnectKeys(rest)},
      visual,
      render: options.render,
      label: options.label,
      color: options.color,
      style: options.style,
      lineWidth: options.lineWidth,
      dashed: options.dashed,
      arrow: options.arrow,
    })
  }
}

/**
 * 工厂函数。
 * @param {Engine} engine
 * @param {GameObject} endpointA
 * @param {GameObject|function(): GameObject|null} endpointBOrGetter
 * @param {LinkConnectOptions & object | 'spring'|'polar'|'distance'} kindOrOptions
 * @param {object} [legacyOptions]
 */
export function createLink(engine, endpointA, endpointBOrGetter, kindOrOptions, legacyOptions) {
  if (typeof kindOrOptions === 'string') {
    const type = kindOrOptions
    return new Link(engine, endpointA, endpointBOrGetter, {
      force: {type, ...legacyOptions},
      render: legacyOptions?.render,
    })
  }
  return new Link(engine, endpointA, endpointBOrGetter, kindOrOptions)
}
