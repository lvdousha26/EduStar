/**
 * 用户场景示例：一维数组
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2} from '../physics/index.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '数据结构',
  id: 'array',
  name: '一维数组',
  hint: '确认写入 · 空格 暂停 · Esc 停止',
  input: {
    type: 'step',
    title: '一维数组',
    description: '每次确认随机写入一个节点到下一槽位，写满后循环覆盖',
  },
}

/**
 * 每次确认：随机生成节点，写入 arrayList 的下一个槽位；写满后从 0 起循环覆盖。
 */
export function createArrayScene(engine) {
  const list = new ArrayList(engine, {
    capacity: 8,
    position: new Vector2(-140, 0),
    spacing: 40,
    label: 'Array',
  })

  let nextSlot = 0
  let nodeSerial = 0

  function writeRandom() {
    const slot = nextSlot
    nextSlot = (nextSlot + 1) % list.capacity
    const value = Math.floor(Math.random() * 999) + 1

    engine.startCoroutine(function* () {
      const existing = list.get(slot)
      if (existing) {
        yield list.animRemoveAt(slot, {shift: false})
        existing.destroy()
      }

      const el = new Node(engine, {
        value,
        index: nodeSerial++,
        position: list.slots[slot].transform.position.copy(),
      })
      yield list.animSetAt(slot, el, {sling: false})
    }())
  }

  registerSceneApi(engine, {
    isBusy: () => engine.isAnimating,
    stop() {
      engine.stopCoroutines()
    },
    run() {
      if (engine.isAnimating) return {ok: false, error: '动画进行中，请先停止'}
      writeRandom()
      return {ok: true}
    },
  })

  engine._arrayCleanup = () => {
    unregisterSceneApi(engine)
  }

  return list
}

