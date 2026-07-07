/**
 * 用户场景示例：希尔排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2, isAtPoint} from '../physics/index.js'
import {INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'shell',
  name: '希尔排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '希尔排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}

const INSERT_PAUSE = 0.12
const STEP_PAUSE = 0.35
const GAP_PAUSE = 0.5
const SETTLE_PAUSE = 0.4
const MAX_COUNT = 24

const COLOR_KEY = '#E85D75'
const COLOR_COMPARE = '#F5A623'
const COLOR_GAP = '#9B59B6'

const SHELL_SORT_PY = `def shell_sort(arr):
    n = len(arr)
    gap = n // 2
    while gap > 0:
        for i in range(gap, n):
            j = i
            while j >= gap and arr[j - gap] > arr[j]:
                arr[j - gap], arr[j] = arr[j], arr[j - gap]
                j -= gap
        gap //= 2`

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
 * 空格：清空舞台 → 输入数字 → 逐个插入数组 → 希尔排序。
 */
export function createShellSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {i: -1, j: -1}

  setCodePanel({source: SHELL_SORT_PY})

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromArrayList(list)
    pointerBag.addArraySlot(engine, 'i', () => list, () => ptr.i, POINTER_Y.slot0)
    pointerBag.addArraySlot(engine, 'j', () => list, () => ptr.j, POINTER_Y.slot1, '#64748b')
  }

  function* highlightGapGroups(gap) {
    codeStep([4], `当前间隔 gap=${gap}，高亮同组元素`, {gap})
    for (let start = 0; start < gap; start++) {
      for (let idx = start; idx < list.capacity; idx += gap) {
        setHighlight(list.items[idx], COLOR_GAP)
      }
    }
    yield GAP_PAUSE
    resetAllHighlights(list)
  }

  function* shellSort() {
    const n = list.capacity
    for (let gap = Math.floor(n / 2); gap > 0; gap = Math.floor(gap / 2)) {
      list.label = `Shell Sort (gap=${gap})`
      yield* highlightGapGroups(gap)

      for (let i = gap; i < n; i++) {
        let j = i
        setHighlight(list.items[j], COLOR_KEY)

        ptr.i = i
        ptr.j = j
        codeStep([5, 6], '对间隔为 gap 的子序列做插入排序', {gap, i, j})
        yield STEP_PAUSE

        while (j >= gap) {
          setHighlight(list.items[j], COLOR_KEY)
          setHighlight(list.items[j - gap], COLOR_COMPARE)

          ptr.i = i
          ptr.j = j
          codeStep(
            [7],
            '比较 arr[j-gap] 与 arr[j]，若前者更大则交换',
            {gap, i, j, 'arr[j-gap]': list.items[j - gap].value, 'arr[j]': list.items[j].value},
          )
          yield STEP_PAUSE
          if (list.items[j - gap].value <= list.items[j].value) break

          ptr.i = i
          ptr.j = j
          codeStep([8, 9], '交换并沿 gap 间隔继续前移', {gap, i, j})
          yield list.animSwap(j - gap, j, SORT_ANIM_OPTS)
          j -= gap
        }

        resetAllHighlights(list)
      }

      if (gap === 1) break
      codeStep([10], '缩小间隔，继续下一轮', {gap, 'gap//2': Math.floor(gap / 2)})
    }

    list.label = 'Shell Sort'
    codeStep([4], '排序完成', {})
  }

  function* buildAndSort(values) {
    busy = true
    try {
      const spacing = 40
      list = new ArrayList(engine, {
        capacity: values.length,
        position: arrayOrigin(values.length, spacing),
        spacing,
        label: 'Shell Sort',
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

      codeStep([3], '初始化间隔为 n//2', {n: values.length, gap: Math.floor(values.length / 2)})

      if (values.length > 1) {
        yield* shellSort()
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

  engine._shellSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

