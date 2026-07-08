/**
 * 迪杰斯特拉最短路演示
 * 可拖拽加权图 + dist[] 数组；边权 = 两端点欧氏距离（四舍五入）。
 */
export const meta = {
  group: '算法',
  id: 'dijkstra',
  name: '迪杰斯特拉最短路',
  hint: '圆点数字为顶点编号(非边权) · 边权=round(距离) · 拖拽后确认演示',
  input: {
    type: 'numbers',
    title: '迪杰斯特拉最短路',
    description: '边权为两端点欧氏距离四舍五入取整；输入起点编号（0–5）后开始演示',
    placeholder: '0',
    confirmLabel: '开始演示',
    maxCount: 1,
  },
}

const BASE_VERTEX_COUNT = 5
const EXTRA_VERTEX_INDEX = 5
const VERTEX_COUNT = BASE_VERTEX_COUNT + 1

const STEP_PAUSE = 0.45
const RELAX_PAUSE = 0.38
const PICK_PAUSE = 0.32
const INIT_PAUSE = 0.2
const MIN_NODE_SEP = 36

const COLOR_VERTEX = '#4A90D9'
const COLOR_EXTRA = '#14B8A6'
const COLOR_SOURCE = '#AB47BC'
const COLOR_CURRENT = '#F5A623'
const COLOR_VISITED = '#50C878'
const COLOR_NEIGHBOR = '#E85D75'
const COLOR_EDGE = '#94a3b8'
const COLOR_EDGE_ACTIVE = '#F5A623'
const COLOR_DIST = '#6366f1'

/** 前 5 个顶点固定布局（世界坐标） */
const BASE_VERTEX_POSITIONS = [
  {x: -105, y: 0},
  {x: -38, y: -78},
  {x: -38, y: 78},
  {x: 78, y: 0},
  {x: 148, y: 0},
]

/** 无向边拓扑（权重由坐标实时计算） */
const BASE_EDGE_PAIRS = [
  [0, 1],
  [0, 2],
  [1, 2],
  [1, 3],
  [2, 3],
  [3, 4],
]

const DIJKSTRA_PY = `def dijkstra(adj, src):
    n = len(adj)
    dist = [float('inf')] * n
    dist[src] = 0
    visited = [False] * n
    for _ in range(n):
        u = -1
        for i in range(n):
            if not visited[i] and (u == -1 or dist[i] < dist[u]):
                u = i
        if u == -1 or dist[u] == float('inf'):
            break
        visited[u] = True
        for v, w in adj[u]:
            if dist[u] + w < dist[v]:
                dist[v] = dist[u] + w
    return dist`

const DIST_ANIM_OPTS = {
  sling: false,
  slingStiffness: 420,
  linkStiffness: 340,
  damping: 9,
  softZone: 4,
}

function edgeKey(a, b) {
  return a < b ? `${a}-${b}` : `${b}-${a}`
}

function parseSource(raw) {
  const values = String(raw ?? '')
    .trim()
    .split(/\s+/)
    .map(Number)
    .filter(v => !isNaN(v))
  if (values.length === 0) return null
  return values[0]
}

function randomExtraPosition(fixedPositions) {
  for (let t = 0; t < 64; t++) {
    const x = -70 + Math.random() * 170
    const y = -55 + Math.random() * 110
    const ok = fixedPositions.every(p => Math.hypot(p.x - x, p.y - y) >= MIN_NODE_SEP)
    if (ok) return {x, y}
  }
  return {x: 10, y: -50}
}

function randomExtraEdges(newIdx, baseCount, edgeCount = 2) {
  const pool = Array.from({length: baseCount}, (_, i) => i)
  for (let i = pool.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1))
    ;[pool[i], pool[j]] = [pool[j], pool[i]]
  }
  return pool.slice(0, edgeCount).map(i => [Math.min(i, newIdx), Math.max(i, newIdx)])
}

/** @type {(() => void)|null} */
let disposeScene = null

