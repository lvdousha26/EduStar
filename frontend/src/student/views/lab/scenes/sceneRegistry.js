/** @typedef {import('./sceneInputConfig.js').SceneInputConfig} SceneInputConfig */

/** @typedef {{
 *   id: string,
 *   name: string,
 *   group: string,
 *   hint: string,
 *   create: (engine: import('../physics/Engine.js').Engine) => void,
 *   cleanupKey: string,
 *   input?: SceneInputConfig,
 *   serverFileId?: number,
 * }} SceneDef */

/** @type {Map<string, SceneDef>} */
const sceneMap = new Map()

/** @param {SceneDef} scene */
export function registerScene(scene) {
  sceneMap.set(scene.id, scene)
}

/** @returns {SceneDef[]} */
export function getScenes() {
  return [...sceneMap.values()]
}

/** @returns {{ label: string, scenes: SceneDef[] }[]} */
export function getSceneGroups() {
  const order = []
  /** @type {Map<string, SceneDef[]>} */
  const byLabel = new Map()
  for (const scene of sceneMap.values()) {
    const label = scene.group || '未分类'
    if (!byLabel.has(label)) {
      byLabel.set(label, [])
      order.push(label)
    }
    byLabel.get(label).push(scene)
  }
  return order.map(label => ({label, scenes: byLabel.get(label) ?? []}))
}

/** @param {string|null|undefined} id */
export function getSceneById(id) {
  if (!id) return null
  return sceneMap.get(id) ?? null
}

/** @deprecated */
export const registerUserScene = registerScene

/** @deprecated */
export const getUserScenes = getScenes

/** @deprecated */
export const getUserSceneGroups = getSceneGroups
