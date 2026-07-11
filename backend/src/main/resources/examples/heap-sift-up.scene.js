/**
 * 用户场景示例：堆插入
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {Heap, Node, Vector2, DEFAULT_NODE_COLOR, heapParentIndex} from '../physics/index.js'
import {HEAP_DESCEND_OPTS, HEAP_MOUNT_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '堆',
  id: 'heap-sift-up',
  name: '堆插入',
  hint: '输入数值并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'heap-values',
    title: '堆插入',
    description: '输入要插入的值（10–99 推荐），空格分隔',
    placeholder: '42 18 65',
    maxCount: 15,
  },
}

const INSERT_GAP = 0.35
const HIGHLIGHT_PAUSE = 0.7
const POST_SWAP_PAUSE = 0.8
const SETTLE_PAUSE = 0.5
const MAX_COUNT = 15
const SPAWN_POS = new Vector2(0, -90)
const HEAP_ORIGIN = new Vector2(0, -32)
const HEAP_WIDTH = 220
const HEAP_LEVEL_HEIGHT = 48

const COLOR_NEW = '#4A90D9'
const COLOR_COMPARE = '#FF7043'
const COLOR_SWAP = '#FFD54F'

const HEAP_SIFT_UP_PY = `def sift_up(heap, i):
    while i > 0:
        parent = (i - 1) // 2
        if heap[i] >= heap[parent]:
            break
        heap[i], heap[parent] = heap[parent], heap[i]
        i = parent


def insert(heap, val):
    heap.append(val)
    sift_up(heap, len(heap) - 1)`

function parseValues(raw) {
  return raw.trim().split(/\s+/).map(Number).filter(v => !isNaN(v) && v >= 1 && v <= 999)
}

function saveColor(node) {
  if (node._baseColor == null) node._baseColor = node.color
}

function setHighlight(node, color) {
  if (!node) return
  saveColor(node)
  node.color = color
}

function restoreColor(node) {
  if (!node) return
  if (node._baseColor != null) {
    node.color = node._baseColor
    node._baseColor = null
  } else {
    node.color = DEFAULT_NODE_COLOR
  }
}

function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}

/**
 * 空格：输入数字 → 逐个插入最小堆（层序 sift-up）。
 */
export function createHeapSiftUpScene(engine) {
  /** @type {Heap|null} */
  let heap = null
  let nextIndex = 0
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {i: -1, parent: -1}

  setCodePanel({source: HEAP_SIFT_UP_PY})

  function initHeapPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromHeap(heap)
    pointerBag.addHeapSlot(engine, 'i', () => heap, () => ptr.i, POINTER_Y.slot0)
    pointerBag.addHeapSlot(engine, 'parent', () => heap, () => ptr.parent, POINTER_Y.slot1, '#64748b')
  }

  function* buildInitial(values) {
    busy = true
    try {
      heap = new Heap(engine, {
        capacity: MAX_COUNT,
        position: HEAP_ORIGIN,
        width: HEAP_WIDTH,
        levelHeight: HEAP_LEVEL_HEIGHT,
        label: 'Min-Heap (sift-up)',
      })
      initHeapPointers()

      for (let i = 0; i < values.length; i++) {
        codeStep([11], `插入第 ${i + 1} 个值`, {val: values[i], index: i})
        yield* insertOne(values[i], i === 0)
        if (i < values.length - 1) yield INSERT_GAP
      }
      yield SETTLE_PAUSE
      codeStep([11], '建堆完成', {})
    } finally {
      busy = false
    }
  }

  function* insertOne(value, isFirst) {
    const index = nextIndex++
    const node = new Node(engine, {
      value,
      index,
      position: isFirst ? heap.slots[0].transform.position.copy() : SPAWN_POS.copy(),
    })

    setHighlight(node, COLOR_NEW)
    ptr.i = index
    ptr.parent = index > 0 ? heapParentIndex(index) : -1
    codeStep([10, 11], '新值追加到堆尾', {val: value, index})
    yield heap.animDescendAndMount(index, node, HEAP_DESCEND_OPTS, HEAP_MOUNT_OPTS)
    restoreColor(node)
    yield* siftUp(index)
  }

  function* animSwapAt(i, j) {
    const a = heap.items[i]
    const b = heap.items[j]

    setHighlight(a, COLOR_SWAP)
    setHighlight(b, COLOR_COMPARE)
    ptr.i = i
    ptr.parent = j
    codeStep([6, 7], '子节点更小，与父节点交换', {i, parent: j})
    yield HIGHLIGHT_PAUSE

    yield heap.animSwap(i, j, SORT_ANIM_OPTS)

    yield POST_SWAP_PAUSE
    restoreColor(a)
    restoreColor(b)
  }

  function* siftUp(i) {
    ptr.i = i
    ptr.parent = i > 0 ? heapParentIndex(i) : -1
    while (i > 0) {
      const p = heapParentIndex(i)
      const child = heap.items[i]
      const parent = heap.items[p]
      ptr.i = i
      ptr.parent = p
      codeStep(
        [2, 3, 4, 5],
        '与父节点比较，若更小则上浮',
        {i, parent: p, 'heap[i]': child?.value, 'heap[parent]': parent?.value},
      )
      if (!child || !parent || child.value >= parent.value) {
        codeStep([5], '已满足最小堆性质，上浮结束', {i, parent: p})
        break
      }

      yield* animSwapAt(i, p)
      i = p
      ptr.i = i
      ptr.parent = i > 0 ? heapParentIndex(i) : -1
    }
  }

  registerSceneApi(engine, {
    isBusy: () => busy,
    stop() {
      busy = false
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      heap = null
      nextIndex = 0
      resetCodeStep()
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const values = parseValues(String(raw ?? ''))
      if (values.length === 0) return {ok: false, error: '未识别到有效值，请输入 1–999 之间的整数'}
      if (values.length > MAX_COUNT) {
        return {ok: false, error: `最多 ${MAX_COUNT} 个值，当前 ${values.length} 个`}
      }
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      heap = null
      nextIndex = 0
      resetCodeStep()
      engine.startCoroutine(buildInitial(values))
      return {ok: true}
    },
  })

  engine._heapSiftUpCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

