/** 用户场景通过绝对 URL 引用 SDK（Blob 模块无法解析相对 import） */

/** @returns {string} */
export function getSceneSdkUrl() {
  if (import.meta.env.DEV) {
    // 开发模式：用当前文档 origin + 实际文件路径
    return new URL('/src/student/views/lab/scenes/sceneSdk.js', window.location.origin).href
  }
  return new URL('./scene-sdk.js', window.location.href).href
}
