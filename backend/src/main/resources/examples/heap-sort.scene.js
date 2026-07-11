/**
 * 用户场景示例：堆排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Heap, Node, Vector2, DEFAULT_NODE_COLOR} from '../physics/index.js'
import {HEAP_MOUNT_OPTS, INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'heap-sort',
  name: '堆排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '堆排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 15,
  },
}

const INSERT_PAUSE = 0.1
const HIGHLIGHT_PAUSE = 0.8
const READ_PAUSE = 0.5
const POST_SWAP_PAUSE = 0.8
const SETTLE_PAUSE = 0.8
const MAX_COUNT = 15
const HEAP_WIDTH = 220
const HEAP_LEVEL_HEIGHT = 48
const ARRAY_SPACING = 38
/** 数组底缘到堆根之间的垂直间距 */
const HEAP_ARRAY_GAP = 56

/** 数组在上（y 较小），堆根在其下方并向下展开 */
const ARRAY_Y = -88
const HEAP_ORIGIN = new Vector2(0, ARRAY_Y + HEAP_ARRAY_GAP)

const COLOR_SIFT = '#FFD54F'
const COLOR_COMPARE = '#FF7043'
const COLOR_READ_RIGHT = '#4A90D9'
const COLOR_ROOT = '#E85D75'
const COLOR_EXTRACT = '#AB47BC'
const COLOR_SORTED = '#50C878'

const HEAP_SORT_PY = `def heap_sort(arr):
    n = len(arr)
    for i in range(n // 2 - 1, -1, -1):
        heapify(arr, n, i)
    for end in range(n - 1, 0, -1):
        arr[0], arr[end] = arr[end], arr[0]
        heapify(arr, end, 0)


def heapify(arr, size, i):
    while True:
        largest = i
        left = 2 * i + 1
        right = 2 * i + 2
        if left < size and arr[left] > arr[largest]:
            largest = left
        if right < size and arr[right] > arr[largest]:
            largest = right
        if largest == i:
            break
        arr[i], arr[largest] = arr[largest], arr[i]
        i = largest`

function parseValues(raw) {
  return raw.trim().split(/\s+/).map(Number).filter(v => !isNaN(v))
}

function arrayOrigin(count, spacing, y) {
  return new Vector2(-((count - 1) * spacing) / 2, y)
}

function leftIdx(i) {
  return 2 * i + 1
}

function rightIdx(i) {
  return 2 * i + 2
}

function saveColor(node) {
  if (node._heapOriginal == null) node._heapOriginal = node.color
}

function setHighlight(node, color) {
  if (!node) return
  saveColor(node)
  node.color = color
}

function paintSorted(node) {
  if (!node) return
  saveColor(node)
  node._heapSorted = true
  node.color = COLOR_SORTED
}

function restoreValueColor(node) {
  if (!node || node._heapSorted) return
  node.color = DEFAULT_NODE_COLOR
  node._heapOriginal = null
}

function clearHighlight(node) {
  restoreValueColor(node)
}

function resetAllHighlights(nodeList) {
  for (const node of nodeList) {
    if (node && !node._heapSorted) clearHighlight(node)
  }
}

function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}

/**
 * 空格：清空舞台 → 输入数字 → 层序下探建堆 + 数组 → 建大顶堆 → 堆排序。
 */
