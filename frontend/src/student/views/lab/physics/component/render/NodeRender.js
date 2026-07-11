import {Render} from './Render.js'
import {NodeValue} from '../data/NodeValue.js'
import {RoundCollider} from '../collider/RoundCollider.js'
import {RigidBody} from '../rigidbody/RigidBody.js'

/**
 * NodeRender — 圆形数值节点的渲染。
 *
 * 读取同物体上的 NodeValue、RoundCollider、RigidBody 与 color 进行绘制。
 */
export class NodeRender extends Render {
  static order = 30

  /** @param {import('../../../render/RenderContext.js').RenderContext} rc */
  render(rc) {
    const obj = this.gameObject
    if (!obj) return

    const pos = rc.toScreen(obj.transform.position)
    if (!Number.isFinite(pos.px) || !Number.isFinite(pos.py)) return

    const collider = obj.getComponent(RoundCollider)
    const radius = Math.max(4, collider ? collider.radius * rc.scale : 6 * rc.scale)
    const {ctx} = rc

    ctx.fillStyle = 'rgba(0,0,0,0.12)'
    ctx.beginPath()
    ctx.arc(pos.px + 2, pos.py + 2, radius, 0, Math.PI * 2)
    ctx.fill()

    ctx.fillStyle = obj.color || '#4A90D9'
    ctx.beginPath()
    ctx.arc(pos.px, pos.py, radius, 0, Math.PI * 2)
    ctx.fill()

    ctx.strokeStyle = '#333'
    ctx.lineWidth = 1.5
    ctx.stroke()

    const value = obj.getComponent(NodeValue)
    if (value) {
      const fontSize = Math.max(9, radius * 0.7)
      ctx.fillStyle = '#fff'
      ctx.font = `bold ${fontSize}px "Microsoft YaHei", sans-serif`
      ctx.textAlign = 'center'
      ctx.textBaseline = 'middle'
      ctx.fillText(String(value.value), pos.px, pos.py)
    }

    const rb = obj.getComponent(RigidBody)
    if (rb?.isKinematic) {
      const innerRing = radius + 2.5
      const outerRing = radius + 5
      ctx.strokeStyle = '#333'
      ctx.lineWidth = 1.8
      ctx.beginPath()
      ctx.arc(pos.px, pos.py, innerRing, 0, Math.PI * 2)
      ctx.stroke()
      ctx.strokeStyle = 'rgba(51, 51, 51, 0.45)'
      ctx.lineWidth = 1.2
      ctx.beginPath()
      ctx.arc(pos.px, pos.py, outerRing, 0, Math.PI * 2)
      ctx.stroke()
    }
  }
}
