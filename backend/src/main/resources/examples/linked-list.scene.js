/**
 * 用户场景示例：链表
 * 用户提交的场景示例，可通过「打开场景」上传运行。
 */
import {
  LinkedList,
  Node,
  Pointer,
  Vector2,
  Link,
  PositionSetStrategy,
  jumpSkipTangentDirs,
} from '../physics/index.js'
import {registerSceneApi, unregisterSceneApi} from './sceneApi.js'
import {linkedListPointerAnchor, LINKED_LIST_POINTER_Y} from './scenePointerKit.js'

export const meta = {
  group: '数据结构',
  id: 'linked-list',
  name: '链表',
  hint: '头插或操作 p · 空格 暂停 · Esc 停止',
  input: {
    type: 'linkedlist',
    title: '链表',
    description: '头插建表；尾插请用 p 走到末节点后「p 后插入」',
  },
}

const P_HIGHLIGHT_DELAY = 120
const INSERT_STEP_MS = 450

/** 删节点跳线：切线约为弦长 0.95×，明显拱起越过中间节点 */
function jumpHermiteVisual(spacing) {
  return {
    hermiteTangentRatio: 0.95,
    hermiteMinLen: spacing * 0.85,
    hermiteMaxLen: spacing * 4,
  }
}

function animDelay(ms = INSERT_STEP_MS) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

const _jumpDirs = jumpSkipTangentDirs()

/** 水平切线的临时 next 示意（Hermite） */
function tempHorizontalHermite(from, to, options = {}) {
  return Link.hermite(from, to, {
    color: '#6366f1',
    lineWidth: 2,
    tangentA: () => Vector2.unitX(),
    tangentB: () => Vector2.unitX(),
    ...options,
  })
}

/** 跳过中间节点：斜右上 60° / 对称左上进入的跳线 */
function tempJumpHermite(from, to, spacing, options = {}) {
  return Link.hermite(from, to, {
    color: '#6366f1',
    lineWidth: 2,
    ...jumpHermiteVisual(spacing),
    tangentA: () => new Vector2(_jumpDirs.start.x, _jumpDirs.start.y),
    tangentB: () => new Vector2(_jumpDirs.end.x, _jumpDirs.end.y),
    label: 'next',
    ...options,
  })
}

/** header 示意锚点（首节点左侧） */
function headerAnchorPosition(list) {
  const first = list.head()
  if (!first) return list.slotPosition(0)
  const pos = first.transform.position
  return new Vector2(pos.x - list.spacing * 0.6, pos.y)
}

/**
 * 断链 + 跳线 Hermite（prev.next = p.next 的可视化）。
 *
 * @returns {Promise<{ victim: import('../physics/object/GameObject.js').GameObject, jumpLink: import('../prefabs/link.js').Link|null, hadSuccessor: boolean, victimIndex: number }|null>}
 */
async function animVisualJumpRewire(list, edgeIndex, victimIndex) {
  const victim = list.get(victimIndex)
  if (!victim) return null

  const hadSuccessor = victimIndex + 1 < list.size()
  const nodeTo = hadSuccessor ? list.get(victimIndex + 1) : null

  await animDelay()

  /** @type {import('../prefabs/link.js').Link|null} */
  let jumpLink = null

  if (edgeIndex >= 0) {
    list.suppressNextEdge(edgeIndex)
    if (hadSuccessor) {
      jumpLink = tempJumpHermite(list.get(edgeIndex), nodeTo, list.spacing)
    }
  } else {
    list.suppressNextEdge(0)
    if (hadSuccessor) {
      jumpLink = Link.hermite(list.head(), nodeTo, {
        color: '#6366f1',
        lineWidth: 2,
        ...jumpHermiteVisual(list.spacing),
        anchorA: () => headerAnchorPosition(list),
        tangentA: () => new Vector2(_jumpDirs.start.x, _jumpDirs.start.y),
        tangentB: () => new Vector2(_jumpDirs.end.x, _jumpDirs.end.y),
        label: 'next',
      })
    }
  }

  // 中间节点：prev→victim 已 suppress，再断 victim→successor，避免跳线后仍挂着 next
  if (hadSuccessor && edgeIndex >= 0 && victimIndex < list.nextLinks.length) {
    list.nextLinks[victimIndex]?.destroy()
    list.nextLinks[victimIndex] = null
  }

  await animDelay()

  return {victim, jumpLink, hadSuccessor, victimIndex}
}

