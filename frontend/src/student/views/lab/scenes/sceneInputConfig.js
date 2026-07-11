/** @typedef {'numbers'|'heap-values'|'step'|'array2d'|'linkedlist'|'grid'|'matrix'} SceneInputType */

/**
 * @typedef {object} SceneInputConfig
 * @property {SceneInputType} type
 * @property {string} [title]
 * @property {string} [description]
 * @property {string} [placeholder]
 * @property {string} [confirmLabel] - 主确认按钮文案；省略则按 type 使用默认
 * @property {number} [maxCount]
 * @property {number} [defaultRows]
 * @property {number} [defaultCols]
 * @property {number} [maxRows]
 * @property {number} [maxCols]
 * @property {number} [defaultM]
 * @property {number} [defaultN]
 * @property {number} [defaultP]
 * @property {number} [maxM]
 * @property {number} [maxN]
 * @property {number} [maxP]
 * @property {number} [min] - numbers 且 maxCount=1 时，平台侧栏可校验整数下界
 * @property {number} [max] - numbers 且 maxCount=1 时，平台侧栏可校验整数上界
 */

/** @type {Record<string, SceneInputConfig>} */
export const SCENE_INPUT_CONFIG = {
  bubble: {
    type: 'numbers',
    title: '冒泡排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
  insertion: {
    type: 'numbers',
    title: '插入排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
  selection: {
    type: 'numbers',
    title: '选择排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
  shell: {
    type: 'numbers',
    title: '希尔排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
  merge: {
    type: 'numbers',
    title: '归并排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
  quick: {
    type: 'numbers',
    title: '快速排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 24,
  },
  'heap-sort': {
    type: 'numbers',
    title: '堆排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 15,
  },
  'bst-sort': {
    type: 'numbers',
    title: '二叉排序树排序',
    description: '输入待排序数字，空格分隔',
    placeholder: '42 18 65 91 33',
    maxCount: 12,
  },
  'heap-sift-up': {
    type: 'heap-values',
    title: '堆插入',
    description: '输入要插入的值（10–99 推荐），空格分隔',
    placeholder: '42 18 65',
    maxCount: 15,
  },
  array: {
    type: 'step',
    title: '一维数组',
    description: '每次确认随机写入一个节点到下一槽位，写满后循环覆盖',
  },
  array2d: {
    type: 'array2d',
    title: '二维数组',
    description: '确认写入随机节点；也可交换第 0、1 行或列',
  },
  'linked-list': {
    type: 'linkedlist',
    title: '链表',
    description: '头插建表；尾插请用 p 走到末节点后「p 后插入」',
  },
  dp: {
    type: 'grid',
    title: '唯一路径 DP',
    description: '设置网格尺寸后演示填表过程',
    defaultRows: 4,
    defaultCols: 5,
    maxRows: 6,
    maxCols: 8,
  },
  matrix: {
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

/** @param {string} sceneId */
export function getSceneInputConfig(sceneId) {
  return SCENE_INPUT_CONFIG[sceneId] ?? null
}

/** @param {number} maxCount */
export function randomSequenceCount(maxCount) {
  return Math.max(1, Math.floor(maxCount * 2 / 3))
}

/**
 * @param {number} maxCount
 * @returns {string}
 */
export function generateRandomSequence(maxCount) {
  const count = randomSequenceCount(maxCount)
  const values = Array.from({length: count}, () => Math.floor(Math.random() * 90) + 10)
  return values.join(' ')
}
