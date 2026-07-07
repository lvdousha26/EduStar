import {Component} from '../../object/Component.js'
import {UpdateStage} from '../../mechanism/UpdateStage.js'

/**
 * AnimationScheduler — 协程式动画调度器。
 *
 * 驱动 generator 函数逐帧推进，让算法演示能以线性、可读的方式编写。
 *
 * 支持的 yield 语义：
 *   yield promise     → 暂停，等待 Promise resolve；resolve 的值作为下次 next 的参数
 *   yield number      → 暂停指定秒数后继续
 *   yield             → 暂停一帧（等同于 yield undefined）
 *   return            → 协程结束
 *
 * 用法：
 *   const scheduler = new AnimationScheduler()
 *   hostObject.addComponent(scheduler)
 *
 *   scheduler.start(function* () {
 *       // 放到根节点上方
 *       node.transform.setPosition(...)
 *
 *       // 甩到目标角度并等待到位
 *       yield animSlingTo(parent, child, { angle: 120, distance: 40 })
 *
 *       // 到位后继续...
 *       parent.leftChild = child
 *   }())
 */
export class AnimationScheduler extends Component {
  static updateStage = UpdateStage.COMPONENTS

  /** @type {{ generator: Generator, state: 'running'|'waiting', timer: number, resumeValue?: unknown, resumePending?: boolean }[]} */
  _coroutines = []

  /**
   * 启动一个协程。
   * @param {Generator} generator - 已调用 generator 函数得到的迭代器
   */
  start(generator) {
    if (!generator || typeof generator.next !== 'function') return
    this._coroutines.push({ generator, state: 'running', timer: 0 })
  }

  /** 当前活跃协程数 */
  get count() {
    return this._coroutines.length
  }

  /** 终止所有协程 */
  stopAll() {
    this._coroutines = []
  }

  update(_currentTime, deltaTime) {
    const dt = Math.min(deltaTime, 0.1)

    for (let i = this._coroutines.length - 1; i >= 0; i--) {
      const co = this._coroutines[i]

      // ---- 等待中 ----
      if (co.state === 'waiting') {
        if (co.timer > 0) {
          co.timer -= dt
          if (co.timer > 0) continue
          // 计时器到，恢复运行
          co.state = 'running'
        } else {
          // 等待 Promise，不推进
          continue
        }
      }

      // ---- 运行中：推进 generator ----
      /** @type {IteratorResult} */
      let result
      try {
        if (co.resumePending) {
          const value = co.resumeValue
          co.resumePending = false
          co.resumeValue = undefined
          result = co.generator.next(value)
        } else {
          result = co.generator.next()
        }
      } catch (e) {
        console.error('[AnimationScheduler] coroutine threw:', e)
        this._notifyRuntimeError(e, '协程执行')
        this._coroutines.splice(i, 1)
        continue
      }

      if (result.done) {
        // 协程结束
        this._coroutines.splice(i, 1)
        continue
      }

      const yielded = result.value

      if (yielded && typeof yielded.then === 'function') {
        // yield Promise → 暂停，等 resolve
        co.state = 'waiting'
        co.timer = 0
        yielded.then(
          (value) => {
            co.resumeValue = value
            co.resumePending = true
            co.state = 'running'
          },
          (err) => {
            console.error('[AnimationScheduler] promise rejected:', err)
            this._notifyRuntimeError(err, '动画 Promise')
            co.state = 'running'
          },
        )
      } else if (typeof yielded === 'number') {
        // yield number → 等待指定秒数
        co.state = 'waiting'
        co.timer = yielded
      }
      // else: yield undefined → 等下一帧（保持 running，不处理）
    }
  }

  onDetach() {
    this._coroutines = []
    super.onDetach()
  }

  /** @param {unknown} error @param {string} [stage] */
  _notifyRuntimeError(error, stage = '动画') {
    const engine = this.gameObject?._engine
    if (typeof engine?.onSceneRuntimeError === 'function') {
      engine.onSceneRuntimeError(error, stage)
    }
  }
}
