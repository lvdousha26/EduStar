/**
 * 组件执行器 — 管理某一阶段的所有组件。
 *
 * 对应 Java: mechanism/ComponentExecutor.java
 */
export class ComponentExecutor {
  /** @type {import('../object/Component.js').Component[]} */
  components = []

  register(component) {
    if (!this.components.includes(component)) {
      this.components.push(component)
    }
  }

  unregister(component) {
    const idx = this.components.indexOf(component)
    if (idx !== -1) this.components.splice(idx, 1)
  }

  update(currentTime, deltaTime) {
    for (const component of this.components) {
      if (component.activate && component.gameObject) {
        component.update(currentTime, deltaTime)
      }
    }
  }

  clean() {
    for (let i = this.components.length - 1; i >= 0; i--) {
      const c = this.components[i]
      if (c.autoDispose) {
        this.components.splice(i, 1)
        if (c.gameObject) c.gameObject.removeComponent(c)
        c.onDetach()
      }
    }
  }
}
