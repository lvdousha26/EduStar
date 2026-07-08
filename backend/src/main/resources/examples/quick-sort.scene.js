/**
 * 用户场景示例：快速排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2, isAtPoint} from '../physics/index.js'
import {INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'quick',
  name: '快速排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '快速排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}

const INSERT_PAUSE = 0.12
const STEP_PAUSE = 0.35
const SETTLE_PAUSE = 0.4
const MAX_COUNT = 24

const COLOR_PIVOT = '#E85D75'
const COLOR_COMPARE = '#F5A623'
const COLOR_BOUNDARY = '#50C878'

const QUICKSORT_PY = `def quick_sort(arr):
    def sort_range(low, high):
        if low >= high:
            return
        pivot_index = partition(arr, low, high)
        sort_range(low, pivot_index - 1)
        sort_range(pivot_index + 1, high)

    sort_range(0, len(arr) - 1)


def partition(arr, low, high):
    pivot = arr[high]
    i = low - 1
    for j in range(low, high):
        if arr[j] < pivot:
            i += 1
            if i != j:
                arr[i], arr[j] = arr[j], arr[i]
    if i + 1 != high:
        arr[i + 1], arr[high] = arr[high], arr[i + 1]
    return i + 1`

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
 * 空格：清空舞台 → 输入数字 → 逐个插入数组 → 快速排序。
 */
export function createQuickSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {low: -1, high: -1, i: -1, j: -1, pivot: -1}

  setCodePanel({source: QUICKSORT_PY})

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromArrayList(list)
    pointerBag.addArraySlot(engine, 'low', () => list, () => ptr.low, POINTER_Y.slot0)
    pointerBag.addArraySlot(engine, 'high', () => list, () => ptr.high, POINTER_Y.slot1, '#64748b')
    pointerBag.addArraySlot(engine, 'i', () => list, () => ptr.i, POINTER_Y.slot2)
    pointerBag.addArraySlot(engine, 'j', () => list, () => ptr.j, POINTER_Y.slot3, '#94a3b8')
    pointerBag.addArraySlot(engine, 'pivot', () => list, () => ptr.pivot, POINTER_Y.slot4, '#E85D75')
  }

  function syncPartitionPtr(low, high, i, j) {
    ptr.low = low
    ptr.high = high
    ptr.i = i
    ptr.j = j
    ptr.pivot = high
  }

  function* partition(low, high) {
    const pivotIndex = high
    const pivot = list.items[pivotIndex]

    syncPartitionPtr(low, high, low - 1, low)
    codeStep(
      [12, 13],
      '选取区间末尾元素作为基准 pivot',
      {low, high, pivot: pivot.value},
    )

    setHighlight(pivot, COLOR_PIVOT)

    let i = low - 1
    syncPartitionPtr(low, high, i, low)
    codeStep(
      [14, 15],
      '初始化 i，遍历 j 从 low 到 high-1',
      {low, high, i, pivot: pivot.value},
    )

    for (let j = low; j < high; j++) {
      setHighlight(pivot, COLOR_PIVOT)
      setHighlight(list.items[j], COLOR_COMPARE)
      if (i >= low) setHighlight(list.items[i], COLOR_BOUNDARY)

      syncPartitionPtr(low, high, i, j)
      codeStep(
        [15, 16],
        '比较 arr[j] 与 pivot，若更小则扩展「小于区」并可能交换',
        {low, high, i, j, pivot: pivot.value, 'arr[j]': list.items[j].value},
      )
      yield STEP_PAUSE

      if (list.items[j].value < pivot.value) {
        i++
        syncPartitionPtr(low, high, i, j)
        if (i !== j) {
          codeStep(
            [17, 18, 19],
            'arr[j] < pivot：i 右移，交换 arr[i] 与 arr[j]',
            {low, high, i, j, pivot: pivot.value},
          )
          yield list.animSwap(i, j, SORT_ANIM_OPTS)
        } else {
          codeStep(
            [17],
            'arr[j] < pivot：i 右移（i 与 j 重合，无需交换）',
            {low, high, i, j, pivot: pivot.value},
          )
        }
      }

      resetHighlight(list.items[j])
      if (i >= low) resetHighlight(list.items[i])
    }

    if (i + 1 !== pivotIndex) {
      setHighlight(pivot, COLOR_PIVOT)
      setHighlight(list.items[i + 1], COLOR_BOUNDARY)
      syncPartitionPtr(low, high, i, high)
      codeStep(
        [20, 21],
        '将 pivot 放到正确位置：交换 arr[i+1] 与 arr[high]',
        {low, high, i, 'i+1': i + 1, pivot: pivot.value},
      )
      yield STEP_PAUSE
      yield list.animSwap(i + 1, pivotIndex, SORT_ANIM_OPTS)
    }

    resetAllHighlights(list)
    const pivotPos = i + 1
    codeStep(
      [22],
      'partition 完成，返回 pivot 的最终下标',
      {low, high, pivot_index: pivotPos},
    )
    return pivotPos
  }

  function* quickSortRange(low, high) {
    ptr.low = low
    ptr.high = high
    if (low >= high) {
      codeStep(
        [3, 4],
        '子区间长度 ≤ 1，无需继续划分',
        {low, high},
      )
      return
    }

    ptr.low = low
    ptr.high = high
    codeStep(
      [5],
      '对当前子区间调用 partition，得到基准位置',
      {low, high},
    )
    const pivotIndex = yield* partition(low, high)

    ptr.low = low
    ptr.high = high
    codeStep(
      [6],
      '递归排序基准左侧子区间',
      {low, high, pivot_index: pivotIndex},
    )
    yield* quickSortRange(low, pivotIndex - 1)

    ptr.low = low
    ptr.high = high
    codeStep(
      [7],
      '递归排序基准右侧子区间',
      {low, high, pivot_index: pivotIndex},
    )
    yield* quickSortRange(pivotIndex + 1, high)
  }

  function* buildAndSort(values) {
    busy = true
    try {
      const spacing = 40
      list = new ArrayList(engine, {
        capacity: values.length,
        position: arrayOrigin(values.length, spacing),
        spacing,
        label: 'Quick Sort',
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

      ptr.low = 0
      ptr.high = values.length - 1
      codeStep(
        [9],
        '从整个数组开始快速排序',
        {low: 0, high: values.length - 1},
      )

      if (values.length > 1) {
        yield* quickSortRange(0, values.length - 1)
      }

      resetAllHighlights(list)
      codeStep(
        [9],
        '排序完成',
        {},
      )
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

  engine._quickSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

