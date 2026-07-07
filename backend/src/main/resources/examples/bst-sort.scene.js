/**
 * 用户场景示例：二叉排序树排序
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {ArrayList, BstTree, Node, Vector2, DEFAULT_NODE_COLOR} from '../physics/index.js'
import {HEAP_DESCEND_OPTS, HEAP_MOUNT_OPTS, INIT_ANIM_OPTS} from './sortAnimOptions.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '排序',
  id: 'bst-sort',
  name: '二叉排序树排序',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'numbers',
    title: '二叉排序树排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 12,
  },
}

const INSERT_GAP = 0.35
const SLIDE_PAUSE = 0.25
const COMPARE_PAUSE = 0.55
const VISIT_PAUSE = 0.45
const SETTLE_PAUSE = 0.6
const MAX_COUNT = 12
const ARRAY_SPACING = 38
const ARRAY_BST_GAP = 56
const BST_WIDTH = 220
const BST_LEVEL_HEIGHT = 48

const SLIDE_OPTS = {steps: 14, stepDelay: 0.022}

/** 读写头：slot 0 初始在树正上方 */
const READ_HEAD = new Vector2(0, -ARRAY_BST_GAP)
const BST_ORIGIN = new Vector2(0, 0)

const COLOR_NEW = '#4A90D9'
const COLOR_COMPARE = '#FF7043'
const COLOR_LEFT = '#4A90D9'
const COLOR_RIGHT = '#E85D75'
const COLOR_VISIT = '#FFD54F'
const COLOR_SORTED = '#50C878'

const BST_SORT_PY = `class TreeNode:
    def __init__(self, val):
        self.val = val
        self.left = None
        self.right = None


def bst_insert(root, val):
    if root is None:
        return TreeNode(val)
    if val < root.val:
        root.left = bst_insert(root.left, val)
    else:
        root.right = bst_insert(root.right, val)
    return root


def inorder(root, out):
    if root is None:
        return
    inorder(root.left, out)
    out.append(root.val)
    inorder(root.right, out)


def bst_sort(arr):
    root = None
    for val in arr:
        root = bst_insert(root, val)
    result = []
    inorder(root, result)
    return result`

function parseValues(raw) {
  return raw.trim().split(/\s+/).map(Number).filter(v => !isNaN(v))
}

