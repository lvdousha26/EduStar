# 场景开发 API 文档

本文档是 **algorithm-animation** 的用户场景 SDK 完整参考。应用不内置预设场景；所有动画场景由用户编写 `.js` 文件，通过左侧「打开场景」上传加载。

**示例源码**：`examples/` 目录下的 `*.scene.js` 是官方示例（可直接「打开场景」上传运行）。推荐起点：`examples/demo.scene.js`。下面 1.1 是可上传即用的最小完整场景。

---

## 目录

1. [快速开始](#1-快速开始)
2. [场景文件契约](#2-场景文件契约)
3. [Prefab 预制件](#3-prefab-预制件)
4. [动画参数常量](#4-动画参数常量)
5. [代码展示器](#5-代码展示器)
6. [指针与指针线](#6-指针与指针线)
7. [场景输入与 Scene API](#7-场景输入与-scene-api)
8. [协程与动画编写模式](#8-协程与动画编写模式)
9. [物理引擎](#9-物理引擎)
10. [SDK 完整导出清单](#10-sdk-完整导出清单)
11. [示例场景索引](#11-示例场景索引)
12. [限制与排错](#12-限制与排错)

---

## 1. 快速开始

### 1.1 最小可运行场景

加载后画布 initially 为空是正常的：`createScene` 只注册 API，**物体在用户点右侧「确认并播放」、且 `run()` 里启动协程之后才会出现**。

下面是一段完整可运行示例（输入数字 → 依次插入 ArrayList）：

```javascript
export const meta = {
  group: '示例',
  id: 'my-scene',
  name: '我的场景',
  hint: '输入数字并确认 · 空格 暂停 · Esc 停止 · WASD 移动视角',
  input: {
    type: 'numbers',
    title: '输入',
    description: '空格分隔的数字',
    placeholder: '3 1 4 1 5',
    maxCount: 12,
  },
}

const INSERT_PAUSE = 0.15
const MAX_COUNT = 12

function parseValues(raw) {
  return String(raw ?? '')
    .trim()
    .split(/\s+/)
    .map(Number)
    .filter(v => !isNaN(v))
}

export function createScene(engine, sdk) {
  const {ArrayList, Node, Vector2, registerSceneApi, INIT_ANIM_OPTS} = sdk

  let list = null
  let busy = false

  function arrayOrigin(count, spacing) {
    return new Vector2(-((count - 1) * spacing) / 2, 0)
  }

  function clearStage(keep = new Set(['__coroutine_host'])) {
    for (const obj of [...engine.objects]) {
      if (keep.has(obj.name)) continue
      engine.destroyGameObject(obj)
    }
  }

  function* buildArray(values) {
    busy = true
    try {
      const spacing = 40
      list = new ArrayList(engine, {
        capacity: values.length,
        position: arrayOrigin(values.length, spacing),
        spacing,
        label: meta.name,
      })

      for (let i = 0; i < values.length; i++) {
        const node = new Node(engine, {
          value: values[i],
          index: i,
          position: list.slots[i].transform.position.copy(),
        })
        yield list.animSetAt(i, node, INIT_ANIM_OPTS)
        yield INSERT_PAUSE
      }
    } finally {
      busy = false
    }
  }

  registerSceneApi(engine, {
    isBusy: () => busy,
    stop() {
      busy = false
      clearStage()
      list = null
    },
    run({values: raw}) {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      const values = parseValues(raw)
      if (values.length === 0) return {ok: false, error: '未识别到有效数字，请用空格分隔输入'}
      if (values.length > MAX_COUNT) {
        return {ok: false, error: `最多支持 ${MAX_COUNT} 个数字，当前 ${values.length} 个`}
      }
      clearStage()
      list = null
      engine.startCoroutine(buildArray(values))
      return {ok: true}
    },
  })
}

export function cleanup(engine, sdk) {
  sdk.unregisterSceneApi(engine)
  sdk.clearCodePanel()
}
```

**使用步骤**：上传 → 右侧输入如 `3 1 4 1 5` → 点「确认并播放」→ 数组与节点依次出现。

若 `run()` 里只有 `// ...` 占位注释、没有 `startCoroutine`，则确认后仍无物体、且不报错——那就是骨架代码，不是 bug。

### 1.2 加载方式

1. 启动应用 → 点击「打开场景」→ 选择 `.js` 文件。
2. 加载器将文件作为 ES 模块动态 `import`（Blob URL）。
3. SDK 通过 `createScene(engine, sdk)` 的 **第二参数** 注入，**不要** import 宿主绝对路径。

### 1.3 两种写法

| 写法 | 说明 |
|------|------|
| **推荐** | `createScene(engine, sdk)`，从 `sdk` 解构所需 API |
| **兼容** | 文件内写相对 import（如 `from '../physics/index.js'`），加载器自动转为 SDK 解构 |

兼容写法示例（与 `examples/bubble-sort.scene.js` 相同）：

```javascript
import {ArrayList, Node, Vector2} from '../physics/index.js'
import {registerSceneApi} from './sceneApi.js'

export function createBubbleSortScene(engine) { /* ... */ }
```

---

## 2. 场景文件契约

### 2.1 必须导出

| 导出 | 签名 | 说明 |
|------|------|------|
| `createScene` | `(engine, sdk) => void` | 推荐入口 |
| 或 `createXxxScene` | `(engine) => void` | 如 `createBubbleSortScene`；第二参数 sdk 仍会注入 |

### 2.2 可选导出

| 导出 | 说明 |
|------|------|
| `meta` | 场景元数据（见下） |
| `cleanup` | `(engine, sdk) => void`，切换/卸载场景时调用 |

### 2.3 `meta` 字段

```javascript
export const meta = {
  id: 'bubble',           // 唯一 ID；省略则用文件名 + 时间戳
  name: '冒泡排序',        // 侧栏显示名
  group: '排序',           // 侧栏分组
  hint: '...',            // 画布底部提示文字
  input: { /* 见第 7 节 */ },
}
```

### 2.4 `registerSceneApi`

场景通过 `registerSceneApi(engine, api)` 对接右侧操作栏与播放控制：

```javascript
registerSceneApi(engine, {
  isBusy: () => boolean,           // 是否正在播放
  stop: () => void,                // Esc / 停止按钮
  run: (params) => ({ ok: true } | { ok: false, error: string }),
})
```

- `run(params)` 的参数由 `meta.input.type` 决定（见 [第 7 节](#7-场景输入与-scene-api)）。
- 返回 `{ ok: false, error: '...' }` 时，错误显示在右侧表单下方。

### 2.5 清理

优先级（切换场景时）：

1. 若导出 `cleanup(engine, sdk)` → 调用它
2. 否则若 `createScene` 期间在 `engine` 上注册了 `xxxCleanup` 函数 → 依次调用
3. 否则 → `unregisterSceneApi` + `clearCodePanel`

推荐显式导出 `cleanup`：

```javascript
export function cleanup(engine, sdk) {
  sdk.unregisterSceneApi(engine)
  sdk.clearCodePanel()
  // 销毁自建对象、重置状态
}
```

### 2.6 全局快捷键（宿主提供）

| 按键 | 作用 |
|------|------|
| 空格 | 暂停 / 继续 |
| 1 / 2 / 3 | 1× / 2× / 3× 倍速 |
| Esc | 停止动画（调用 `stop()`） |
| WASD / 方向键 | 平移视口 |
| 滚轮 | 缩放（以鼠标位置为中心） |

---

## 3. Prefab 预制件

Prefab 是面向算法可视化的 **GameObject 子类**，内置槽位、动画方法与渲染。所有 `anim*` 方法返回 **Promise**，在协程中 `yield` 等待。

### 3.1 通用动画选项

多数 `animSetAt` / `animInsertAt` / `animSwap` 等方法接受 options：

| 字段 | 默认 | 说明 |
|------|------|------|
| `sling` | `true` | 是否用弹簧「甩入」槽位 |
| `slingStiffness` | `400` | 甩入弹簧刚度 |
| `linkStiffness` | `300` | 到位后零长弹簧刚度 |
| `damping` | `8` | 阻尼 |
| `softZone` | `4` | 弹簧软区半宽（px） |
| `maxForce` | — | 最大力（可选） |
| `shift` | `true` | 插入/删除时是否平移相邻元素（ArrayList / LinkedList） |

---

### 3.2 Node — 圆形数值节点

**工厂**：`new Node(engine, options)` / `createNode(engine, options)`

```javascript
const node = new Node(engine, {
  value: 42,           // 显示数值（必填）
  index: 0,            // 序号标签（必填）
  position: Vector2.zero(),
  radius: 6,           // 碰撞半径
  mass: 5,
  isKinematic: false,  // true 时不参与拖拽力
  color: '#4A90D9',    // 默认 DEFAULT_NODE_COLOR
  mouseDragStiffness: 600,
  dragCoefficient: 2,
})
```

**属性**

| 属性 | 说明 |
|------|------|
| `value` | 数值 |
| `index` | 序号（渲染在节点旁） |
| `color` | 填充色（GameObject 继承） |
| `leftChild` / `rightChild` | 堆树拓扑（Node 自身维护） |
| `leftLink` / `rightLink` | 极坐标子链接 |

**方法**

| 方法 | 说明 |
|------|------|
| `setValue(v)` | 更新数值与 NodeValue 组件 |
| `setIndex(i)` | 更新序号 |
| `animSlingToChild(child, side, options)` | 沿左/右子方向甩动（`'left'` \| `'right'`），不写入拓扑 |
| `animMountLeftChild(child, options)` | 甩动 → 写入 leftChild → 挂永久极坐标 Link |
| `animMountRightChild(child, options)` | 同上，右子 |

**工具函数**

| 函数 | 说明 |
|------|------|
| `DEFAULT_NODE_COLOR` | `'#4A90D9'` |
| `hslForValue(v)` | 按数值映射 HSL 色相（手动着色时用） |
| `heapAngle(side, spread?)` | 左/右子极角（度） |
| `heapChildSlotPosition(parentPos, side, spread?, distance?)` | 子节点目标世界坐标 |

---

### 3.3 ArrayList — 一维/网格数组

**工厂**：`new ArrayList(engine, options)` / `createList(engine, options)`

**布局选项**

```javascript
// 横向一维（默认）
new ArrayList(engine, { capacity: 8, spacing: 40, position, label: 'Array' })

// 竖向一维
new ArrayList(engine, { capacity: 8, orientation: 'vertical' })

// 二维网格（行优先 index = row * cols + col）
new ArrayList(engine, { rows: 2, cols: 4 })
```

| 字段 | 说明 |
|------|------|
| `capacity` | 槽位数 |
| `rows` / `cols` | 与 `capacity` 二选一组合 |
| `orientation` | `'horizontal'` \| `'vertical'`（仅一维） |
| `position` | 第 0 槽位锚点（左上角） |
| `spacing` | 槽间距，默认 40 |
| `cellWidth` / `cellHeight` | 单元格尺寸，默认 `spacing * 0.88` |
| `label` | 结构标签 |
| `slotRadius` | 吸附点半径 |

**属性**：`slots[]`、`items[]`（可 null）、`links[]`、`capacity`、`rows`、`cols`、`spacing`、`orientation`、`label`

**方法**

| 方法 | 说明 |
|------|------|
| `get(index)` | 取节点或 null |
| `size()` | 非空槽数量 |
| `indexToRowCol(index)` / `rowColToIndex(row, col)` | 网格坐标转换 |
| `syncSlotPositions()` | 根据 transform 更新槽位（拖拽后自动调用） |
| `containsPoint(world)` | 命中测试（MouseDrag） |
| `animSetAt(index, item, options)` | 放入槽位 |
| `animInsertAt(index, item, options)` | 插入（可选 shift） |
| `animRemoveAt(index, options)` | 移除 |
| `animSwap(i, j, options)` | 交换两槽 |
| `animAppend(item, options)` | 写入第一个空槽 |
| `animPrepend(item, options)` | 插入 index 0 |
| `animPop(options)` / `animShift(options)` | 删尾 / 删头 |
| `animShiftAllLeft(options)` | 右侧整体左移填坑 |
| `animSlideBy(offset, options)` | 整体平移（`steps`、`stepDelay`） |
| `animClear(options)` | 清空 |

**独立工具**（也可从 SDK 解构）

| 函数 | 说明 |
|------|------|
| `animSlingToPoint(anchor, target, options)` | 临时弹簧甩到锚点，到位后销毁 Link |
| `attachZeroSpring(anchor, target, options)` | 永久零长弹簧，维持重合 |
| `isAtPoint(anchor, target, threshold?)` | 是否进入锚点附近（默认 threshold 5） |

`animSlingToPoint` 额外选项：`stiffness`、`damping`、`softZone`、`maxForce`、`threshold`、`timeout`、`render`、`snapOnArrive`、`minSlingDistance`

---

### 3.4 LinkedList — 链表

**工厂**：`new LinkedList(engine, options)` / `createLinkedList(engine, options)`

```javascript
new LinkedList(engine, {
  maxSize: 32,
  orientation: 'horizontal', // 或 'vertical'
  position, spacing, label: 'Linked List',
})
```

与 ArrayList 不同：槽位 **动态增减**，`items.length` 即当前长度；自动绘制 `next` 引用线（紫色箭头）。

**属性**：`slots[]`、`items[]`、`links[]`、`nextLinks[]`、`highlightIndex`（高亮下标，-1 无）、`maxSize`、`orientation`

**方法**

| 方法 | 说明 |
|------|------|
| `size()` / `isEmpty()` | 长度 |
| `get(index)` / `head()` / `tail()` | 访问 |
| `slotPosition(index)` | 第 index 槽世界坐标（`size` 表示尾后虚拟位） |
| `animInsertAt(index, item, options)` | 插入 |
| `animRemoveAt(index, options)` | 删除 |
| `animPushFront` / `animPushBack` | 头插 / 尾插 |
| `animPopFront` / `animPopBack` | 删头 / 删尾 |
| `animClear(options)` | 清空 |
| `suppressNextEdge(index)` | 临时隐藏 `items[i]→items[i+1]` 的 next 线 |
| `clearSuppressedNextEdge()` | 取消抑制 |
| `rebuildNextLinks()` | 重建全部 next 线 |

插入/删除 options 额外字段：`syncNextLinks`（默认 true）、`shift`（删除时是否左移）、`onDetached`（仅 `animRemoveAt`：节点脱离链表、槽位销毁后立即回调 `(node) => void`，不等待 shift 动画；适合及时 `destroy` 已删节点）

---

### 3.5 Array2D — 二维数组

**工厂**：`new Array2D(engine, options)` / `createArray2D(engine, options)`

```javascript
new Array2D(engine, { rows: 4, cols: 5, position, spacing: 40, label: 'Matrix' })
```

**属性**：`rows`、`cols`、`slots[row][col]`、`items[row][col]`、`links[row][col]`、`capacity`（rows×cols）

**方法**

| 方法 | 说明 |
|------|------|
| `get(row, col)` | 取元素 |
| `isInBounds(row, col)` | 边界检查 |
| `rowColToIndex` / `indexToRowCol` | 线性下标 |
| `size()` | 非空格数 |
| `animSetAt(row, col, item, options)` | 放入 |
| `animRemoveAt(row, col, options)` | 移除（不 shift） |
| `animSwap(r1,c1,r2,c2,options)` | 交换两格 |
| `animSwapRows(rowA, rowB, options)` | 交换两行 |
| `animSwapCols(colA, colB, options)` | 交换两列 |
| `animAppend(item, options)` | 行优先填第一个空格 |
| `animClear(options)` | 清空 |

---

### 3.6 Heap — 完全二叉堆

**工厂**：`new Heap(engine, options)` / `createHeap(engine, options)`

```javascript
new Heap(engine, {
  capacity: 15,
  position,
  width: 220,        // 树宽
  levelHeight: 48,   // 层高
  spread: 42,
  label: 'Heap',
})
```

层序下标布局，槽位坐标由 `heapSlotPosition(i, layout)` 计算。

**属性**：`slots[]`、`items[]`（Node|null）、`anchorLinks[]`、`renderEdges[]`（树边）、`capacity`、`layout`

**堆索引工具**

| 函数 | 说明 |
|------|------|
| `heapIndexDepth(i)` | 层深（根为 0） |
| `heapParentIndex(i)` | 父下标 |
| `heapChildIndex(parent, 'left'\|'right')` | 子下标 |
| `heapSlotPosition(i, layout)` | 层序下标 → 世界坐标 |
| `createHeapSlot(engine, name, position, slotRadius?)` | 创建 kinematic 吸附点 |

**方法**

| 方法 | 说明 |
|------|------|
| `get(index)` / `size()` / `parentIndex(i)` | 访问 |
| `animSetAt(index, item, options)` | 挂载到层序槽 |
| `animSwap(i, j, options)` | 交换（保留 renderEdge 逻辑） |
| `animDescendStep(fromIndex, item, side, options)` | 沿父→子甩动一步（中间下探） |
| `animDescendAndMount(index, item, descendOpts, mountOpts)` | 从根沿路径下探并落槽 |
| `setDescentGuide(parentSlot, item)` | 显示下探引导线 |
| `clearDescentGuide()` | 清除引导线 |
| `addRenderEdge(childIndex)` / `removeRenderEdge(childIndex)` | 树边渲染 |

---

### 3.7 BstTree — 二叉排序树

**工厂**：`new BstTree(engine, options)` / `createBstTree(engine, options)`

布局与 Heap 共用 `heapSlotPosition` 网格；节点稀疏存储于 `_entries` Map。

**属性**：`root`（BstEntry|null）、`layout`、`slots`（getter）、`items`（getter）、`size()`、`capacity`

**BstEntry**（内部）：`{ node, slot, heapIndex, anchorLink, left?, right? }`

**方法**

| 方法 | 说明 |
|------|------|
| `planInsert(value)` | 规划插入路径，返回 `{ isRoot, path, parent, side, targetIndex }` 或 `{ overflow: true }` |
| `animDescendStep(fromEntry, item, side, options)` | 下探一步 |
| `animMountRoot(item, mountOpts)` | 挂载根 |
| `animMountChild(parentEntry, side, heapIndex, item, mountOpts)` | 挂载子节点 |
| `animDescendAndMount(value, item, descendOpts, mountOpts)` | 按 BST 规则下探并插入 |
| `setDescentGuide` / `clearDescentGuide` | 引导线 |

---

### 3.8 Link — 连接线

**视觉与物理正交**：`visual` 负责画线，`force` 负责约束。

**静态工厂**

| 方法 | 说明 |
|------|------|
| `Link.connect(a, bOrGetter, options)` | 通用入口 |
| `Link.reference(a, b, options)` | 纯引用线（next、树边、guide） |
| `Link.spring(a, b, options)` | 弹簧约束 + 可选 visual |
| `Link.polar(a, bOrGetter, options)` | 极坐标弹簧 |
| `Link.distance(a, b, options)` | 固定距离约束 |
| `Link.hermite(a, bOrGetter, options)` | Hermite 曲线（指针连线） |

**visual.style 枚举**

| style | 用途 |
|-------|------|
| `'reference'` | 引用线（next 指针） |
| `'tree-edge'` | 堆/BST 树边 |
| `'guide'` | 下探引导虚线 |
| `'debug'` | 调试弹簧线 |
| `'distance'` | 距离约束线 |
| `'hermite'` | 算法指针曲线 |

**visual 常用字段**：`label`、`color`、`lineWidth`、`dashed`、`arrow`、`pointerLine`（true 时受全局「指针线」开关控制）

**force 类型**

| type | 主要参数 |
|------|----------|
| `spring` | `restLength`、`stiffness`、`damping`、`softZone`、`maxForce`、`reaction` |
| `polar` | `angle`、`restLength`/`distance`、`stiffness`、`angleStiffness`、`distanceStiffness`、阻尼、软区 |
| `distance` | `distance` |

`reaction`：`'both'`（默认）\| `'A'` \| `'B'` — 力施加在哪些端点。

---

### 3.9 Pointer — 算法指针标签

**工厂**：`new Pointer(engine, options)` / `createPointer(engine, options)`

```javascript
new Pointer(engine, {
  label: 'i',
  position,
  target: node,              // GameObject 或 getter () => obj | null
  height: 12,
  width,                     // 省略则按 label 长度估算
  color: '#8b6f7b',
})
```

- 圆角矩形标签 + Hermite 曲线指向 `target`。
- `target` 为 null 时在接线端显示 ∅。
- 曲线起点为标签 **右边缘中点**（`anchorPosition()`）。
- 内置 `Link.hermite`，`pointerLine: true`。

**方法**：`setTarget(targetOrGetter)`、`resolveTarget()`、`isNull()`、`containsPoint(world)`

---

## 4. 动画参数常量

来自 `sortAnimOptions.js`，SDK 已 re-export：

| 常量 | 用途 |
|------|------|
| `SORT_ANIM_OPTS` | 排序场景弹簧参数（较快到位） |
| `INIT_ANIM_OPTS` | 初始化：`SORT_ANIM_OPTS` + `sling: false` |
| `HEAP_NODE_OPTS` | `{ mass: 3 }`，堆节点略轻 |
| `HEAP_MOUNT_OPTS` | 堆落槽弹簧参数 |
| `HEAP_DESCEND_OPTS` | 堆/BST 中间下探步（`progressRatio: 0.5` 等） |

典型用法：

```javascript
yield list.animSetAt(i, node, INIT_ANIM_OPTS)
yield list.animSwap(i, j, SORT_ANIM_OPTS)
yield heap.animDescendStep(parent, node, 'left', HEAP_DESCEND_OPTS)
```

---

## 5. 代码展示器

右侧「算法代码」面板，用于同步高亮 Python 伪代码与当前步骤。

### 5.1 API

| 函数 | 说明 |
|------|------|
| `setCodePanel({ source })` | 显示面板并设置完整源码字符串（含换行） |
| `codeStep(lines, description, vars?)` | 高亮行号数组 + 步骤描述 + 可选变量 chips |
| `resetCodeStep()` | 清空高亮与描述，保留 source |
| `clearCodePanel()` | 隐藏面板并重置 |

**参数说明**

- `lines`：`number[]`，**1-based** 行号（与编辑器行号一致）。
- `description`：当前步骤中文说明。
- `vars`：`Record<string, unknown>`，如 `{ i: 2, j: 3, arr: [3,1,4] }`。

### 5.2 典型流程

```javascript
const {setCodePanel, codeStep, resetCodeStep, clearCodePanel} = sdk

setCodePanel({ source: BUBBLE_SORT_PY })

function* sort() {
  codeStep([2], '外层循环：第 i 轮', { i: 0 })
  // ...
  resetCodeStep()
}

// cleanup 中：
clearCodePanel()
```

参考：`examples/bubble-sort.scene.js` 及各类排序示例。

---

## 6. 指针与指针线

### 6.1 全局开关

画布右下角「指针线」按钮控制 `engine.showPointerLines`。为 `false` 时，所有 `pointerLine: true` 的 Hermite 连线隐藏。

### 6.2 ScenePointerBag

管理多个 Pointer，锚点在结构 **左侧**，竖直排列，随舞台内容自动偏移。

```javascript
const {ScenePointerBag, POINTER_Y} = sdk
const bag = new ScenePointerBag()

bag.setAnchorFromArrayList(list)           // 根据 ArrayList 边界设锚点
bag.setAnchorFromHeap(heap)
bag.setAnchorFromGrid(grid)
bag.setAnchorFromHeapAndArrayList(heap, list)
bag.setAnchorFromBstAndArrayList(bst, list)
bag.setAnchorFromGrids([grid1, grid2])

bag.refreshAnchor()  // 结构移动后刷新

bag.addArraySlot(engine, 'i', () => list, () => i, POINTER_Y.slot0, '#F5A623')
bag.addHeapSlot(engine, 'parent', () => heap, () => parentIdx, POINTER_Y.slot1, '#888')
bag.addGridSlot(engine, 'dp', () => grid, () => r, () => c, POINTER_Y.slot2, '#50C878')
bag.addTarget(engine, 'p', () => list.get(pIdx), POINTER_Y.slot0, '#8b6f7b')

bag.destroy()  // 场景清理时
```

**POINTER_Y**（相对锚点 centerY 的 Y 偏移）

| 键 | 偏移 |
|----|------|
| `slot0` | -52 |
| `slot1` | -16 |
| `slot2` | 20 |
| `slot3` | 56 |
| `slot4` | 92 |
| `slot5` | 128 |

### 6.3 边界工具

| 函数 | 返回 |
|------|------|
| `arrayListBounds(list)` | `{ left, right, top, bottom, centerY }` |
| `heapBounds(heap)` | 同上 |
| `gridBounds(grid)` | 同上 |
| `bstBounds(bst)` | 同上 |
| `linkedListBounds(list)` | 同上 |
| `mergeContentBounds(...parts)` | 合并多个边界 |
| `pointerAnchorFromBounds(bounds, { gap?, centerY? })` | `{ x, centerY }` 指针列锚点 |
| `linkedListPointerAnchor(list, { gap? })` | 链表专用锚点 |

**LINKED_LIST_POINTER_Y**：`{ p: -36, prev: 12 }` — 链表场景 p/prev 竖直间距。

参考：`examples/linked-list.scene.js`、`examples/dp.scene.js`。

---

## 7. 场景输入与 Scene API

### 7.1 `meta.input` 类型

`type` 必须是以下之一（侧栏表单由宿主渲染，**不可自定义新 type**）：

| type | 侧栏 UI | 主按钮默认文案 | `run(params)` 参数 |
|------|---------|----------------|-------------------|
| `'numbers'` | 多行文本 + 随机生成 | 确认并播放 | `{ values: string }` 空格分隔数字 |
| `'heap-values'` | 同 numbers | 确认并播放 | `{ values: string }` |
| `'step'` | 无输入框，仅主按钮 | **确认** | `{}` |
| `'array2d'` | 辅助按钮 + 主按钮 | **确认尾插** | `{}` 或 `{ action: 'swap-rows' \| 'swap-cols' }` |
| `'linkedlist'` | 仅辅助按钮（无主按钮） | — | `{ action: 'push-front' \| 'init-p' \| ... }` |
| `'grid'` | 行数/列数 | 确认并播放 | `{ rows, cols }` |
| `'matrix'` | m/n/p | 确认并播放 | `{ m, n, p }` |

主按钮文案可由 `confirmLabel` 覆盖（见下）。`type` 决定侧栏**有哪些控件**，不是场景算法本身。

### 7.2 input 配置字段

```javascript
input: {
  type: 'numbers',           // 必填
  title: '冒泡排序',
  description: '输入待排序数字，空格分隔',
  confirmLabel: '开始演示',  // 可选：覆盖主确认按钮文案
  placeholder: '42 18 65',     // numbers / heap-values
  maxCount: 24,                // numbers / heap-values；也用于随机生成数量

  // grid
  defaultRows: 4, defaultCols: 5,
  maxRows: 6, maxCols: 8,

  // matrix
  defaultM: 2, defaultN: 3, defaultP: 2,
  maxM: 4, maxN: 5, maxP: 4,
}
```

若 `meta.input` 省略，加载器会按 `meta.id` 或函数名（如 `createBubbleSortScene` → `bubble`）尝试匹配内置配置表（`sceneInputConfig.js`）。

### 7.3 侧栏自由度说明

当前模型是 **固定 type → 固定侧栏模板**（实现在 `App.vue`）。场景只能：

- 选一种 `type`，获得对应的输入控件与 `run(params)` 形状；
- 用 `title` / `description` / `confirmLabel` 改文案；
- 对 `linkedlist`、`array2d` 等，通过 `run({ action })` 区分辅助按钮。

**不能**在场景文件里声明全新表单控件（例如「选起点/终点下拉框」），除非扩展宿主 `App.vue` 或新增 `type`。

因此文档 + 示例无法覆盖所有宿主 UI 细节；若 AI 只读 `SCENE-SDK.md` 与 `examples/`，可能写出语义正确但按钮文案不符预期的 `type: 'step'` 场景——这属于宿主 bug（曾将 step 与 array2d 共用「确认尾插」），已在宿主侧修正。自定义按钮文字请用 `confirmLabel`。

### 7.4 解析用户输入示例

```javascript
function parseValues(raw) {
  return String(raw ?? '')
    .trim()
    .split(/\s+/)
    .map(Number)
    .filter(v => !isNaN(v))
}

run({ values: raw }) {
  const values = parseValues(raw)
  if (values.length === 0) return { ok: false, error: '未识别到有效数字' }
  if (values.length > MAX) return { ok: false, error: `最多 ${MAX} 个` }
  engine.startCoroutine(buildAndSort(values))
  return { ok: true }
}
```

---

## 8. 协程与动画编写模式

### 8.1 启动协程

```javascript
engine.startCoroutine(function* () {
  yield list.animSetAt(0, node, INIT_ANIM_OPTS)
  yield 0.15                    // 等待 0.15 秒
  yield                         // 等待一帧
  yield somePromise             // 等待 Promise
}())
```

### 8.2 yield 语义

| yield 值 | 行为 |
|----------|------|
| `Promise` | 暂停至 resolve |
| `number` | 暂停指定 **秒**（受 `timeScale` 影响） |
| `undefined` / 无值 | 暂停一帧 |
| `return` | 协程结束 |

### 8.3 并发动画

```javascript
yield Promise.all([
  list.animSwap(i, j, SORT_ANIM_OPTS),
  bag.refreshAnchor && Promise.resolve(),
])
```

### 8.4 停止与 busy

```javascript
stop() {
  engine.stopCoroutines()   // 终止所有协程
  clearStage(engine)        // 销毁 GameObject（保留 __coroutine_host）
  resetCodeStep()
  bag?.destroy()
}

isBusy: () => engine.isAnimating || manualFlag
```

### 8.5 清空舞台

```javascript
function clearStage(engine, keep = new Set(['__coroutine_host'])) {
  for (const obj of [...engine.objects]) {
    if (keep.has(obj.name)) continue
    engine.destroyGameObject(obj)
  }
}
```

### 8.6 节点高亮模式

```javascript
node._baseColor = node.color
node.color = '#F5A623'
// 恢复
node.color = node._baseColor
```

参考各排序示例中的 `setHighlight` / `resetHighlight`。

---

## 9. 物理引擎

底层 2D 物理沙盒，Prefab 与动画 helper 均构建于其上。场景作者通常 **直接使用 Prefab + anim\***；需要自定义行为时再深入本节。

### 9.1 Engine

宿主在 `initApp` 中创建，场景通过 `createScene(engine, sdk)` 获得实例。

**构造选项**（宿主已配置，了解即可）

```javascript
new Engine({
  calculateFPS: 120,
  constraintIterations: 8,
  canvas,
  viewport: { originX, originY, scale: 4.5 },
})
```

**常用属性**

| 属性 | 说明 |
|------|------|
| `objects` | 所有 GameObject |
| `timeScale` | 模拟倍率（0=暂停） |
| `showPointerLines` | 指针线全局开关 |
| `viewport` | `{ originX, originY, scale }` 视口 |
| `isAnimating` | 是否有活跃协程 |
| `_sceneApi` | 当前 Scene API（内部） |

**常用方法**

| 方法 | 说明 |
|------|------|
| `createGameObject(name, { position, color })` | 创建空 GameObject |
| `destroyGameObject(obj)` | 销毁（含 onDestroy、组件注销） |
| `startCoroutine(generator)` | 启动动画协程 |
| `stopCoroutines()` | 停止全部协程 |
| `createLink(a, b, kindOrOptions, legacy?)` | Link 工厂 |
| `destroyLink(link)` | 销毁 Link |
| `screenToWorld(sx, sy)` / `worldToScreen(wx, wy)` | 坐标转换 |
| `renderFrame(ctx, w, h)` | 渲染一帧 |

**主循环阶段**（每 fixedUpdate）：CLEAN → EVENT → COMPONENTS → PHYSICS → UPDATE → COLLISION × N → CONSTRAINT × N → finalize

### 9.2 GameObject 与 Component

**GameObject**

```javascript
const obj = engine.createGameObject('ball', { position: new Vector2(0, 0), color: '#4A90D9' })
obj.addComponent(new RigidBody({ ... }))
obj.getComponent(RigidBody)
obj.destroy()
```

每个 GameObject 自带 `Transform` 组件；`color` 供 Render 使用。

**Component 生命周期**：`onAttach` → 注册到对应 `ComponentExecutor` → 每帧 `update` → `onDetach`

**UpdateStage**（组件静态字段 `updateStage`）

| 阶段 | 典型组件 |
|------|----------|
| `CLEAN` | 清理 |
| `EVENT` | 事件 |
| `COMPONENTS` | AnimationScheduler、ArrayListSlotSync |
| `PHYSICS` | RigidBody 施力 |
| `UPDATE` | Transform 积分 |
| `COLLISION` | 碰撞 |
| `CONSTRAINT` | Spring、Polar、Distance |
| `RENDER` | 各类 Render |

### 9.3 Vector2

```javascript
Vector2.zero()
v.add(w) / v.sub(w) / v.mul(s) / v.copy()
v.distanceBetween(w)
Vector2.unitX() / Vector2.unitY()
```

### 9.4 Transform 与 PositionSetStrategy

Verlet 积分：`x' = 2x − x_prev + a·dt²`

```javascript
transform.setPosition(pos, PositionSetStrategy.CLEAN_SPEED)  // 默认，清零速度
transform.setPosition(pos, PositionSetStrategy.HOLD_SPEED)   // 保留速度
transform.setPosition(pos, PositionSetStrategy.POSITION_ONLY)
transform.addAcceleration(acc)
```

### 9.5 内置组件概览

| 组件 | 说明 |
|------|------|
| `RigidBody` | `{ mass, gravity, isKinematic }` |
| `RoundCollider` | 圆形碰撞体，半径 |
| `SpringConstraint` | 通过 Link.spring 挂载 |
| `PolarSpringConstraint` | 极角 + 距离约束 |
| `DistanceConstraint` | 固定距离 |
| `DragForce` | 线性阻尼 |
| `RepulsionForce` | 排斥力 |
| `MouseDrag` | `(stiffness, radius?, hitTest?)` 鼠标拖拽 |
| `Trigger` | `(predicate, callback, { once })` 条件触发 |
| `NodeValue` | 节点数值数据 |
| `Render` / `NodeRender` / `ArrayListRender` / … | 渲染 |

### 9.6 动画 Helper（physics/function）

| 函数 | 说明 |
|------|------|
| `animSlingTo(anchor, target, options)` | 临时极坐标甩动，到位销毁 Link |
| `animOneWaySlingTo(anchor, target, options)` | `reaction: 'B'`，只拉动 target |
| `animOneWaySlingToChild(anchor, target, side, options)` | 沿堆子方向单向甩 |
| `animOneWaySlingToPoint(anchor, target, targetPos, options)` | 甩向真实世界坐标（堆/BST 下探） |
| `attachPolarLink(anchor, target, options)` | 永久极坐标 Link |
| `isAtPolarSlot(anchor, target, angle, dist, thresholds?)` | 极坐标到位判定 |
| `isAtHeapDescentSlot(...)` | 堆下探最终落槽判定 |
| `isAtDescentStepProgress(...)` | 下探中间步判定（`progressRatio`） |
| `polarAngleDeg(from, to)` | 世界连线极角 |
| `angleDiffDeg(a, b)` | 角度最小差 |

`animSlingTo` / `animOneWaySlingToPoint` 常用 options：`angle`、`distance`、`stiffness`、`angleStiffness`、`distanceStiffness`、阻尼、软区、`maxForce`、`timeout`、`arrivalCheck`（自定义到位函数）、`descent`、`progressRatio`

### 9.7 Hermite 曲线工具

| 函数 | 说明 |
|------|------|
| `hermiteToBezier(...)` | 转 Bézier 控制点 |
| `strokeHermite(ctx, ...)` | 绘制 |
| `jumpSkipTangentDirs(...)` | 跳线切线方向 |

用于 Link.hermite / Pointer 内部，自定义连线时可引用。

### 9.8 渲染管线

`renderFrame(engine, ctx, width, height)` 遍历 `RENDER` 阶段组件绘制。Prefab 自带 Render 组件，一般无需手动调用。

---

## 10. SDK 完整导出清单

`sceneSdk.js` 聚合导出（用户场景通过 `sdk` 或兼容 import 使用）：

### 10.1 physics/index.js（核心 + Prefab）

**引擎核心**：`Engine`、`GameObject`、`Component`、`Constraint`、`ComponentExecutor`、`UpdateStage`

**数学**：`Vector2`、`invSqrt`、`sqrt`

**Transform**：`Transform`、`PositionSetStrategy`

**组件**：`RigidBody`、`RoundCollider`、`DistanceConstraint`、`SpringConstraint`、`SoftAngleConstraint`、`PolarSpringConstraint`、`RepulsionForce`、`DragForce`、`MouseDrag`、`Trigger`、`NodeValue`、`Render`、`NodeRender`、`ArrayListRender`、`LinkedListRender`、`Array2DRender`、`LinkRender`、`PointerRender`

**Prefab**：`ArrayList`、`ArrayListOrientation`、`createList`、`LinkedList`、`LinkedListOrientation`、`createLinkedList`、`Array2D`、`createArray2D`、`Heap`、`createHeap`、`heapSlotPosition`、`heapIndexDepth`、`heapParentIndex`、`heapChildIndex`、`createHeapSlot`、`BstTree`、`createBstTree`、`Node`、`createNode`、`DEFAULT_NODE_COLOR`、`hslForValue`、`heapChildSlotPosition`、`heapAngle`、`Link`、`createLink`、`Pointer`、`createPointer`

**动画**：`animSlingTo`、`attachPolarLink`、`isAtPolarSlot`、`isAtHeapDescentSlot`、`isAtDescentStepProgress`、`polarAngleDeg`、`angleDiffDeg`、`animOneWaySlingTo`、`animOneWaySlingToChild`、`animOneWaySlingToPoint`、`animSlingToPoint`、`attachZeroSpring`、`isAtPoint`

**Hermite**：`hermiteToBezier`、`hermiteTangentLength`、`hermiteTangents`、`strokeHermite`、`unitDirectionScreenDeg`、`jumpSkipTangentDirs`

**渲染**：`renderFrame`

### 10.2 场景专用

| 导出 | 来源 |
|------|------|
| `registerSceneApi`、`unregisterSceneApi` | sceneApi.js |
| `setCodePanel`、`clearCodePanel`、`codeStep`、`resetCodeStep` | sceneCodePanel.js |
| `ScenePointerBag`、`POINTER_Y`、`LINKED_LIST_POINTER_Y` | scenePointerKit.js |
| `arrayListBounds`、`heapBounds`、`gridBounds`、`bstBounds`、`linkedListBounds`、`mergeContentBounds`、`pointerAnchorFromBounds`、`linkedListPointerAnchor` | scenePointerKit.js |
| `SORT_ANIM_OPTS`、`INIT_ANIM_OPTS`、`HEAP_NODE_OPTS`、`HEAP_MOUNT_OPTS`、`HEAP_DESCEND_OPTS` | sortAnimOptions.js |

---

## 11. 示例场景索引

路径均相对于仓库根目录 `examples/`。

| 文件 | 说明 | 重点 API |
|------|------|----------|
| `demo.scene.js` | **推荐模板**；数组插入 | `createScene(engine,sdk)`、`INIT_ANIM_OPTS` |
| `array.scene.js` | 一维数组逐步写入 | `type:'step'` |
| `array2d.scene.js` | 二维数组 | `Array2D`、`swap-rows/cols` |
| `linked-list.scene.js` | 链表操作 | `LinkedList`、指针 p/prev |
| `bubble-sort.scene.js` | 冒泡排序 | 代码面板 + ScenePointerBag |
| `insertion-sort.scene.js` | 插入排序 | 同上 |
| `selection-sort.scene.js` | 选择排序 | 同上 |
| `shell-sort.scene.js` | 希尔排序 | 同上 |
| `merge-sort.scene.js` | 归并排序 | 辅助数组 |
| `quick-sort.scene.js` | 快速排序 | 分区指针 |
| `heap-sort.scene.js` | 堆排序 | `Heap`、`HEAP_*_OPTS` |
| `heap-sift-up.scene.js` | 堆插入 sift-up | `type:'heap-values'` |
| `bst-sort.scene.js` | BST 排序 | `BstTree` |
| `dp.scene.js` | 唯一路径 DP | `type:'grid'`、双网格指针 |
| `matrix.scene.js` | 矩阵乘法 | `type:'matrix'`、多 Array2D |

本地验证：启动 dev server → 「打开场景」→ 选择 `examples/` 下任意 `.scene.js`。

---

## 12. 限制与排错

### 12.1 限制

- 仅支持上传 **单个 `.js` 文件**，不能附带资源包或 npm 依赖。
- 不能使用 **非相对** 的 import（如 `https://...`、包名）。
- Blob 模块无文件路径；除加载器自动转换的相对 import 外，应使用 `sdk` 注入。
- 侧栏 input **type 固定枚举**，不能扩展新表单类型。
- 同一会话多次上传同名场景会注册多个 id（若 meta.id 含时间戳则唯一）。

### 12.2 常见错误

| 错误信息 | 原因 | 处理 |
|----------|------|------|
| `场景须导出 createScene...` | 缺少入口函数 | 添加 `export function createScene` |
| `Failed to resolve module specifier` | 非法 import | 改用 `sdk` 解构或 examples 中的相对 import 写法 |
| `加载失败：...` | 语法错误或运行时 import 失败 | 检查控制台；在浏览器 devtools 调试 |
| 侧栏无操作栏 | 未配置 `meta.input` | 添加 `input` 或匹配 id 的配置表 |
| 动画不暂停 | 未接 `timeScale` | 宿主已接；协程 yield 数字会受倍率影响 |
| 指针线不显示 | `showPointerLines === false` | 点击右下角「指针线」 |

### 12.3 开发建议

1. 从 `examples/demo.scene.js` 复制骨架，逐步替换算法逻辑。
2. 复杂场景对照 `examples/` 下同类算法文件。
3. `cleanup` 中销毁 `ScenePointerBag`、清空代码面板、重置 busy 标志。
4. `run()` 内先校验输入再 `startCoroutine`，避免半启动状态。
5. 排序类场景复用 `SORT_ANIM_OPTS` / `INIT_ANIM_OPTS`，保持动画节奏一致。

---

*文档版本与代码同步；若 API 行为与本文冲突，以 `examples/` 与源码为准。*
