import {getSceneInputConfig} from './sceneInputConfig.js'

/** @typedef {import('./sceneInputConfig.js').SceneInputConfig} SceneInputConfig */

/** @type {Record<string, string>} */
const CREATE_FN_SCENE_ID = {
  BubbleSort: 'bubble',
  InsertionSort: 'insertion',
  SelectionSort: 'selection',
  ShellSort: 'shell',
  MergeSort: 'merge',
  QuickSort: 'quick',
  HeapSort: 'heap-sort',
  BstSort: 'bst-sort',
  HeapSiftUp: 'heap-sift-up',
  Array: 'array',
  Array2D: 'array2d',
  LinkedList: 'linked-list',
  Dp: 'dp',
  MatrixMultiply: 'matrix',
}

/**
 * @param {string} fnName
 * @returns {string|null}
 */
function inferSceneIdFromCreateFn(fnName) {
  const match = fnName.match(/^create(\w+)Scene$/)
  if (!match) return null
  return CREATE_FN_SCENE_ID[match[1]] ?? null
}

/**
 * @param {UserSceneMeta} meta
 * @param {Function} createSceneFn
 * @param {string} fileName
 * @returns {SceneInputConfig|null}
 */
export function resolveUserSceneInput(meta, createSceneFn, fileName) {
  if (meta.input) return meta.input

  if (meta.id) {
    const byId = getSceneInputConfig(meta.id)
    if (byId) return byId
  }

  const byFn = inferSceneIdFromCreateFn(createSceneFn.name)
  if (byFn) {
    const cfg = getSceneInputConfig(byFn)
    if (cfg) return cfg
  }

  for (const [key, value] of Object.entries(CREATE_FN_SCENE_ID)) {
    if (fileName.includes(key)) {
      const cfg = getSceneInputConfig(value)
      if (cfg) return cfg
    }
  }

  return null
}

/**
 * @typedef {object} UserSceneMeta
 * @property {string} [id]
 * @property {string} [name]
 * @property {string} [group]
 * @property {string} [hint]
 * @property {SceneInputConfig} [input]
 */