async function animVisualSkipNodeCommit(list, victimIndex, jumpLink, onVictimDetached) {
  await list.animRemoveAt(victimIndex, {
    shift: true,
    syncNextLinks: false,
    onDetached: onVictimDetached,
  })
  jumpLink?.destroy()
  list.rebuildNextLinks()
}

/**
 * 跳过 victim：跳线后物理删除（p 不变，如删 p→next）。
 */
async function animVisualSkipNode(list, edgeIndex, victimIndex, onVictimDetached) {
  const ctx = await animVisualJumpRewire(list, edgeIndex, victimIndex)
  if (!ctx) return null
  await animVisualSkipNodeCommit(list, ctx.victimIndex, ctx.jumpLink, onVictimDetached)
  return ctx.victim
}

/**
 * 删 p 所指节点：跳线 → 删除同时 p 置空 → 一帧 → p 指向原后继（p = prev.next）。
 */
async function animVisualRemoveP(list, edgeIndex, victimIndex, setPIndex, syncPointersFn, onVictimDetached) {
  const ctx = await animVisualJumpRewire(list, edgeIndex, victimIndex)
  if (!ctx) return null

  setPIndex(-1)
  syncPointersFn({keepPrev: true})

  await animVisualSkipNodeCommit(list, ctx.victimIndex, ctx.jumpLink, onVictimDetached)

  await animDelay()

  if (ctx.hadSuccessor) {
    setPIndex(ctx.victimIndex)
  }
  syncPointersFn()

  return ctx.victim
}

/**
 * p 后插入可视化：创建 → N→B → 断 A→B + A→N → 插入 → 临时 Hermite 换直链 next。
 */
async function animVisualInsertAfter(list, pIdx, newNode) {
  const nodeA = list.get(pIdx)
  const insertIndex = pIdx + 1
  const nodeB = insertIndex < list.size() ? list.get(insertIndex) : null

  const posA = nodeA.transform.position
  const posB = nodeB?.transform.position ?? list.slotPosition(insertIndex)
  const mid = new Vector2((posA.x + posB.x) * 0.5, (posA.y + posB.y) * 0.5)
  newNode.transform.setPosition(
    mid.add(new Vector2(0, -list.spacing * 0.55)),
    PositionSetStrategy.CLEAN_SPEED,
  )

  await animDelay()

  /** @type {import('../prefabs/link.js').Link|null} */
  let linkNB = null
  if (nodeB) {
    linkNB = tempHorizontalHermite(newNode, nodeB)
  }

  await animDelay()

  list.suppressNextEdge(pIdx)
  const linkAN = tempHorizontalHermite(nodeA, newNode, {label: 'next'})

  await animDelay()

  await list.animInsertAt(insertIndex, newNode, {sling: true, syncNextLinks: false})

  linkAN.destroy()
  linkNB?.destroy()
  list.rebuildNextLinks()
}

/**
 * 演示链表操作：独立指针 p / prev，下标 API 驱动插入与删除。
 */
