/**
 * 示例用户场景（推荐写法）：不使用 import，SDK 由宿主注入。
 *
 * 也支持写法和内置场景一样的相对 import，加载时会自动转成 SDK 引用。
 */
export const meta = {
  group: '示例',
  id: 'demo-scene',
  name: '示例：数组插入',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止 · WASD 移动视角',
  input: {
    type: 'numbers',
    title: '数组插入',
    description: '输入数字，空格分隔，将依次插入数组',
    placeholder: '42 18 65',
    maxCount: 12,
  },
}

const INSERT_PAUSE = 0.15
const MAX_COUNT = 12

function parseValues(raw) {
  return String(raw ?? '')
    .trim()
    .split(/\s+/)
    .map(Number)
    .filter(v => !isNaN(v))
}

/** @param {import('../src/physics/Engine.js').Engine} engine */
/** @param {import('../src/scenes/sceneSdk.js')} sdk */
export function createScene(engine, sdk) {
  const {ArrayList, Node, Vector2, registerSceneApi, INIT_ANIM_OPTS} = sdk

  let list = null
  let busy = false

  function arrayOrigin(count, spacing) {
    return new Vector2(-((count - 1) * spacing) / 2, 0)
  }

  function clearStage(keep = new Set(['__coroutine_host'])) {
    for (const obj of [...engine.objects]) {
      if (keep.has(obj.name)) continue
      engine.destroyGameObject(obj)
    }
  }

  function* buildArray(values) {
    busy = true
    try {
      const spacing = 40
      list = new ArrayList(engine, {
        capacity: values.length,
        position: arrayOrigin(values.length, spacing),
        spacing,
        label: meta.name,
      })

      for (let i = 0; i < values.length; i++) {
        const node = new Node(engine, {
          value: values[i],
          index: i,
          position: list.slots[i].transform.position.copy(),
        })
        yield list.animSetAt(i, node, INIT_ANIM_OPTS)
        yield INSERT_PAUSE
      }
    } finally {
      busy = false
    }
  }

  registerSceneApi(engine, {
    isBusy: () => busy,
    stop() {
      busy = false
      clearStage()
      list = null
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const values = parseValues(raw)
      if (values.length === 0) return {ok: false, error: '未识别到有效数字，请用空格分隔输入'}
      if (values.length > MAX_COUNT) {
        return {ok: false, error: `最多支持 ${MAX_COUNT} 个数字，当前 ${values.length} 个`}
      }
      clearStage()
      list = null
      engine.startCoroutine(buildArray(values))
      return {ok: true}
    },
  })
}

export function cleanup(engine, sdk) {
  sdk.unregisterSceneApi(engine)
  sdk.clearCodePanel()
}