/** @param {import('../sdk-src-code/physics/Engine.js').Engine} engine */
/** @param {import('../sdk-src-code/scenes/sceneSdk.js')} sdk */
export function createScene(engine, sdk) {
  const {
    ArrayList,
    Node,
    Vector2,
    Link,
    RigidBody,
    registerSceneApi,
    setCodePanel,
    codeStep,
    resetCodeStep,
    clearCodePanel,
    ScenePointerBag,
    POINTER_Y,
    INIT_ANIM_OPTS,
  } = sdk

  /** @type {import('../sdk-src-code/prefabs/node.js').Node[]} */
  let vertices = []
  /** @type {{a: number, b: number, link: import('../sdk-src-code/prefabs/link.js').Link}[]} */
  let edgeRecords = []
  /** @type {Map<string, import('../sdk-src-code/prefabs/link.js').Link>} */
  let edgeLinks = new Map()
  /** @type {number[][]} */
  let edgePairs = []
  /** @type {Map<string, number>} 边权唯一数据源 */
  let edgeWeightCache = new Map()
  /** @type {Map<string, number>|null} 演示开始时冻结，演示期间只读 */
  let demoWeightSnapshot = null
  /** @type {import('../sdk-src-code/prefabs/arrayList.js').ArrayList|null} */
  let distList = null
  /** @type {ScenePointerBag|null} */
  let pointerBag = null
  let busy = false
  let nodeSerial = 0
  let weightLoopActive = false
  /** @type {number|null} */
  let weightRafId = null

  const ptr = {u: -1, v: -1}

  setCodePanel({source: DIJKSTRA_PY})

  /** 唯一计算入口：由坐标算出边权（仅此一处做 Math.round(Math.hypot)） */
  function computeEdgeWeightFromPositions(a, b) {
    const pa = vertices[a].transform.position
    const pb = vertices[b].transform.position
    const dx = pa.x - pb.x
    const dy = pa.y - pb.y
    return Math.round(Math.hypot(dx, dy))
  }

  /** 唯一写入入口：重算全部边权 → cache，并同步到边标签 */
  function syncAllEdgeWeights() {
    for (const {a, b, link} of edgeRecords) {
      const w = computeEdgeWeightFromPositions(a, b)
      edgeWeightCache.set(edgeKey(a, b), w)
      if (link.visual) link.visual.label = String(w)
    }
  }

  /** 唯一读取入口：演示中用快照，其余时间读 cache */
  function getEdgeWeight(a, b) {
    const key = edgeKey(a, b)
    const table = demoWeightSnapshot ?? edgeWeightCache
    const w = table.get(key)
    if (w == null) {
      throw new Error(`边权未初始化: (${a}, ${b})`)
    }
    return w
  }

  function buildNeighborLists(n, pairs) {
    const adj = Array.from({length: n}, () => [])
    for (const [a, b] of pairs) {
      adj[a].push(b)
      adj[b].push(a)
    }
    for (const list of adj) {
      list.sort((x, y) => x - y)
    }
    return adj
  }

  function clearStage(keep = new Set(['__coroutine_host'])) {
    for (const obj of [...engine.objects]) {
      if (keep.has(obj.name)) continue
      engine.destroyGameObject(obj)
    }
  }

  function clearGraph() {
    for (const {link} of edgeRecords) {
      if (!link.destroyed) link.destroy()
    }
    for (const v of vertices) {
      if (!v.destroyed) v.destroy()
    }
    vertices = []
    edgeRecords = []
    edgeLinks = new Map()
    edgePairs = []
    edgeWeightCache = new Map()
    demoWeightSnapshot = null
  }

  function clearDistDemo() {
    if (distList && !distList.destroyed) {
      distList.destroy()
    }
    distList = null
    resetVertexColors()
    syncPtr(-1, -1)
  }

  function saveColor(node) {
    if (node._baseColor == null) node._baseColor = node.color
  }

  function setVertexColor(v, color) {
    const node = vertices[v]
    if (!node) return
    saveColor(node)
    node.color = color
  }

  function resetVertexColors() {
    for (let i = 0; i < vertices.length; i++) {
      const node = vertices[i]
      if (node._baseColor != null) {
        node.color = node._baseColor
        node._baseColor = null
      } else {
        node.color = i === EXTRA_VERTEX_INDEX ? COLOR_EXTRA : COLOR_VERTEX
      }
    }
  }

  function setEdgeColor(a, b, color) {
    const link = edgeLinks.get(edgeKey(a, b))
    if (link?.visual) link.visual.color = color
  }

  function resetEdgeColors() {
    for (const link of edgeLinks.values()) {
      if (link.visual) link.visual.color = COLOR_EDGE
    }
  }

  function setGraphNodesDraggable(draggable) {
    for (const v of vertices) {
      const rb = v.getComponent(RigidBody)
      if (rb) rb.isKinematic = !draggable
    }
  }

  function spawnGraphNode(value, position, color = COLOR_VERTEX) {
    const node = new Node(engine, {
      value,
      index: nodeSerial++,
      position: position.copy(),
    })
    node.color = color
    return node
  }

  function spawnDistNode(value, position, color = COLOR_DIST) {
    const node = new Node(engine, {
      value,
      index: nodeSerial++,
      position: position.copy(),
    })
    node.color = color
    return node
  }

  function initGraph() {
    clearGraph()

    for (let i = 0; i < BASE_VERTEX_COUNT; i++) {
      const pos = BASE_VERTEX_POSITIONS[i]
      vertices.push(spawnGraphNode(i, new Vector2(pos.x, pos.y), COLOR_VERTEX))
    }

    const extraPos = randomExtraPosition(BASE_VERTEX_POSITIONS)
    vertices.push(
      spawnGraphNode(EXTRA_VERTEX_INDEX, new Vector2(extraPos.x, extraPos.y), COLOR_EXTRA),
    )

    edgePairs = [...BASE_EDGE_PAIRS, ...randomExtraEdges(EXTRA_VERTEX_INDEX, BASE_VERTEX_COUNT)]

    for (const [a, b] of edgePairs) {
      const link = Link.reference(vertices[a], vertices[b], {
        style: 'tree-edge',
        color: COLOR_EDGE,
        lineWidth: 2,
        label: '0',
      })
      edgeRecords.push({a, b, link})
      edgeLinks.set(edgeKey(a, b), link)
    }

    syncAllEdgeWeights()
    setGraphNodesDraggable(true)
  }

  function distArrayOrigin(count, spacing) {
    return new Vector2(-((count - 1) * spacing) / 2, 118)
  }

  function initPointers() {
    pointerBag?.destroy()
    pointerBag = new ScenePointerBag()
    pointerBag.setAnchor(
      {left: -130, right: 200, top: -95, bottom: 118, centerY: 10},
      {gap: 52},
    )
    pointerBag.addTarget(
      engine,
      'u',
      () => (ptr.u >= 0 ? vertices[ptr.u] : null),
      POINTER_Y.slot0,
      COLOR_CURRENT,
    )
    pointerBag.addTarget(
      engine,
      'v',
      () => (ptr.v >= 0 ? vertices[ptr.v] : null),
      POINTER_Y.slot1,
      COLOR_NEIGHBOR,
    )
  }

  function syncPtr(u, v) {
    ptr.u = u
    ptr.v = v
  }

  function startWeightWatcher() {
    if (weightLoopActive) return
    weightLoopActive = true
    const tick = () => {
      if (!weightLoopActive) return
      if (!busy && vertices.length > 0) syncAllEdgeWeights()
      weightRafId = requestAnimationFrame(tick)
    }
    weightRafId = requestAnimationFrame(tick)
  }

  function stopWeightWatcher() {
    weightLoopActive = false
    if (weightRafId != null) {
      cancelAnimationFrame(weightRafId)
      weightRafId = null
    }
  }

  function* ensureDistNode(index, value, fromVertex = index) {
    const existing = distList.get(index)
    if (existing) {
      existing.setValue(value)
      saveColor(existing)
      existing.color = COLOR_NEIGHBOR
      yield RELAX_PAUSE * 0.5
      existing.color = COLOR_DIST
      return
    }
    const startPos = vertices[fromVertex].transform.position.copy()
    const node = spawnDistNode(value, startPos, COLOR_DIST)
    yield distList.animSetAt(index, node, {...INIT_ANIM_OPTS, ...DIST_ANIM_OPTS, sling: true})
    yield INIT_PAUSE
  }

  function* runDijkstra(src) {
    busy = true
    setGraphNodesDraggable(false)
    syncAllEdgeWeights()
    demoWeightSnapshot = new Map(edgeWeightCache)

    try {
      clearDistDemo()
      pointerBag?.destroy()
      pointerBag = null

      distList = new ArrayList(engine, {
        capacity: VERTEX_COUNT,
        position: distArrayOrigin(VERTEX_COUNT, 40),
        spacing: 40,
        label: 'dist[]',
      })
      initPointers()

      setVertexColor(src, COLOR_SOURCE)
      codeStep([3, 4], '初始化距离数组，起点距离为 0', {src, dist: `[0, ∞, …]`})
      yield INIT_PAUSE

      const dist = new Array(VERTEX_COUNT).fill(Infinity)
      dist[src] = 0
      yield* ensureDistNode(src, 0)

      const visited = new Array(VERTEX_COUNT).fill(false)
      const neighbors = buildNeighborLists(VERTEX_COUNT, edgePairs)

      for (let round = 0; round < VERTEX_COUNT; round++) {
        let u = -1
        codeStep([7, 9], '在未访问顶点中选取 dist 最小的 u', {
          round,
          visited: `[${visited.map(v => (v ? 1 : 0)).join(', ')}]`,
        })
        yield PICK_PAUSE

        for (let i = 0; i < VERTEX_COUNT; i++) {
          if (visited[i]) continue
          if (u === -1 || dist[i] < dist[u]) {
            u = i
            syncPtr(u, -1)
            resetVertexColors()
            setVertexColor(src, COLOR_SOURCE)
            for (let j = 0; j < VERTEX_COUNT; j++) {
              if (visited[j]) setVertexColor(j, COLOR_VISITED)
            }
            setVertexColor(u, COLOR_CURRENT)
            yield PICK_PAUSE * 0.35
          }
        }

        if (u === -1 || dist[u] === Infinity) {
          codeStep([10, 11], '无可达未访问顶点，算法结束', {u})
          break
        }

        visited[u] = true
        codeStep([12], '标记 u 为已访问（最短路已确定）', {u, 'dist[u]': dist[u]})
        setVertexColor(u, COLOR_VISITED)
        yield STEP_PAUSE

        for (const v of neighbors[u]) {
          if (visited[v]) continue

          const w = getEdgeWeight(u, v)
          syncPtr(u, v)
          resetEdgeColors()
          setEdgeColor(u, v, COLOR_EDGE_ACTIVE)
          setVertexColor(v, COLOR_NEIGHBOR)
          codeStep([13, 15], '尝试松弛边 (u, v)', {
            u,
            v,
            w,
            'dist[u]': dist[u],
            'dist[v]': dist[v] === Infinity ? '∞' : dist[v],
          })
          yield RELAX_PAUSE

          const candidate = dist[u] + w
          if (candidate < dist[v]) {
            dist[v] = candidate
            codeStep([14, 15], '发现更短路径，更新 dist[v]', {u, v, w, 'dist[v]': dist[v]})
            yield* ensureDistNode(v, dist[v], u)
          } else {
            codeStep([14], '当前路径不更优，跳过', {
              u,
              v,
              w,
              candidate,
              'dist[v]': dist[v] === Infinity ? '∞' : dist[v],
            })
            yield RELAX_PAUSE * 0.6
          }

          setVertexColor(v, visited[v] ? COLOR_VISITED : COLOR_VERTEX)
          resetEdgeColors()
        }

        syncPtr(-1, -1)
      }

      resetVertexColors()
      setVertexColor(src, COLOR_SOURCE)
      for (let i = 0; i < VERTEX_COUNT; i++) {
        if (visited[i]) setVertexColor(i, COLOR_VISITED)
      }

      distList.label = `dist[] · 完成 · dist = [${dist.map(d => (d === Infinity ? '∞' : d)).join(', ')}]`
      codeStep([16], '所有可达顶点最短路已求出', {
        dist: `[${dist.map(d => (d === Infinity ? '∞' : d)).join(', ')}]`,
      })
      yield STEP_PAUSE
    } finally {
      demoWeightSnapshot = null
      busy = false
      setGraphNodesDraggable(true)
    }
  }

  initGraph()
  startWeightWatcher()

  disposeScene = () => {
    stopWeightWatcher()
    pointerBag?.destroy()
    pointerBag = null
    clearDistDemo()
    clearGraph()
  }

  registerSceneApi(engine, {
    isBusy: () => busy,
    stop() {
      busy = false
      demoWeightSnapshot = null
      engine.stopCoroutines()
      setGraphNodesDraggable(true)
      pointerBag?.destroy()
      pointerBag = null
      clearDistDemo()
      resetCodeStep()
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      if (vertices.length === 0) initGraph()

      const src = parseSource(raw)
      if (src == null) return {ok: false, error: '请输入起点编号，例如 0'}
      if (!Number.isInteger(src) || src < 0 || src >= VERTEX_COUNT) {
        return {ok: false, error: `起点须为 0–${VERTEX_COUNT - 1} 的整数，当前为 ${raw}`}
      }

      resetCodeStep()
      engine.startCoroutine(runDijkstra(src))
      return {ok: true}
    },
  })
}

export function cleanup(engine, sdk) {
  disposeScene?.()
  disposeScene = null
  sdk.unregisterSceneApi(engine)
  sdk.clearCodePanel()
}
