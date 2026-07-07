/**
 * 用户场景示例：矩阵乘法
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {Array2D, Node, Vector2, animSlingToPoint, isAtPoint} from '../physics/index.js'
import {clearCodePanel, codeStep, resetCodeStep, setCodePanel} from './sceneCodePanel.js'
import {ScenePointerBag, POINTER_Y} from './scenePointerKit.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '算法',
  id: 'matrix',
  name: '矩阵乘法',
  hint: '设置矩阵维度并确认 · 空格 暂停 · Esc 停止',
  input: {
    type: 'matrix',
    title: '矩阵乘法',
    description: 'A(m×n) × B(n×p)，矩阵元素随机生成',
    defaultM: 2,
    defaultN: 3,
    defaultP: 2,
    maxM: 4,
    maxN: 5,
    maxP: 4,
  },
}

const STEP_PAUSE = 0.3
const TERM_PAUSE = 0.4
const MERGE_PAUSE = 0.5
const SETTLE_PAUSE = 0.35
const MAX_M = 4
const MAX_N = 5
const MAX_P = 4

const COLOR_CELL_A = '#78909C'
const COLOR_CELL_B = '#81A884'
const COLOR_ROW = '#74AED0'
const COLOR_COL = '#72B878'
const COLOR_ACTIVE = '#FF9800'
const COLOR_PARTIAL = '#D4A055'
const COLOR_RESULT = '#AB47BC'

const MATRIX_MUL_PY = `def matmul(A, B):
    m, n = len(A), len(A[0])
    p = len(B[0])
    C = [[0] * p for _ in range(m)]
    for i in range(m):
        for j in range(p):
            for k in range(n):
                C[i][j] += A[i][k] * B[k][j]
    return C`

const ANIM_OPTS = {
  slingStiffness: 480,
  linkStiffness: 380,
  damping: 10,
  softZone: 5,
  maxForce: 18000,
}


function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}

function waitUntilSettled(...grids) {
  return function* () {
    for (;;) {
      let settled = true
      for (const grid of grids) {
        if (!grid) continue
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
        if (!settled) break
      }
      if (settled) return
      yield
    }
  }
}


function randomMatrix(rows, cols) {
  return Array.from({length: rows}, () =>
    Array.from({length: cols}, () => Math.floor(Math.random() * 9) + 1))
}

function saveColor(node) {
  if (node._baseColor == null) node._baseColor = node.color
}

function setHighlight(node, color) {
  if (!node) return
  saveColor(node)
  node.color = color
}

function resetHighlight(node) {
  if (!node) return
  if (node._baseColor != null) {
    node.color = node._baseColor
    node._baseColor = null
  }
}

function resetAllHighlights(...grids) {
  for (const grid of grids) {
    if (!grid) continue
    for (let row = 0; row < grid.rows; row++) {
      for (let col = 0; col < grid.cols; col++) {
        resetHighlight(grid.items[row][col])
      }
    }
  }
}

function highlightTermContext(gridA, gridB, i, j, k) {
  for (let col = 0; col < gridA.cols; col++) {
    setHighlight(gridA.get(i, col), col === k ? COLOR_ACTIVE : COLOR_ROW)
  }
  for (let row = 0; row < gridB.rows; row++) {
    setHighlight(gridB.get(row, j), row === k ? COLOR_ACTIVE : COLOR_COL)
  }
}

/**
 * 矩阵相乘 C = A × B
 *
 * A(m×n) 在 C 左侧（行对齐），B(n×p) 在 C 上方（列对齐）。
 * 计算 C[i][j] 时高亮 A 的第 i 行与 B 的第 j 列；
 * 对每个 k，复制 A[i][k] 与 B[k][j] 甩向 C[i][j]，累加乘积。
 */
