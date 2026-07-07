import {Transform} from './component/Transform.js'
import {Vector2} from '../util/Vector2.js'

/**
 * GameObject — 组件容器。
 * 对应 Java: object/GameObject.java + object/GameObjectFactory.java
 */
export class GameObject {
  name
  transform
  color
  destroyed = false

  /** @type {import('./Component.js').Component[]} */
  _components = []

  /**
   * @param {string} name
   * @param {object} [options]
   * @param {Vector2} [options.position]
   * @param {string} [options.color='#4A90D9']
   */
  constructor(name, options = {}) {
    this.name = name
    this.transform = new Transform()
    this._components.push(this.transform)
    this.transform.onAttach(this)
    if (options.position) this.transform.setPosition(options.position)
    this.color = options.color || '#4A90D9'
  }

  addComponent(component) {
    if (this._components.includes(component)) return
    if (component.gameObject && component.gameObject !== this) return
    this._components.push(component)
    component.onAttach(this)
    if (this._engine) this._engine._registerComponent(component)
  }

  removeComponent(component) {
    const idx = this._components.indexOf(component)
    if (idx === -1) return
    this._components.splice(idx, 1)
    component.onDetach()
    if (this._engine) this._engine._unregisterComponent(component)
  }

  getComponent(componentClass) {
    for (const c of this._components) {
      if (c instanceof componentClass) return c
    }
    return null
  }

  getComponents(componentClass) {
    return this._components.filter(c => c instanceof componentClass)
  }

  getComponentByClass(componentClass) {
    return this.getComponent(componentClass)
  }

  getAllComponents() {
    return [...this._components]
  }

  /**
   * 销毁自身并从 engine 注销。
   * 子类可覆盖 onDestroy() 清理子资源（Link、槽位等）。
   */
  destroy() {
    if (this.destroyed) return
    this._engine?.destroyGameObject(this)
  }

  /** 销毁前回调，子类可覆盖以清理附属物体 */
  onDestroy() {}
}