export function createHeapSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  /** @type {Heap|null} */
  let heap = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {i: -1, left: -1, right: -1, largest: -1, end: -1}

  setCodePanel({source: HEAP_SORT_PY})

  /** @type {Node[]} */
  let arrayNodes = []

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromHeapAndArrayList(heap, list, {centerY: ARRAY_Y})
    pointerBag.addHeapSlot(engine, 'i', () => heap, () => ptr.i, POINTER_Y.slot0)
    pointerBag.addHeapSlot(engine, 'left', () => heap, () => ptr.left, POINTER_Y.slot1, '#64748b')
    pointerBag.addHeapSlot(engine, 'right', () => heap, () => ptr.right, POINTER_Y.slot2, '#4A90D9')
    pointerBag.addHeapSlot(engine, 'largest', () => heap, () => ptr.largest, POINTER_Y.slot3, '#E85D75')
    pointerBag.addArraySlot(engine, 'end', () => list, () => ptr.end, POINTER_Y.slot4, '#AB47BC')
  }

  function syncHeapifyPtr(i, heapSize) {
    const li = leftIdx(i)
    const ri = rightIdx(i)
    ptr.i = i
    ptr.left = li < heapSize ? li : -1
    ptr.right = ri < heapSize ? ri : -1
  }

  function syncArrayNodeRefs() {
    for (let i = 0; i < list.capacity; i++) {
      arrayNodes[i] = list.items[i]
    }
  }

  function* highlightHeapRead(i, heapSize) {
    const li = leftIdx(i)
    const ri = rightIdx(i)

    syncHeapifyPtr(i, heapSize)
    ptr.largest = i

    codeStep(
      [12, 13, 14, 15, 16, 17, 18],
      '比较节点 i 与左右子节点，找出最大值下标',
      {i, size: heapSize, left: li, right: ri},
    )

    setHighlight(heap.items[i], COLOR_SIFT)
    setHighlight(arrayNodes[i], COLOR_SIFT)
    if (li < heapSize) {
      setHighlight(heap.items[li], COLOR_COMPARE)
      setHighlight(arrayNodes[li], COLOR_COMPARE)
    }
    if (ri < heapSize) {
      setHighlight(heap.items[ri], COLOR_READ_RIGHT)
      setHighlight(arrayNodes[ri], COLOR_READ_RIGHT)
    }
    yield READ_PAUSE
  }

  function clearHeapRead(i, heapSize) {
    const li = leftIdx(i)
    const ri = rightIdx(i)
    clearHighlight(heap.items[i])
    clearHighlight(arrayNodes[i])
    if (li < heapSize) {
      clearHighlight(heap.items[li])
      clearHighlight(arrayNodes[li])
    }
    if (ri < heapSize) {
      clearHighlight(heap.items[ri])
      clearHighlight(arrayNodes[ri])
    }
  }

  function* animSwapAt(i, j, colorA = COLOR_SIFT, colorB = COLOR_COMPARE) {
    const ta = heap.items[i]
    const tb = heap.items[j]
    const aa = arrayNodes[i]
    const ab = arrayNodes[j]

    setHighlight(ta, colorA)
    setHighlight(tb, colorB)
    setHighlight(aa, colorA)
    setHighlight(ab, colorB)
    yield HIGHLIGHT_PAUSE

    yield Promise.all([
      heap.animSwap(i, j, SORT_ANIM_OPTS),
      list.animSwap(i, j, SORT_ANIM_OPTS),
    ])
    syncArrayNodeRefs()

    yield POST_SWAP_PAUSE
    restoreValueColor(ta)
    restoreValueColor(tb)
    restoreValueColor(aa)
    restoreValueColor(ab)
  }

  function* heapify(heapSize, i) {
    while (true) {
      const li = leftIdx(i)
      const ri = rightIdx(i)
      let largest = i

      yield* highlightHeapRead(i, heapSize)

      if (li < heapSize && heap.items[li].value > heap.items[largest].value) largest = li
      if (ri < heapSize && heap.items[ri].value > heap.items[largest].value) largest = ri

      ptr.largest = largest

      if (largest === i) {
        clearHeapRead(i, heapSize)
        codeStep([19, 20], '已是堆顶，下沉结束', {i, size: heapSize})
        break
      }

      clearHeapRead(i, heapSize)
      ptr.i = i
      ptr.largest = largest
      codeStep([21, 22], '与较大子节点交换，继续下沉', {i, largest, size: heapSize})
      yield* animSwapAt(i, largest)
      i = largest
      syncHeapifyPtr(i, heapSize)
    }
  }

  function* buildMaxHeap(n) {
    for (let i = Math.floor(n / 2) - 1; i >= 0; i--) {
      resetAllHighlights(heap.items)
      resetAllHighlights(arrayNodes)
      setHighlight(heap.items[i], COLOR_SIFT)
      setHighlight(arrayNodes[i], COLOR_SIFT)
      ptr.i = i
      codeStep([3, 4], '从最后一个非叶节点开始建堆', {i, n})
      yield HIGHLIGHT_PAUSE
      clearHighlight(heap.items[i])
      clearHighlight(arrayNodes[i])
      yield* heapify(n, i)
    }
  }

  function* heapSortExtract(n) {
    for (let end = n - 1; end > 0; end--) {
      ptr.end = end
      codeStep([5, 6], '交换堆顶与末尾，缩小堆规模', {end})
      yield* animSwapAt(0, end, COLOR_ROOT, COLOR_EXTRACT)
      paintSorted(heap.items[end])
      paintSorted(arrayNodes[end])
      yield POST_SWAP_PAUSE * 0.6

      ptr.end = end
      ptr.i = 0
      syncHeapifyPtr(0, end)
      codeStep([7], '对新的堆顶重新下沉恢复大顶堆', {end})
      yield* heapify(end, 0)
    }
    paintSorted(heap.items[0])
    paintSorted(arrayNodes[0])
  }

  function* buildTreeAndArray(values) {
    const n = values.length
    arrayNodes = []

    heap = new Heap(engine, {
      capacity: n,
      position: HEAP_ORIGIN,
      width: HEAP_WIDTH,
      levelHeight: HEAP_LEVEL_HEIGHT,
      label: 'Max-Heap',
    })

    list = new ArrayList(engine, {
      capacity: n,
      position: arrayOrigin(n, ARRAY_SPACING, ARRAY_Y),
      spacing: ARRAY_SPACING,
      label: 'Array (level-order)',
    })

    for (let i = 0; i < n; i++) {
      const arrayNode = new Node(engine, {
        value: values[i],
        index: i,
        position: list.slots[i].transform.position.copy(),
      })
      arrayNodes.push(arrayNode)
      yield list.animSetAt(i, arrayNode, INIT_ANIM_OPTS)

      const treeNode = new Node(engine, {
        value: values[i],
        index: i,
        position: heap.slots[i].transform.position.copy(),
      })
      yield heap.animSetAt(i, treeNode, {...HEAP_MOUNT_OPTS, sling: false})
      yield INSERT_PAUSE
    }
    initSortPointers()
  }

  function* buildAndSort(values) {
    busy = true
    try {
      yield* buildTreeAndArray(values)
      yield SETTLE_PAUSE

      if (values.length > 1) {
        codeStep([3], '建大顶堆', {n: values.length})
        yield* buildMaxHeap(values.length)
        resetAllHighlights(heap.items)
        resetAllHighlights(arrayNodes)
        yield SETTLE_PAUSE * 0.5
        codeStep([5], '逐次取出堆顶完成排序', {n: values.length})
        yield* heapSortExtract(values.length)
        codeStep([5], '排序完成', {})
      } else if (values.length === 1) {
        paintSorted(heap.items[0])
        paintSorted(arrayNodes[0])
      }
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
      heap = null
      arrayNodes = []
      resetCodeStep()
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const values = parseValues(String(raw ?? ''))
      if (values.length === 0) return {ok: false, error: '未识别到有效数字，请用空格分隔输入'}
      if (values.length > MAX_COUNT) {
        return {ok: false, error: `堆排序最多支持 ${MAX_COUNT} 个数字，当前 ${values.length} 个`}
      }
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      list = null
      heap = null
      arrayNodes = []
      resetCodeStep()
      engine.startCoroutine(buildAndSort(values))
      return {ok: true}
    },
  })

  engine._heapSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

