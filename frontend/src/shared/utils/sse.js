import { getAccessToken } from './auth'

export function createSSEStream({ url, body, onMessage, onDone, onError }) {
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
        onError?.(new Error(err.message || `HTTP ${response.status}`))
        return
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''
      let fullText = ''

      let currentEvent = 'message'

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() || ''

        for (const line of lines) {
          if (line.startsWith('event:')) {
            currentEvent = line.slice(6).trim()
            continue
          }
          if (!line.startsWith('data:')) continue
          const data = line.slice(5).trim()
          if (!data) continue

          if (data === '[DONE]') {
            complete = true
            onDone?.(fullText)
            return
          }

          // 尝试 JSON 解析（可能是工具调用等结构化事件）
          try {
            const parsed = JSON.parse(data)
            if (parsed.type) {
              onMessage?.({ event: currentEvent, ...parsed })
              continue
            }
            const delta = parsed.choices?.[0]?.delta?.content
            if (delta) {
              fullText += delta
              onMessage?.({ event: currentEvent, delta, fullText })
              continue
            }
          } catch {
            // 纯文本 chunk
          }
          fullText += data
          onMessage?.({ event: currentEvent, delta: data, fullText })
        }
      }

      if (!complete) {
        onDone?.(fullText)
      }
    } catch (e) {
      if (e.name !== 'AbortError') {
        onError?.(e)
      }
    }
  }

  start()

  return {
    abort: () => controller.abort(),
  }
}
