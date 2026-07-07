/**
 * 用户场景示例：唯一路径 DP
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {Array2D, Node, Vector2, animSlingToPoint, isAtPoint} from '../physics/index.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '算法',
  id: 'dp',
  name: '唯一路径 DP',
  hint: '设置网格尺寸并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'grid',
    title: '唯一路径 DP',
    description: '设置网格尺寸后演示填表过程',
    defaultRows: 4,
    defaultCols: 5,
    maxRows: 6,
    maxCols: 8,
  },
}

const STEP_PAUSE = 0.45
const MERGE_PAUSE = 0.55
const SETTLE_PAUSE = 0.35
const MAX_ROWS = 6
const MAX_COLS = 8

const COLOR_FROM_TOP = '#50C878'
const COLOR_FROM_LEFT = '#4A90D9'
const COLOR_RESULT = '#AB47BC'

const UNIQUE_PATHS_PY = `def unique_paths(m, n):
    dp = [[0] * n for _ in range(m)]
    dp[0][0] = 1
    for r in range(m):
        for c in range(n):
            if r == 0 and c == 0:
                continue
            if r == 0:
                dp[r][c] = dp[r][c - 1]
            elif c == 0:
                dp[r][c] = dp[r - 1][c]
            else:
                dp[r][c] = dp[r - 1][c] + dp[r][c - 1]
    return dp[m - 1][n - 1]`

const DP_ANIM_OPTS = {
  slingStiffness: 480,
  linkStiffness: 380,
  damping: 10,
  softZone: 5,
  maxForce: 18000,
}

function gridOrigin(rows, cols, spacing) {
  return new Vector2(-((cols - 1) * spacing) / 2, -((rows - 1) * spacing) / 2)
}

function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}

function waitUntilSettled(grid) {
  return function* () {
    for (;;) {
      let settled = true
      for (let row = 0; row < grid.rows; row++) {
        for (let col = 0; col < grid.cols; col++) {
          const item = grid.items[row][col]
          if (item && !isAtPoint(grid.slots[row][col], item)) {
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
 * 网格唯一路径 DP：dp[r][c] = 从 (0,0) 到 (r,c) 的路径数。
 * 转移：dp[r][c] = dp[r-1][c] + dp[r][c-1]（上方 + 左方）。
 *
 * 每个格子的填表动画：
 * 1. 复制来源格节点
 * 2. 建立到目标槽的弹簧链接并甩动到位
 * 3. 销毁副本，在目标格创建结果节点
 */
