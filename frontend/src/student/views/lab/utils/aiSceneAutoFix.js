/**
 * @param {import('../scenes/sceneInputConfig.js').SceneInputConfig|null|undefined} inputConfig
 * @param {{
 *   formValues?: string,
 *   formRows?: number,
 *   formCols?: number,
 *   formM?: number,
 *   formN?: number,
 *   formP?: number,
 *   lastRunParams?: Record<string, unknown>,
 * }} formState
 */
export function formatSidebarRawInput(inputConfig, formState) {
  if (!inputConfig) return '(未配置 meta.input)'

  switch (inputConfig.type) {
    case 'numbers':
    case 'heap-values':
      return formState.formValues ?? ''
    case 'grid':
      return `rows=${formState.formRows}, cols=${formState.formCols}`
    case 'matrix':
      return `m=${formState.formM}, n=${formState.formN}, p=${formState.formP}`
    case 'step':
      return '(无文本输入，点击确认触发)'
    case 'linkedlist':
    case 'array2d': {
      const action = formState.lastRunParams?.action
      return action ? `action=${action}` : '(辅助按钮，无文本输入)'
    }
    default:
      return JSON.stringify(formState.lastRunParams ?? {})
  }
}

/**
 * @param {'加载'|'运行'|'动画'|string} stage
 * @param {unknown} error
 * @param {{ sceneName?: string, sidebarInput?: string }} [context]
 */
export function formatSceneErrorReport(stage, error, context = {}) {
  const message = error instanceof Error ? error.message : String(error ?? '未知错误')
  const stack = error instanceof Error && error.stack ? error.stack : ''

  const lines = [
    `场景出错（阶段：${stage}），请 read_draft 修复并 write_draft。`,
  ]

  if (context.sceneName) {
    lines.push(`场景：${context.sceneName}`)
  }

  if (context.sidebarInput != null && context.sidebarInput !== '') {
    lines.push(`右侧栏原始输入：${context.sidebarInput}`)
  } else if (context.sidebarInput === '') {
    lines.push('右侧栏原始输入：(空)')
  }

  lines.push('', '--- 错误信息 ---', message)

  if (stack) {
    lines.push('', '--- 堆栈 ---', stack)
  }

  return lines.join('\n')
}
