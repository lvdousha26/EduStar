/**
 * @typedef {{ lines?: number[], description?: string, vars?: Record<string, unknown> }} CodeStep
 * @typedef {{ visible: boolean, source: string, lines: number[], description: string, vars: Record<string, unknown> }} CodePanelState
 */

/** @type {CodePanelState} */
let state = {
  visible: false,
  source: '',
  lines: [],
  description: '',
  vars: {},
}

/** @type {Set<(s: CodePanelState) => void>} */
const listeners = new Set()

/** @param {(s: CodePanelState) => void} fn */
export function subscribeCodePanel(fn) {
  listeners.add(fn)
  fn({...state})
  return () => listeners.delete(fn)
}

function emit() {
  const snapshot = {...state}
  for (const fn of listeners) fn(snapshot)
}

/** @returns {CodePanelState} */
export function getCodePanelState() {
  return {...state}
}

/** @param {{ source: string }} panel */
export function setCodePanel({source}) {
  state = {
    visible: true,
    source,
    lines: [],
    description: '',
    vars: {},
  }
  emit()
}

/** @param {CodeStep} step */
export function updateCodeStep({lines = [], description = '', vars = {}}) {
  if (!state.visible) return
  state = {...state, lines, description, vars}
  emit()
}

export function clearCodePanel() {
  state = {
    visible: false,
    source: '',
    lines: [],
    description: '',
    vars: {},
  }
  emit()
}
