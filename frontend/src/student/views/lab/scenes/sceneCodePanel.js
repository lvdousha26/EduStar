import {setCodePanel, updateCodeStep, clearCodePanel} from '../codePanel/codePanelBridge.js'

export {setCodePanel, clearCodePanel}

/**
 * @param {number[]} lines
 * @param {string} description
 * @param {Record<string, unknown>} [vars]
 */
export function codeStep(lines, description, vars = {}) {
  updateCodeStep({lines, description, vars})
}

export function resetCodeStep() {
  updateCodeStep({lines: [], description: '', vars: {}})
}