function arrayCenterOrigin(count, spacing, y) {
  return new Vector2(-((count - 1) * spacing) / 2, y)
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
 * 空格：输入数字 → 逐个从读写头插入 BST → 数组整体左移 → 中序写回同一数组。
 */
export function createBstSortScene(engine) {
  /** @type {ArrayList|null} */
  let list = null
  /** @type {BstTree|null} */
  let bst = null
  let headSlot = 0
  let busy = false
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {parent: null, root: null, out_idx: -1}

  setCodePanel({source: BST_SORT_PY})

  function syncRootPtr() {
    ptr.root = bst?.root?.node ?? null
  }

  function initBstPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromBstAndArrayList(bst, list)
    pointerBag.addTarget(engine, 'parent', () => ptr.parent, POINTER_Y.slot0)
    pointerBag.addTarget(engine, 'root', () => ptr.root, POINTER_Y.slot1, '#64748b')
    pointerBag.addArraySlot(engine, 'out_idx', () => list, () => ptr.out_idx, POINTER_Y.slot2, '#50C878')
  }

  function* insertAtHead(isFirst) {
    const node = list.items[headSlot]
    if (!node) return

    yield list.animRemoveAt(headSlot, {shift: false})
    setHighlight(node, COLOR_NEW)

    if (isFirst) {
      ptr.parent = null
      ptr.root = null
      codeStep([9, 10], '空树，新建根节点', {val: node.value})
      yield bst.animMountRoot(node, HEAP_MOUNT_OPTS)
      syncRootPtr()
    } else {
      const plan = bst.planInsert(node.value)
      if (plan.overflow) {
        alert('树过高，当前输入顺序导致层序下标溢出，请换一组数字或减少个数')
        return
      }

      for (const step of plan.path) {
        setHighlight(step.from.node, COLOR_COMPARE)
        setHighlight(node, step.side === 'left' ? COLOR_LEFT : COLOR_RIGHT)
        ptr.parent = step.from.node
        codeStep(
          [11, 12],
          '沿 BST 向下查找插入位置',
          {val: node.value, parent: step.from.node.value, side: step.side},
        )
        yield COMPARE_PAUSE
        bst.setDescentGuide(step.from.slot, node)
        yield bst.animDescendStep(step.from, node, step.side, HEAP_DESCEND_OPTS)
        restoreColor(step.from.node)
        restoreColor(node)
      }

      setHighlight(plan.parent.node, COLOR_COMPARE)
      ptr.parent = plan.parent.node
      codeStep(
        [13, 14],
        '挂接新叶子，插入新节点',
        {val: node.value, parent: plan.parent.node.value, side: plan.side},
      )
      yield COMPARE_PAUSE
      restoreColor(plan.parent.node)

      yield bst.animMountChild(plan.parent, plan.side, plan.targetIndex, node, HEAP_MOUNT_OPTS)
    }

    restoreColor(node)
    headSlot++

    if (list.size() > 0) {
      yield list.animSlideBy(new Vector2(-list.spacing, 0), SLIDE_OPTS)
      yield SLIDE_PAUSE
    }
  }

  function* centerArrayForOutput() {
    if (!list) return
    const target = arrayCenterOrigin(list.capacity, list.spacing, READ_HEAD.y)
    const offset = target.sub(list.transform.position)
    if (offset.x !== 0 || offset.y !== 0) {
      yield list.animSlideBy(offset, SLIDE_OPTS)
    }
  }

  function* inorder(entry, outIdx) {
    if (!entry) return outIdx

    outIdx = yield* inorder(entry.left, outIdx)

    setHighlight(entry.node, COLOR_VISIT)
    ptr.root = entry.node
    ptr.out_idx = outIdx
    codeStep([21, 22, 23], '中序遍历：访问当前节点并写入输出', {val: entry.node.value, out_idx: outIdx})
    yield VISIT_PAUSE

    const outNode = new Node(engine, {
      value: entry.node.value,
      index: outIdx,
      position: list.slots[outIdx].transform.position.copy(),
    })
    setHighlight(outNode, COLOR_SORTED)
    yield list.animSetAt(outIdx, outNode, INIT_ANIM_OPTS)
    restoreColor(entry.node)
    outIdx++

    outIdx = yield* inorder(entry.right, outIdx)
    return outIdx
  }

  function* buildArray(values) {
    const n = values.length
    headSlot = 0

    list = new ArrayList(engine, {
      capacity: n,
      position: READ_HEAD.copy(),
      spacing: ARRAY_SPACING,
      label: 'Array',
    })

    for (let i = 0; i < n; i++) {
      const node = new Node(engine, {
        value: values[i],
        index: i,
        position: list.slots[i].transform.position.copy(),
      })
      yield list.animSetAt(i, node, INIT_ANIM_OPTS)
      yield INSERT_GAP * 0.35
    }
  }

  function* buildAndSort(values) {
    busy = true
    try {
      yield* buildArray(values)
      yield SETTLE_PAUSE

      bst = new BstTree(engine, {
        position: BST_ORIGIN,
        width: BST_WIDTH,
        levelHeight: BST_LEVEL_HEIGHT,
        label: 'BST',
      })
      initBstPointers()

      for (let i = 0; i < values.length; i++) {
        codeStep([28, 29], '依次将每个值插入 BST', {val: values[i], index: i})
        yield* insertAtHead(i === 0)
        if (i < values.length - 1) yield INSERT_GAP
      }
      yield SETTLE_PAUSE

      pointerBag?.refreshAnchor()

      yield* centerArrayForOutput()
      yield SETTLE_PAUSE * 0.5

      pointerBag?.refreshAnchor()

      list.label = 'Sorted (in-order)'
      ptr.parent = null
      codeStep([30, 31], '中序遍历 BST，得到有序序列', {})
      yield* inorder(bst.root, 0)
      codeStep([31], '排序完成', {})
      yield SETTLE_PAUSE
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
      bst = null
      headSlot = 0
      resetCodeStep()
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const values = parseValues(String(raw ?? ''))
      if (values.length === 0) return {ok: false, error: '未识别到有效数字，请用空格分隔输入'}
      if (values.length > MAX_COUNT) {
        return {ok: false, error: `二叉排序树排序最多支持 ${MAX_COUNT} 个数字，当前 ${values.length} 个`}
      }
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      list = null
      bst = null
      headSlot = 0
      resetCodeStep()
      engine.startCoroutine(buildAndSort(values))
      return {ok: true}
    },
  })

  engine._bstSortCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

