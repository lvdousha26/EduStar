/**
 * 用户场景示例：选择排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2, isAtPoint} from '../physics/index.js'
import {INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'selection',
  name: '选择排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '选择排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}

const INSERT_PAUSE = 0.12
const STEP_PAUSE = 0.35
const SETTLE_PAUSE = 0.4
const MAX_COUNT = 24

const COLOR_CURRENT = '#4A90D9'
const COLOR_SCAN = '#F5A623'
const COLOR_MIN = '#E85D75'
const COLOR_SORTED = '#50C878'

const SELECTION_SORT_PY = `def selection_sort(arr):
    n = len(arr)
    for i in range(n - 1):
        min_idx = i
        for j in range(i + 1, n):
            if arr[j] < arr[min_idx]:
                min_idx = j
        if min_idx != i:
            arr[i], arr[min_idx] = arr[min_idx], arr[i]`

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
 * 空格：清空舞台 → 输入数字 → 逐个插入数组 → 选择排序。
 */
export function createSelectionSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {i: -1, j: -1, min_idx: -1}

  setCodePanel({source: SELECTION_SORT_PY})

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromArrayList(list)
    pointerBag.addArraySlot(engine, 'i', () => list, () => ptr.i, POINTER_Y.slot0)
    pointerBag.addArraySlot(engine, 'j', () => list, () => ptr.j, POINTER_Y.slot1, '#64748b')
    pointerBag.addArraySlot(engine, 'min_idx', () => list, () => ptr.min_idx, POINTER_Y.slot2, '#E85D75')
  }

  function* selectionSort() {
    const n = list.capacity
    for (let i = 0; i < n - 1; i++) {
      for (let k = 0; k < i; k++) {
        setHighlight(list.items[k], COLOR_SORTED)
      }

      let minIdx = i
      setHighlight(list.items[i], COLOR_CURRENT)
      setHighlight(list.items[minIdx], COLOR_MIN)

      ptr.i = i
      ptr.j = -1
      ptr.min_idx = minIdx
      codeStep([3, 4], '第 i 轮：假设当前位置为最小值', {i, min_idx: minIdx})
      yield STEP_PAUSE

      for (let j = i + 1; j < n; j++) {
        setHighlight(list.items[j], COLOR_SCAN)
        setHighlight(list.items[minIdx], COLOR_MIN)

        ptr.i = i
        ptr.j = j
        ptr.min_idx = minIdx
        codeStep(
          [5, 6],
          '扫描后续元素，更新最小值下标',
          {i, j, min_idx: minIdx, 'arr[j]': list.items[j].value, 'arr[min_idx]': list.items[minIdx].value},
        )
        yield STEP_PAUSE

        if (list.items[j].value < list.items[minIdx].value) {
          if (minIdx !== i) resetHighlight(list.items[minIdx])
          minIdx = j
          setHighlight(list.items[minIdx], COLOR_MIN)
          ptr.min_idx = minIdx
          codeStep([7], '发现更小元素，更新 min_idx', {i, j, min_idx: minIdx})
        } else {
          resetHighlight(list.items[j])
        }
      }

      if (minIdx !== i) {
        ptr.i = i
        ptr.min_idx = minIdx
        codeStep([8, 9], '将最小值交换到位置 i', {i, min_idx: minIdx})
        yield list.animSwap(i, minIdx, SORT_ANIM_OPTS)
      }

      resetAllHighlights(list)
      setHighlight(list.items[i], COLOR_SORTED)
      yield STEP_PAUSE
      resetHighlight(list.items[i])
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
        label: 'Selection Sort',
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
        yield* selectionSort()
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

  engine._selectionSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

