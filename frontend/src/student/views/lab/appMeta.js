/** 应用对外展示名称（浏览器标签、画板标题等） */
export const APP_TITLE = '算法演示'

/** @param {string} [sceneName] */
export function formatDocumentTitle(sceneName) {
  return sceneName ? `${sceneName} · ${APP_TITLE}` : APP_TITLE
}
