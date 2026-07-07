/**
 * 用户场景示例：归并排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, Node, Vector2, isAtPoint} from '../physics/index.js'
import {INIT_ANIM_OPTS, SORT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'merge',
  name: '归并排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '归并排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
}

const INSERT_PAUSE = 0.12
const COPY_PAUSE = 0.08
const STEP_PAUSE = 0.35
const MERGE_PAUSE = 0.45
const SETTLE_PAUSE = 0.4
const MAX_COUNT = 24
const MAIN_Y = -28
const SUB_DROP = 2.2

/** 左半段 / 右半段（蓝色系，深浅区分） */
const COLOR_GROUP_LEFT = '#7EB6FF'
const COLOR_GROUP_RIGHT = '#2563EB'
/** 归并双指针：高对比强调色 */
const COLOR_HEAD_LEFT = '#FFD54F'
const COLOR_HEAD_RIGHT = '#FF7043'
const COLOR_TARGET = '#AB47BC'

const MERGE_SORT_PY = `def merge_sort(arr):
    def sort_range(lo, hi):
        if lo >= hi:
            return
        mid = (lo + hi) // 2
        sort_range(lo, mid)
        sort_range(mid + 1, hi)
        merge(arr, lo, mid, hi)

    sort_range(0, len(arr) - 1)


def merge(arr, lo, mid, hi):
    left = arr[lo:mid + 1]
    right = arr[mid + 1:hi + 1]
    i = j = 0
    k = lo
    while i < len(left) and j < len(right):
        if left[i] <= right[j]:
            arr[k] = left[i]
            i += 1
        else:
            arr[k] = right[j]
            j += 1
        k += 1
    while i < len(left):
        arr[k] = left[i]
        i += 1
        k += 1
    while j < len(right):
        arr[k] = right[j]
        j += 1
        k += 1`

function parseValues(raw) {
  return raw.trim().split(/\s+/).map(Number).filter(v => !isNaN(v))
}

function arrayOrigin(count, spacing, y) {
  return new Vector2(-((count - 1) * spacing) / 2, y)
}

/** 横向子数组与主数组对应槽位 x 对齐，整体下移到主数组下方 */
function mergeSubArrayOrigins(mainList, lo, mid) {
  const dropY = mainList.spacing * SUB_DROP
  return {
    left: mainList.slots[lo].transform.position.add(new Vector2(0, dropY)),
    right: mainList.slots[mid + 1].transform.position.add(new Vector2(0, dropY)),
  }
}

function saveColor(node) {
  if (node._mergeOriginal == null) node._mergeOriginal = node.color
}

function paintGroup(node, groupColor) {
  if (!node) return
  saveColor(node)
  node._mergeGroupColor = groupColor
  node.color = groupColor
}

function applyGroupColor(node) {
  if (node?._mergeGroupColor) node.color = node._mergeGroupColor
}

function setHead(node, headColor) {
  if (!node) return
  node.color = headColor
}

function clearMergeStyle(node) {
  if (!node) return
  if (node._mergeOriginal != null) {
    node.color = node._mergeOriginal
    node._mergeOriginal = null
  }
  node._mergeGroupColor = null
}

function resetAllHighlights(...lists) {
  for (const list of lists) {
    if (!list) continue
    for (const item of list.items) {
      if (item) clearMergeStyle(item)
    }
  }
}

function paintGroupRange(lo, mid, hi, source) {
  for (let idx = lo; idx <= mid; idx++) paintGroup(source.items[idx], COLOR_GROUP_LEFT)
  for (let idx = mid + 1; idx <= hi; idx++) paintGroup(source.items[idx], COLOR_GROUP_RIGHT)
}

function refreshSubGroupColors(leftArr, rightArr, midLeft) {
  for (let i = 0; i <= midLeft; i++) applyGroupColor(leftArr.items[i])
  for (let j = 0; j < rightArr.capacity; j++) applyGroupColor(rightArr.items[j])
}

function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}

