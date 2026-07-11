/**
 * 用户场景示例：冒泡排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2, isAtPoint} from '../physics/index.js'
import {INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'bubble',
  name: '冒泡排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '冒泡排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}

const INSERT_PAUSE = 0.12
const STEP_PAUSE = 0.35
const SETTLE_PAUSE = 0.4
const MAX_COUNT = 24
const COLOR_LEFT = '#F5A623'
const COLOR_RIGHT = '#E85D75'
const COLOR_SORTED = '#50C878'

const BUBBLE_SORT_PY = `def bubble_sort(arr):
    n = len(arr)
    for i in range(n - 1):
        swapped = False
        for j in range(n - 1 - i):
            if arr[j] > arr[j + 1]:
                arr[j], arr[j + 1] = arr[j + 1], arr[j]
                swapped = True
        if not swapped:
            break`

function parseValues(raw) {
  return raw.trim().split(/\s+/).map(Number).filter(v => !isNaN(v))
}

function arrayOrigin(count, spacing) {
  return new Vector2(-((count - 1) * spacing) / 2, 0)
}

function saveColor(node) {
  if (node._baseColor == null) node._baseColor = node.color
}

function setHighlight(node, color) {
  saveColor(node)
  node.color = color
}

function resetHighlight(node) {
  if (node._baseColor != null) {
    node.color = node._baseColor
    node._baseColor = null
  }
}

function resetAllHighlights(list) {
  for (const item of list.items) {
    if (item) resetHighlight(item)
  }
}

function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}

function waitUntilSettled(list) {
  return function* () {
    for (;;) {
      let settled = true
      for (let i = 0; i < list.capacity; i++) {
        const item = list.items[i]
        if (item && !isAtPoint(list.slots[i], item)) {
          settled = false
          break
        }
      }
      if (settled) return
      yield
    }
  }
}

/**
 * 空格：清空舞台 → 输入数字 → 逐个插入数组 → 冒泡排序。
 */
export function createBubbleSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {j: -1}

  setCodePanel({source: BUBBLE_SORT_PY})

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromArrayList(list)
    pointerBag.addArraySlot(engine, 'j', () => list, () => ptr.j, POINTER_Y.slot0)
  }

  function* bubbleSort() {
    const n = list.capacity
    for (let i = 0; i < n - 1; i++) {
      let swapped = false

      codeStep([3], '开始第 i 轮冒泡，未排序区间逐对比较', {i, 'n-1-i': n - 1 - i})

      for (let k = n - i; k < n; k++) {
        setHighlight(list.items[k], COLOR_SORTED)
      }

      for (let j = 0; j < n - 1 - i; j++) {
        setHighlight(list.items[j], COLOR_LEFT)
        setHighlight(list.items[j + 1], COLOR_RIGHT)

        ptr.j = j
        codeStep(
          [5, 6],
          '比较相邻元素 arr[j] 与 arr[j+1]',
          {i, j, 'arr[j]': list.items[j].value, 'arr[j+1]': list.items[j + 1].value},
        )
        yield STEP_PAUSE

        if (list.items[j].value > list.items[j + 1].value) {
          ptr.j = j
          codeStep(
            [6, 7],
            '前者更大，交换相邻两项',
            {i, j},
          )
          yield list.animSwap(j, j + 1, SORT_ANIM_OPTS)
          swapped = true
        }

        resetHighlight(list.items[j])
        resetHighlight(list.items[j + 1])
      }

      resetAllHighlights(list)
      if (!swapped) {
        codeStep([9, 10], '本轮无交换，数组已有序，提前结束', {i})
        break
      }
    }
    codeStep([3], '排序完成', {})
  }

  function* buildAndSort(values) {
    busy = true
    try {
      const spacing = 40
      list = new ArrayList(engine, {
        capacity: values.length,
        position: arrayOrigin(values.length, spacing),
        spacing,
        label: 'Bubble Sort',
      })
      initSortPointers()

      for (let i = 0; i < values.length; i++) {
        const node = new Node(engine, {
          value: values[i],
          index: i,
          position: list.slots[i].transform.position.copy(),
        })
        yield list.animSetAt(i, node, INIT_ANIM_OPTS)
        yield INSERT_PAUSE
      }

      yield* waitUntilSettled(list)()
      yield SETTLE_PAUSE

      if (values.length > 1) {
        yield* bubbleSort()
      }
      resetAllHighlights(list)
    } finally {
      busy = false
    }
  }

  registerSceneApi(engine, {
    isBusy: () => busy,
    stop() {
      busy = false
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      list = null
      resetCodeStep()
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const values = parseValues(String(raw ?? ''))
      if (values.length === 0) return {ok: false, error: '未识别到有效数字，请用空格分隔输入'}
      if (values.length > MAX_COUNT) {
        return {ok: false, error: `最多支持 ${MAX_COUNT} 个数字，当前 ${values.length} 个`}
      }
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      list = null
      resetCodeStep()
      engine.startCoroutine(buildAndSort(values))
      return {ok: true}
    },
  })

  engine._bubbleSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

