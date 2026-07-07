/** @typedef {import('./sceneInputConfig.js').SceneInputConfig} SceneInputConfig */

/**
 * @param {unknown} raw
 * @returns {number[]}
 */
export function parseNumberList(raw) {
  return String(raw ?? '')
    .trim()
    .split(/\s+/)
    .map(Number)
    .filter(v => !Number.isNaN(v))
}

/**
 * 平台侧栏统一校验（与具体场景无关）。场景 run() 内仍应做业务校验（如顶点编号范围）。
 * @param {SceneInputConfig|null|undefined} config
 * @param {Record<string, unknown>} params
 * @returns {{ ok: true } | { ok: false, error: string }}
 */
export function validateRunInput(config, params) {
  if (!config) return {ok: true}

  switch (config.type) {
    case 'numbers':
    case 'heap-values': {
      const values = parseNumberList(params.values)
      if (values.length === 0) {
        return {ok: false, error: '未识别到有效数字，请用空格分隔输入'}
      }
      if (config.maxCount && values.length > config.maxCount) {
        return {ok: false, error: `最多支持 ${config.maxCount} 个数字，当前 ${values.length} 个`}
      }
      if (config.maxCount === 1 && config.min != null && config.max != null) {
        const v = values[0]
        if (!Number.isInteger(v) || v < config.min || v > config.max) {
          return {ok: false, error: `请输入 ${config.min}–${config.max} 的整数`}
        }
      }
      return {ok: true}
    }
    case 'grid': {
      const rows = Number(params.rows)
      const cols = Number(params.cols)
      if (!Number.isInteger(rows) || rows < 1) {
        return {ok: false, error: '行数须为正整数'}
      }
      if (!Number.isInteger(cols) || cols < 1) {
        return {ok: false, error: '列数须为正整数'}
      }
      if (config.maxRows && rows > config.maxRows) {
        return {ok: false, error: `行数最多 ${config.maxRows}`}
      }
      if (config.maxCols && cols > config.maxCols) {
        return {ok: false, error: `列数最多 ${config.maxCols}`}
      }
      return {ok: true}
    }
    case 'matrix': {
      const m = Number(params.m)
      const n = Number(params.n)
      const p = Number(params.p)
      if (!Number.isInteger(m) || m < 1) return {ok: false, error: 'A 行数须为正整数'}
      if (!Number.isInteger(n) || n < 1) return {ok: false, error: 'A 列数须为正整数'}
      if (!Number.isInteger(p) || p < 1) return {ok: false, error: 'B 列数须为正整数'}
      if (config.maxM && m > config.maxM) return {ok: false, error: `A 行数最多 ${config.maxM}`}
      if (config.maxN && n > config.maxN) return {ok: false, error: `A 列数最多 ${config.maxN}`}
      if (config.maxP && p > config.maxP) return {ok: false, error: `B 列数最多 ${config.maxP}`}
      return {ok: true}
    }
    default:
      return {ok: true}
  }
}

/**
 * 是否为用户输入/业务校验失败（不应触发 AI 自动修复）。
 * @param {string} [error]
 */
export function isInputValidationError(error) {
  if (!error) return false
  return /未识别|请输入|最多|须为|无效|超出|范围|格式|空格分隔|整数|正整数|不能为空|请先停止|动画进行中|不支持此操作/.test(error)
}
