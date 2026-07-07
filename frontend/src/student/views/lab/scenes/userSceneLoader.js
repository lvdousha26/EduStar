import {clearCodePanel} from './sceneCodePanel.js'
import {unregisterSceneApi} from './sceneApi.js'
import * as sceneSdk from './sceneSdk.js'
import {getSceneSdkUrl} from './sceneSdkUrl.js'
import {formatSceneLoadError, transformSceneSource} from './transformSceneSource.js'
import {resolveUserSceneInput} from './resolveUserSceneInput.js'

/** @typedef {import('./sceneInputConfig.js').SceneInputConfig} SceneInputConfig */
/** @typedef {import('./sceneRegistry.js').SceneDef} SceneDef */

/**
 * @typedef {import('./resolveUserSceneInput.js').UserSceneMeta} UserSceneMeta
 */

const USER_CLEANUP_KEY = '_userSceneCleanup'

/**
 * @param {Record<string, unknown>} engine
 * @returns {string[]}
 */
function findSceneCleanupKeys(engine) {
  return Object.keys(engine).filter(
    key => key.endsWith('Cleanup') && key !== USER_CLEANUP_KEY && typeof engine[key] === 'function',
  )
}

/**
 * @param {unknown} mod
 * @param {string} fileName
 * @returns {{ ok: true, scene: SceneDef } | { ok: false, error: string }}
 */
function normalizeUserModule(mod, fileName) {
  const root = /** @type {Record<string, unknown>} */ (mod?.default ?? mod)
  let createSceneFn = root.createScene ?? mod.createScene
  if (typeof createSceneFn !== 'function') {
    for (const [key, value] of Object.entries(mod)) {
      if (key === 'default') continue
      if (typeof value === 'function' && /^create\w*Scene$/i.test(key)) {
        createSceneFn = value
        break
      }
    }
  }
  if (typeof createSceneFn !== 'function') {
    return {ok: false, error: '场景须导出 createScene(engine, sdk) 或 createXxxScene(engine) 函数'}
  }

  const meta = /** @type {UserSceneMeta} */ (root.meta ?? mod.meta ?? {})
  const cleanupFn = root.cleanup ?? mod.cleanup
  const baseName = fileName.replace(/\.js$/i, '')
  const id = meta.id ?? `user-${baseName}-${Date.now()}`
  const name = meta.name ?? baseName
  const group = meta.group?.trim() || '未分类'
  const hint = meta.hint ?? '空格 暂停 · 1/2/3 倍速 · Esc 停止 · WASD 移动视角'
  const input = resolveUserSceneInput(meta, createSceneFn, fileName)

  /** @type {SceneDef} */
  const scene = {
    id,
    name,
    group,
    hint,
    input: input ?? undefined,
    cleanupKey: USER_CLEANUP_KEY,
    create(engine) {
      const beforeKeys = new Set(Object.keys(engine))
      createSceneFn(engine, sceneSdk)
      const sceneCleanupKeys = findSceneCleanupKeys(engine).filter(key => !beforeKeys.has(key))

      engine[USER_CLEANUP_KEY] = () => {
        if (typeof cleanupFn === 'function') {
          cleanupFn(engine, sceneSdk)
          return
        }
        if (sceneCleanupKeys.length > 0) {
          for (const key of sceneCleanupKeys) {
            engine[key]()
          }
          return
        }
        unregisterSceneApi(engine)
        clearCodePanel()
      }
    },
  }

  return {ok: true, scene}
}

/**
 * @param {string} source
 * @returns {Promise<{ ok: true, mod: Record<string, unknown> } | { ok: false, error: string }>}
 */
async function importSceneSource(source) {
  const sdkUrl = getSceneSdkUrl()
  const {source: prepared} = transformSceneSource(source, sdkUrl)
  const blob = new Blob([prepared], {type: 'text/javascript'})
  const url = URL.createObjectURL(blob)
  try {
    const mod = await import(/* @vite-ignore */ url)
    return {ok: true, mod}
  } catch (err) {
    const message = err instanceof Error ? err.message : String(err)
    return {ok: false, error: formatSceneLoadError(message)}
  } finally {
    URL.revokeObjectURL(url)
  }
}

/**
 * 从 JS 源码字符串加载场景（用于从后端 API 获取源码后加载）。
 * @param {string} source JS 源码
 * @param {string} fileName 文件名（用于生成默认 id/name）
 * @returns {Promise<{ ok: true, scene: SceneDef } | { ok: false, error: string }>}
 */
export async function loadUserSceneFromSource(source, fileName) {
  if (!source.trim()) {
    return {ok: false, error: '场景源码为空'}
  }

  const loaded = await importSceneSource(source)
  if (!loaded.ok) {
    return {ok: false, error: `加载失败：${loaded.error}`}
  }

  return normalizeUserModule(loaded.mod, fileName)
}

/**
 * @param {File} file
 * @returns {Promise<{ ok: true, scene: SceneDef } | { ok: false, error: string }>}
 */
export async function loadUserSceneFromFile(file) {
  if (!/\.js$/i.test(file.name)) {
    return {ok: false, error: '请选择 .js 场景文件'}
  }

  const source = await file.text()
  if (!source.trim()) {
    return {ok: false, error: '场景文件为空'}
  }

  const loaded = await importSceneSource(source)
  if (!loaded.ok) {
    return {ok: false, error: `加载失败：${loaded.error}`}
  }

  return normalizeUserModule(loaded.mod, file.name)
}
