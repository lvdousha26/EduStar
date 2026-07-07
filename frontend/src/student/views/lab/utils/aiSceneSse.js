import { getAccessToken } from '@/shared/utils/auth'

/**
 * AI 场景创作 SSE 流（支持命名事件：thinking / tool_start / tool_done / message / draft_updated / done / error）
 */
export function createAiSceneSSEStream({ url, body, handlers }) {
  const token = getAccessToken()
  const controller = new AbortController()
  let complete = false

  async function start() {
    try {
      const response = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(body),
        signal: controller.signal,
      })

      if (!response.ok) {
        const err = await response.json().catch(() => ({ message: '请求失败' }))
        handlers.onError?.(new Error(err.message || `HTTP ${response.status}`))
        return
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''
      let currentEvent = 'message'

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() || ''

        for (const rawLine of lines) {
          const line = rawLine.trimEnd()
          if (!line) continue

          if (line.startsWith('event:')) {
            currentEvent = line.slice(6).trim()
            continue
          }

          if (!line.startsWith('data:')) continue
          const data = line.slice(5).trim()
          if (!data) continue

          if (data === '[DONE]' && currentEvent === 'done') {
            complete = true
            handlers.onDone?.()
            return
          }

          dispatchEvent(currentEvent, data, handlers)
        }
      }

      if (!complete) {
        handlers.onDone?.()
      }
    } catch (e) {
      if (e.name !== 'AbortError') {
        handlers.onError?.(e)
      }
    }
  }

  start()

  return {
    abort: () => controller.abort(),
  }
}

function dispatchEvent(event, data, handlers) {
  switch (event) {
    case 'thinking':
      handlers.onThinking?.(data)
      break
    case 'tool_start':
      handlers.onToolStart?.(parseJson(data))
      break
    case 'tool_done':
      handlers.onToolDone?.(parseJson(data))
      break
    case 'message':
      handlers.onMessage?.(data)
      break
    case 'draft_updated':
      handlers.onDraftUpdated?.()
      break
    case 'done':
      if (data === '[DONE]') handlers.onDone?.()
      break
    case 'error':
      handlers.onError?.(new Error(data || 'AI服务暂时不可用'))
      break
    default:
      handlers.onMessage?.(data)
  }
}

function parseJson(data) {
  try {
    return JSON.parse(data)
  } catch {
    return { raw: data }
  }
}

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