export function createDpScene(engine) {
  /** @type {Array2D|null} */
  let grid = null
  let busy = false
  let nodeSerial = 0
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {r: -1, c: -1}

  setCodePanel({source: UNIQUE_PATHS_PY})

  function initGridPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromGrid(grid)
    pointerBag.addGridSlot(engine, 'r', () => grid, () => ptr.r, () => ptr.c, POINTER_Y.slot0)
    pointerBag.addGridSlot(engine, 'c', () => grid, () => ptr.r, () => ptr.c, POINTER_Y.slot1, '#64748b')
  }

  function syncCellPtr(row, col) {
    ptr.r = row
    ptr.c = col
  }

  function spawnNode(value, position, color) {
    const node = new Node(engine, {
      value,
      index: nodeSerial++,
      position,
    })
    if (color) node.color = color
    return node
  }

  /** 在来源格槽位复制节点，与原节点重合，表现「从这取值而来」 */
  function cloneFromCell(srcRow, srcCol, color) {
    const src = grid.slots[srcRow][srcCol].transform.position
    const value = grid.get(srcRow, srcCol).value
    return spawnNode(value, src.copy(), color)
  }

  /** 在目标格直接创建并挂载结果节点（不再从上方甩入） */
  function* placeResultAt(row, col, resultValue) {
    const slot = grid.slots[row][col]
    const result = spawnNode(resultValue, slot.transform.position.copy(), COLOR_RESULT)
    yield grid.animSetAt(row, col, result, {...DP_ANIM_OPTS, sling: false})
    yield STEP_PAUSE
  }

  /** 单来源：复制 → 链接甩入 → 销毁副本 → 写入结果 */
  function* animFillFromOne(row, col, srcRow, srcCol, resultValue, copyColor) {
    const slot = grid.slots[row][col]
    const copy = cloneFromCell(srcRow, srcCol, copyColor)

    yield MERGE_PAUSE
    yield animSlingToPoint(slot, copy, DP_ANIM_OPTS)

    copy.destroy()
    yield* placeResultAt(row, col, resultValue)
  }

  /** 双来源：复制两格 → 并行链接甩入 → 销毁副本 → 写入求和结果 */
  function* animFillFromTwo(row, col, topRow, leftCol, resultValue) {
    const slot = grid.slots[row][col]
    const copyTop = cloneFromCell(topRow, col, COLOR_FROM_TOP)
    const copyLeft = cloneFromCell(row, leftCol, COLOR_FROM_LEFT)

    yield MERGE_PAUSE
    yield Promise.all([
      animSlingToPoint(slot, copyTop, DP_ANIM_OPTS),
      animSlingToPoint(slot, copyLeft, DP_ANIM_OPTS),
    ])

    copyTop.destroy()
    copyLeft.destroy()

    yield* placeResultAt(row, col, resultValue)
  }

  function* runUniquePaths(rows, cols) {
    busy = true
    try {
      const spacing = 40
      grid = new Array2D(engine, {
        rows,
        cols,
        position: gridOrigin(rows, cols, spacing),
        spacing,
        label: 'Unique Paths DP',
      })
      initGridPointers()

      /** @type {number[][]} */
      const dp = Array.from({length: rows}, () => new Array(cols).fill(0))

      for (let row = 0; row < rows; row++) {
        for (let col = 0; col < cols; col++) {
          grid.label = `Unique Paths · dp[${row}][${col}]`
          syncCellPtr(row, col)

          if (row === 0 && col === 0) {
            dp[row][col] = 1
            codeStep([3], '起点只有一种走法', {r: row, c: col})
            yield* placeResultAt(row, col, 1)
            continue
          }

          if (row === 0) {
            dp[row][col] = dp[row][col - 1]
            codeStep([8, 9], '首行只能从左方转移', {r: row, c: col, 'dp[r][c-1]': dp[row][col - 1]})
            yield* animFillFromOne(row, col, row, col - 1, dp[row][col], COLOR_FROM_LEFT)
            continue
          }

          if (col === 0) {
            dp[row][col] = dp[row - 1][col]
            codeStep([10, 11], '首列只能从上方转移', {r: row, c: col, 'dp[r-1][c]': dp[row - 1][col]})
            yield* animFillFromOne(row, col, row - 1, col, dp[row][col], COLOR_FROM_TOP)
            continue
          }

          dp[row][col] = dp[row - 1][col] + dp[row][col - 1]
          codeStep(
            [12, 13],
            '其余格子：上方路径数 + 左方路径数',
            {r: row, c: col, 'dp[r-1][c]': dp[row - 1][col], 'dp[r][c-1]': dp[row][col - 1]},
          )
          yield* animFillFromTwo(row, col, row - 1, col - 1, dp[row][col])
        }
      }

      grid.label = `Unique Paths · dp[${rows - 1}][${cols - 1}] = ${dp[rows - 1][cols - 1]}`
      codeStep([14], '填表完成，返回右下角结果', {'dp[m-1][n-1]': dp[rows - 1][cols - 1], m: rows, n: cols})
      yield* waitUntilSettled(grid)()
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
      grid = null
      nodeSerial = 0
      resetCodeStep()
    },
    run({rows, cols}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const r = Number(rows)
      const c = Number(cols)
      if (!Number.isFinite(r) || !Number.isFinite(c) || r < 1 || c < 1) {
        return {ok: false, error: '行数和列数均须 >= 1'}
      }
      if (r > MAX_ROWS || c > MAX_COLS) {
        return {ok: false, error: `网格最大 ${MAX_ROWS}×${MAX_COLS}，当前 ${r}×${c}`}
      }
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      grid = null
      nodeSerial = 0
      resetCodeStep()
      engine.startCoroutine(runUniquePaths(r, c))
      return {ok: true}
    },
  })

  engine._dpSceneCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

