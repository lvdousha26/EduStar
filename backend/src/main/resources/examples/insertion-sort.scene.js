/**
 * 用户场景示例：插入排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2, isAtPoint} from '../physics/index.js'
import {INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'insertion',
  name: '插入排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '插入排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}

const INSERT_PAUSE = 0.12
const STEP_PAUSE = 0.35
const SETTLE_PAUSE = 0.4
const MAX_COUNT = 24

const COLOR_KEY = '#E85D75'
const COLOR_COMPARE = '#F5A623'
const COLOR_SORTED = '#50C878'

const INSERTION_SORT_PY = `def insertion_sort(arr):
    for i in range(1, len(arr)):
        j = i
        while j > 0 and arr[j - 1] > arr[j]:
            arr[j - 1], arr[j] = arr[j], arr[j - 1]
            j -= 1`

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
 * 空格：清空舞台 → 输入数字 → 逐个插入数组 → 插入排序。
 */
export function createInsertionSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {i: -1, j: -1}

  setCodePanel({source: INSERTION_SORT_PY})

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromArrayList(list)
    pointerBag.addArraySlot(engine, 'i', () => list, () => ptr.i, POINTER_Y.slot0)
    pointerBag.addArraySlot(engine, 'j', () => list, () => ptr.j, POINTER_Y.slot1, '#64748b')
  }

  function* insertionSort() {
    const n = list.capacity
    for (let i = 1; i < n; i++) {
      for (let k = 0; k < i; k++) {
        setHighlight(list.items[k], COLOR_SORTED)
      }

      let j = i
      setHighlight(list.items[j], COLOR_KEY)

      ptr.i = i
      ptr.j = j
      codeStep([2, 3], '取出第 i 个元素，向前插入已排序区间', {i, j})
      yield STEP_PAUSE

      while (j > 0) {
        setHighlight(list.items[j], COLOR_KEY)
        setHighlight(list.items[j - 1], COLOR_COMPARE)

        ptr.i = i
        ptr.j = j
        codeStep(
          [4],
          '比较 arr[j-1] 与 arr[j]，若前者更大则交换并继续前移',
          {i, j, 'arr[j-1]': list.items[j - 1].value, 'arr[j]': list.items[j].value},
        )
        yield STEP_PAUSE
        if (list.items[j - 1].value <= list.items[j].value) break

        ptr.i = i
        ptr.j = j
        codeStep([5, 6], '交换 arr[j-1] 与 arr[j]，j 左移', {i, j})
        yield list.animSwap(j - 1, j, SORT_ANIM_OPTS)
        j--
      }

      resetAllHighlights(list)
    }
    codeStep([2], '排序完成', {})
  }

  function* buildAndSort(values) {
    busy = true
    try {
      const spacing = 40
      list = new ArrayList(engine, {
        capacity: values.length,
        position: arrayOrigin(values.length, spacing),
        spacing,
        label: 'Insertion Sort',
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
        yield* insertionSort()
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

  engine._insertionSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

