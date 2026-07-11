/**
 * @typedef {object} SceneApi
 * @property {() => boolean} isBusy
 * @property {() => void} stop
 * @property {(params: Record<string, unknown>) => { ok: true } | { ok: false, error: string }} run
 */

/**
 * @param {import('../physics/Engine.js').Engine} engine
 * @param {SceneApi} api
 */
export function registerSceneApi(engine, api) {
  engine._sceneApi = api
}

/**
 * @param {import('../physics/Engine.js').Engine} engine
 */
export function unregisterSceneApi(engine) {
  engine._sceneApi = null
}