export function createMatrixMultiplyScene(engine) {
  /** @type {Array2D|null} */
  let gridA = null
  /** @type {Array2D|null} */
  let gridB = null
  /** @type {Array2D|null} */
  let gridC = null
  let busy = false
  let nodeSerial = 0
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  const ptr = {i: -1, j: -1, k: -1}

  setCodePanel({source: MATRIX_MUL_PY})

  function initMatrixPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchorFromGrids([gridA, gridB, gridC])
    pointerBag.addGridSlot(engine, 'i', () => gridC, () => ptr.i, () => ptr.j, POINTER_Y.slot0)
    pointerBag.addGridSlot(engine, 'j', () => gridC, () => ptr.i, () => ptr.j, POINTER_Y.slot1, '#64748b')
    pointerBag.addGridSlot(engine, 'k', () => gridA, () => ptr.i, () => ptr.k, POINTER_Y.slot2, '#FF9800')
  }

  function syncMatrixPtr(i, j, k) {
    ptr.i = i
    ptr.j = j
    ptr.k = k
  }

  function spawnNode(value, position, color) {
    const node = new Node(engine, {value, index: nodeSerial++, position})
    if (color) node.color = color
    return node
  }

  function cloneFromCell(grid, row, col, color) {
    const pos = grid.slots[row][col].transform.position
    const value = grid.get(row, col).value
    return spawnNode(value, pos.copy(), color)
  }

  function* placeAt(grid, row, col, value, color, {pause = true} = {}) {
    const slot = grid.slots[row][col]
    const node = spawnNode(value, slot.transform.position.copy(), color)
    yield grid.animSetAt(row, col, node, {...ANIM_OPTS, sling: false})
    if (pause) yield STEP_PAUSE
  }

  function* fillMatrix(grid, matrix, nodeColor) {
    for (let row = 0; row < grid.rows; row++) {
      for (let col = 0; col < grid.cols; col++) {
        yield* placeAt(grid, row, col, matrix[row][col], nodeColor, {pause: false})
      }
    }
  }

  function* animMultiplyTerm(i, j, k) {
    const slotC = gridC.slots[i][j]
    const copyA = cloneFromCell(gridA, i, k, COLOR_ACTIVE)
    const copyB = cloneFromCell(gridB, k, j, COLOR_ACTIVE)

    yield TERM_PAUSE
    yield Promise.all([
      animSlingToPoint(slotC, copyA, ANIM_OPTS),
      animSlingToPoint(slotC, copyB, ANIM_OPTS),
    ])

    copyA.destroy()
    copyB.destroy()
    yield MERGE_PAUSE
  }

  function* computeCell(i, j, matrixA, matrixB, n) {
    let sum = 0

    for (let k = 0; k < n; k++) {
      gridA.label = `A · 第 ${i} 行`
      gridB.label = `B · 第 ${j} 列`
      gridC.label = `C[${i}][${j}] · k=${k}`

      resetAllHighlights(gridA, gridB)
      highlightTermContext(gridA, gridB, i, j, k)

      syncMatrixPtr(i, j, k)
      codeStep(
        [6, 7, 8],
        '三重循环：累加 A[i][k] × B[k][j] 到 C[i][j]',
        {i, j, k, 'A[i][k]': matrixA[i][k], 'B[k][j]': matrixB[k][j]},
      )

      yield* animMultiplyTerm(i, j, k)

      sum += matrixA[i][k] * matrixB[k][j]

      const existing = gridC.get(i, j)
      if (existing) {
        yield gridC.animRemoveAt(i, j)
        existing.destroy()
      }

      const isFinal = k === n - 1
      yield* placeAt(gridC, i, j, sum, isFinal ? COLOR_RESULT : COLOR_PARTIAL)
    }

    resetAllHighlights(gridA, gridB)
  }

  /** A 在 C 左（行对齐），B 在 C 上（列对齐），整体居中 */
  function layoutMatrices(m, n, p, spacing) {
    const gapAC = spacing * 1.6
    const gapBC = spacing * 0.8

    const cOrigin = Vector2.zero()
    const aOrigin = new Vector2(-gapAC - (n - 1) * spacing, 0)
    const bOrigin = new Vector2(0, -n * spacing - gapBC)

    const left = aOrigin.x
    const right = cOrigin.x + (p - 1) * spacing
    const top = bOrigin.y
    const bottom = cOrigin.y + (m - 1) * spacing
    const offset = new Vector2(-(left + right) / 2, -(top + bottom) / 2)

    return {
      posA: aOrigin.add(offset),
      posB: bOrigin.add(offset),
      posC: cOrigin.add(offset),
      spacing,
    }
  }

  function* runMultiply(m, n, p) {
    busy = true
    try {
      const matrixA = randomMatrix(m, n)
      const matrixB = randomMatrix(n, p)

      const {posA, posB, posC, spacing} = layoutMatrices(m, n, p, 40)

      gridA = new Array2D(engine, {
        rows: m,
        cols: n,
        position: posA,
        spacing,
        label: `A (${m}×${n})`,
      })

      gridB = new Array2D(engine, {
        rows: n,
        cols: p,
        position: posB,
        spacing,
        label: `B (${n}×${p})`,
      })

      gridC = new Array2D(engine, {
        rows: m,
        cols: p,
        position: posC,
        spacing,
        label: `C (${m}×${p})`,
        slotColor: '#e8e0f0',
      })

      yield* fillMatrix(gridA, matrixA, COLOR_CELL_A)
      yield* fillMatrix(gridB, matrixB, COLOR_CELL_B)
      yield* waitUntilSettled(gridA, gridB)()
      yield SETTLE_PAUSE
      initMatrixPointers()

      for (let i = 0; i < m; i++) {
        for (let j = 0; j < p; j++) {
          syncMatrixPtr(i, j, -1)
          codeStep([6], '计算结果矩阵的一个元素', {i, j, m, n, p})
          yield* computeCell(i, j, matrixA, matrixB, n)
        }
      }

      gridA.label = `A (${m}×${n})`
      gridB.label = `B (${n}×${p})`
      gridC.label = `C = A × B (${m}×${p})`
      codeStep([9], '矩阵乘法完成', {m, n, p})
      yield* waitUntilSettled(gridA, gridB, gridC)()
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
      gridA = null
      gridB = null
      gridC = null
      nodeSerial = 0
      resetCodeStep()
    },
    run({m, n, p}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const dimM = Number(m)
      const dimN = Number(n)
      const dimP = Number(p)
      if (!Number.isFinite(dimM) || !Number.isFinite(dimN) || !Number.isFinite(dimP)
          || dimM < 1 || dimN < 1 || dimP < 1) {
        return {ok: false, error: 'm、n、p 均须 >= 1'}
      }
      if (dimM > MAX_M || dimN > MAX_N || dimP > MAX_P) {
        return {ok: false, error: `维度上限 A≤${MAX_M}×${MAX_N}，B 列数≤${MAX_P}，当前 ${dimM}×${dimN} × ${dimN}×${dimP}`}
      }
      pointerBag?.destroy()
      pointerBag = null
      clearStage(engine)
      gridA = null
      gridB = null
      gridC = null
      nodeSerial = 0
      resetCodeStep()
      engine.startCoroutine(runMultiply(dimM, dimN, dimP))
      return {ok: true}
    },
  })

  engine._matrixMultiplyCleanup = () => {
    unregisterSceneApi(engine)
    clearCodePanel()
  }
}

