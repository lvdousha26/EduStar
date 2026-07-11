/**
 * 用户场景示例：二维数组
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {Array2D, Node, Vector2} from '../physics/index.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'

export const meta = {
  group: '数据结构',
  id: 'array2d',
  name: '二维数组',
  hint: '确认写入或交换行列 · 空格 暂停 · Esc 停止',
  input: {
    type: 'array2d',
    title: '二维数组',
    description: '确认写入随机节点；也可交换第 0、1 行或列',
  },
}

/**
 * 确认：随机生成节点写入下一个空槽；写满后从 (0,0) 起循环覆盖。
 * 右侧栏可交换第 0、1 行或列。
 */
export function createArray2DScene(engine) {
  const grid = new Array2D(engine, {
    rows: 3,
    cols: 4,
    position: new Vector2(-80, -40),
    spacing: 40,
    label: 'Matrix',
  })

  let nextRow = 0
  let nextCol = 0
  let nodeSerial = 0

  function advanceSlot() {
    nextCol++
    if (nextCol >= grid.cols) {
      nextCol = 0
      nextRow = (nextRow + 1) % grid.rows
    }
  }

  function writeRandom() {
    const row = nextRow
    const col = nextCol
    advanceSlot()
    const value = Math.floor(Math.random() * 999) + 1

    engine.startCoroutine(function* () {
      const existing = grid.get(row, col)
      if (existing) {
        yield grid.animRemoveAt(row, col)
        existing.destroy()
      }

      const el = new Node(engine, {
        value,
        index: nodeSerial++,
        position: grid.slots[row][col].transform.position.copy(),
      })
      yield grid.animSetAt(row, col, el, {sling: false})
    }())
  }

  function swapRows() {
    engine.startCoroutine(function* () {
      yield grid.animSwapRows(0, 1)
    }())
  }

  function swapCols() {
    engine.startCoroutine(function* () {
      yield grid.animSwapCols(0, 1)
    }())
  }

  registerSceneApi(engine, {
    isBusy: () => engine.isAnimating,
    stop() {
      engine.stopCoroutines()
    },
    run({action}) {
      if (engine.isAnimating) return {ok: false, error: '动画进行中，请先停止'}
      if (action === 'swap-rows') {
        swapRows()
      } else if (action === 'swap-cols') {
        swapCols()
      } else {
        writeRandom()
      }
      return {ok: true}
    },
  })

  engine._array2dCleanup = () => {
    unregisterSceneApi(engine)
  }

  return grid
}