function waitUntilSettled(...lists) {
  return function* () {
    for (;;) {
      let settled = true
      for (const list of lists) {
        if (!list) continue
        for (let i = 0; i < list.capacity; i++) {
          const item = list.items[i]
          if (item && !isAtPoint(list.slots[i], item)) {
            settled = false
            break
          }
        }
        if (!settled) break
      }
      if (settled) return
      yield
    }
  }
}

/**
 * 空格：清空舞台 → 输入数字 → 主数组逐个插入 → 归并排序（子序列抽入横向辅列再合并）。
 */
export function createMergeSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  /** @type {ArrayList|null} */
  let leftArrRef = null
  /** @type {ArrayList|null} */
  let rightArrRef = null
  const ptr = {lo: -1, hi: -1, mid: -1, i: -1, j: -1, k: -1}

  setCodePanel({source: MERGE_SORT_PY})

  function initSortPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromArrayList(list, {centerY: list.transform.position.y - 32})
    pointerBag.addArraySlot(engine, 'lo', () => list, () => ptr.lo, POINTER_Y.slot0)
    pointerBag.addArraySlot(engine, 'hi', () => list, () => ptr.hi, POINTER_Y.slot1, '#64748b')
    pointerBag.addArraySlot(engine, 'mid', () => list, () => ptr.mid, POINTER_Y.slot2)
    pointerBag.addArraySlot(engine, 'i', () => leftArrRef, () => ptr.i, POINTER_Y.slot3, '#FFD54F')
    pointerBag.addArraySlot(engine, 'j', () => rightArrRef, () => ptr.j, POINTER_Y.slot4, '#FF7043')
    pointerBag.addArraySlot(engine, 'k', () => list, () => ptr.k, POINTER_Y.slot5)
  }

  function syncRangePtr(lo, hi, mid = -1) {
    ptr.lo = lo
    ptr.hi = hi
    ptr.mid = mid
  }

  function showMergeHeads(leftArr, i, rightArr, j, midLeft) {
    refreshSubGroupColors(leftArr, rightArr, midLeft)
    setHead(leftArr.items[i], COLOR_HEAD_LEFT)
    setHead(rightArr.items[j], COLOR_HEAD_RIGHT)
  }

  function* extractToSubArray(mainIdx, subArr, subIdx, groupColor) {
    const node = list.items[mainIdx]
    if (!node) return
    yield list.animRemoveAt(mainIdx, {shift: false})
    yield subArr.animSetAt(subIdx, node, SORT_ANIM_OPTS)
    paintGroup(node, groupColor)
    yield COPY_PAUSE
  }

  function* flushSubPointer(subArr, from, k, end, headColor) {
    while (from <= end) {
      const node = subArr.items[from]
      if (!node) {
        from++
        continue
      }
      applyGroupColor(node)
      setHead(node, headColor)
      yield STEP_PAUSE * 0.5
      yield subArr.animRemoveAt(from, {shift: false})
      setHead(node, COLOR_TARGET)
      yield list.animSetAt(k, node, SORT_ANIM_OPTS)
      clearMergeStyle(node)
      from++
      k++
      yield COPY_PAUSE
    }
    return k
  }

  function* merge(lo, mid, hi) {
    const leftLen = mid - lo + 1
    const rightLen = hi - mid
    const spacing = list.spacing
    const {left: leftPos, right: rightPos} = mergeSubArrayOrigins(list, lo, mid)

    const leftArr = new ArrayList(engine, {
      capacity: leftLen,
      position: leftPos,
      spacing,
      label: `L [${lo}..${mid}]`,
      slotColor: '#c5dafb',
      color: '#5b8def',
    })

    const rightArr = new ArrayList(engine, {
      capacity: rightLen,
      position: rightPos,
      spacing,
      label: `R [${mid + 1}..${hi}]`,
      slotColor: '#b8ccf5',
      color: '#2563EB',
    })

    try {
      list.label = `Merge Sort · merge [${lo}..${hi}]`

      paintGroupRange(lo, mid, hi, list)
      syncRangePtr(lo, hi, mid)
      ptr.i = -1
      ptr.j = -1
      ptr.k = lo
      codeStep([13, 14, 15], '将左右子段复制到临时数组', {lo, mid, hi})
      yield MERGE_PAUSE

      for (let k = 0; k < leftLen; k++) {
        yield* extractToSubArray(lo + k, leftArr, k, COLOR_GROUP_LEFT)
      }
      for (let k = 0; k < rightLen; k++) {
        yield* extractToSubArray(mid + 1 + k, rightArr, k, COLOR_GROUP_RIGHT)
      }

      let i = 0
      let j = 0
      let k = lo
      const midLeft = leftLen - 1

      leftArrRef = leftArr
      rightArrRef = rightArr
      ptr.i = i
      ptr.j = j
      ptr.k = k

      while (i <= midLeft && j < rightLen) {
        showMergeHeads(leftArr, i, rightArr, j, midLeft)
        ptr.i = i
        ptr.j = j
        ptr.k = k
        codeStep(
          [18, 19, 20, 22, 23, 24, 25],
          '比较左右队首，取较小者写回主数组',
          {lo, mid, hi, i, j, k},
        )
        yield STEP_PAUSE

        const left = leftArr.items[i]
        const right = rightArr.items[j]
        const takeLeft = left.value <= right.value
        const node = takeLeft ? left : right
        const from = takeLeft ? i : j
        const subArr = takeLeft ? leftArr : rightArr

        yield subArr.animRemoveAt(from, {shift: false})
        setHead(node, COLOR_TARGET)
        yield list.animSetAt(k, node, SORT_ANIM_OPTS)
        clearMergeStyle(node)

        if (takeLeft) i++
        else j++
        k++
      }

      k = yield* flushSubPointer(leftArr, i, k, midLeft, COLOR_HEAD_LEFT)
      ptr.k = k
      codeStep([26, 27, 28, 29], '将左半剩余元素依次写回', {lo, mid, hi, k})
      yield* flushSubPointer(rightArr, j, k, rightLen - 1, COLOR_HEAD_RIGHT)
      ptr.k = k
      codeStep([30, 31, 32, 33], '将右半剩余元素依次写回', {lo, mid, hi, k})

      list.label = 'Merge Sort'
      resetAllHighlights(list, leftArr, rightArr)
    } finally {
      leftArrRef = null
      rightArrRef = null
      ptr.i = -1
      ptr.j = -1
      engine.destroyGameObject(leftArr)
      engine.destroyGameObject(rightArr)
    }
  }

  function* mergeSortRange(lo, hi) {
    syncRangePtr(lo, hi)
    if (lo >= hi) {
      codeStep([3, 4], '子区间长度 ≤ 1，无需继续归并', {lo, hi})
      return
    }
    const mid = Math.floor((lo + hi) / 2)
    syncRangePtr(lo, hi, mid)
    codeStep([5], '计算中点 mid', {lo, hi, mid})
    yield* mergeSortRange(lo, mid)
    syncRangePtr(lo, hi, mid)
    codeStep([6], '递归排序左半区间', {lo, mid, hi})
    yield* mergeSortRange(mid + 1, hi)
    syncRangePtr(lo, hi, mid)
    codeStep([7], '递归排序右半区间', {lo, mid, hi})
    codeStep([8], '合并两个已排序子数组', {lo, mid, hi})
    yield* merge(lo, mid, hi)
  }

  function* buildAndSort(values) {
    busy = true
    try {
      const spacing = 40
      const n = values.length

      list = new ArrayList(engine, {
        capacity: n,
        position: arrayOrigin(n, spacing, MAIN_Y),
        spacing,
        label: 'Merge Sort',
      })
      initSortPointers()

      for (let i = 0; i < n; i++) {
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

      if (n > 1) {
        syncRangePtr(0, n - 1)
        codeStep([10], '从整个数组开始归并排序', {lo: 0, hi: n - 1})
        yield* mergeSortRange(0, n - 1)
      }

      resetAllHighlights(list)
      codeStep([10], '排序完成', {})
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
      leftArrRef = null
      rightArrRef = null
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
      leftArrRef = null
      rightArrRef = null
      clearStage(engine)
      list = null
      resetCodeStep()
      engine.startCoroutine(buildAndSort(values))
      return {ok: true}
    },
  })

  engine._mergeSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

