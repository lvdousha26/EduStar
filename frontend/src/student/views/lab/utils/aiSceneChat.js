export const TOOL_LABELS = {
  read_sdk_doc: '读取 SDK 文档',
  list_examples: '列出官方示例',
  read_example: '读取示例场景',
  list_sdk_sources: '浏览 SDK 源码',
  read_sdk_source: '读取 SDK 源码',
  read_draft: '读取当前草稿',
  read_base_scene: '读取底板场景',
  patch_draft: '局部修改草稿',
  write_draft: '写入场景草稿',
}

export function toolDisplayName(tool) {
  return TOOL_LABELS[tool] || tool || '工具调用'
}

/** 同步 AI 场景对话：等待全部生成后一次性返回。 */
export async function sendAiSceneChat(sessionId, message) {
  const { default: request } = await import('@/shared/utils/request')
  const res = await request.post(`/ai-scene/sessions/${sessionId}/chat`, { message }, {
    timeout: 300000,
  })
  return res.data
}