export function createLinkedListScene(engine) {
  const list = new LinkedList(engine, {
    maxSize: 12,
    position: new Vector2(-120, 0),
    spacing: 44,
    label: 'Linked List',
  })

  let pIndex = -1
  let prevIndex = -1

  function isPNull() {
    return pIndex < 0 || pIndex >= list.size()
  }

  function isPrevNull() {
    return prevIndex < 0 || prevIndex >= list.size()
  }

  function pNode() {
    return isPNull() ? null : list.get(pIndex)
  }

  function prevNode() {
    return isPrevNull() ? null : list.get(prevIndex)
  }

  function syncPrevFromP() {
    prevIndex = !isPNull() && pIndex > 0 ? pIndex - 1 : -1
  }

  function syncPointers(options = {}) {
    if (!options.keepPrev) {
      syncPrevFromP()
    }
    list.highlightIndex = isPNull() ? -1 : pIndex
  }

  async function animPauseP() {
    syncPointers()
    await new Promise((resolve) => setTimeout(resolve, P_HIGHLIGHT_DELAY))
  }

  function syncPointerLayout() {
    const {x, centerY} = linkedListPointerAnchor(list)
    pPointer.transform.setPosition(
      new Vector2(x, centerY + LINKED_LIST_POINTER_Y.p),
      PositionSetStrategy.CLEAN_SPEED,
    )
    prevPointer.transform.setPosition(
      new Vector2(x, centerY + LINKED_LIST_POINTER_Y.prev),
      PositionSetStrategy.CLEAN_SPEED,
    )
  }

  const pPointer = new Pointer(engine, {
    label: 'p',
    position: new Vector2(-176, -36),
    target: () => pNode(),
  })

  const prevPointer = new Pointer(engine, {
    label: 'prev',
    position: new Vector2(-176, 12),
    color: '#64748b',
    target: () => prevNode(),
  })

  syncPointerLayout()

  let nodeSerial = 0
  /** @type {import('../physics/object/GameObject.js').GameObject[]} */
  const sceneNodes = []

  function spawnNode(value, position) {
    const node = new Node(engine, {
      value,
      index: nodeSerial++,
      position: position.copy(),
    })
    sceneNodes.push(node)
    return node
  }

  function destroyDetachedNode(node) {
    if (!node || node.destroyed) return
    node.destroy()
  }

  function headSpawnPosition() {
    return list.slotPosition(0).sub(new Vector2(list.spacing * 0.6, 0))
  }

  registerSceneApi(engine, {
    isBusy: () => engine.isAnimating,
    stop() {
      engine.stopCoroutines()
    },
    run({action} = {}) {
      if (engine.isAnimating) return {ok: false, error: '动画进行中，请先停止'}

      if (action === 'insert-after' && isPNull()) {
        return {
          ok: false,
          error: 'p 为空，无法在后插入。请先用「p = head」或「p = p→next」让 p 指向某个节点',
        }
      }

      if (action === 'remove-p-next' && (isPNull() || pIndex >= list.size() - 1)) {
        return {
          ok: false,
          error: isPNull()
            ? 'p 为空，无法删除后继。请先用「p = head」让 p 指向某个节点'
            : 'p 已在末节点，没有 p→next 可删',
        }
      }

      if (action === 'remove-p' && isPNull()) {
        return {
          ok: false,
          error: 'p 为空，无法删除当前节点。请先用「p = head」让 p 指向某个节点',
        }
      }

      engine.startCoroutine(function* () {
        switch (action) {
          case 'init-p':
            pIndex = list.isEmpty() ? -1 : 0
            yield animPauseP()
            break
          case 'p-next':
            if (isPNull()) break
            if (pIndex >= list.size() - 1) {
              pIndex = -1
            } else {
              pIndex += 1
            }
            yield animPauseP()
            break
          case 'insert-after': {
            const value = Math.floor(Math.random() * 999) + 1
            const el = spawnNode(value, list.get(pIndex).transform.position)
            yield animVisualInsertAfter(list, pIndex, el)
            break
          }
          case 'remove-p-next': {
            yield animVisualSkipNode(list, pIndex, pIndex + 1, destroyDetachedNode)
            syncPointers()
            break
          }
          case 'remove-p': {
            const index = pIndex
            const edgeIndex = index > 0 ? index - 1 : -1
            yield animVisualRemoveP(
              list,
              edgeIndex,
              index,
              (v) => { pIndex = v },
              syncPointers,
              destroyDetachedNode,
            )
            break
          }
          case 'push-front': {
            const value = Math.floor(Math.random() * 999) + 1
            const el = spawnNode(value, headSpawnPosition())
            const hadP = !isPNull()
            yield list.animPushFront(el, {sling: false})
            if (hadP) {
              pIndex += 1
            }
            syncPointers()
            break
          }
          case 'pop-front': {
            const index = 0
            yield animVisualSkipNode(list, -1, index, destroyDetachedNode)
            if (pIndex === 0) {
              pIndex = list.isEmpty() ? -1 : 0
            } else if (pIndex > 0) {
              pIndex -= 1
            }
            syncPointers()
            break
          }
        }
      }())

      return {ok: true}
    },
  })

  engine._linkedListCleanup = () => {
    unregisterSceneApi(engine)
    pPointer.destroy()
    prevPointer.destroy()
    for (const node of sceneNodes) {
      destroyDetachedNode(node)
    }
    sceneNodes.length = 0
  }

  return list
}

