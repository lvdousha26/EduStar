/**
 * 将场景文件中的相对 import 转为从宿主 SDK 解构。
 * Blob URL 模块没有层级路径，../physics/index.js 等无法解析。
 *
 * @param {string} source
 * @param {string} sdkUrl
 * @returns {{ source: string, transformed: boolean }}
 */
export function transformSceneSource(source, sdkUrl) {
  let transformed = false

  let out = source.replace(
    /^import\s+\{([^}]+)\}\s+from\s+['"](\.[^'"]+)['"];?\s*$/gm,
    (_match, names) => {
      transformed = true
      return `const { ${names.trim()} } = __sceneSdk;`
    },
  )

  out = out.replace(
    /^import\s+\*\s+as\s+(\w+)\s+from\s+['"](\.[^'"]+)['"];?\s*$/gm,
    (_match, alias) => {
      transformed = true
      return `const ${alias} = __sceneSdk;`
    },
  )

  out = out.replace(
    /^import\s+(\w+)\s+from\s+['"](\.[^'"]+)['"];?\s*$/gm,
    (_match, name) => {
      transformed = true
      return `const ${name} = __sceneSdk.default;`
    },
  )

  // 去掉仅副作用的相对 import
  out = out.replace(/^import\s+['"](\.[^'"]+)['"];?\s*$/gm, () => {
    transformed = true
    return ''
  })

  if (!transformed) {
    return {source, transformed: false}
  }

  const header = `import * as __sceneSdk from ${JSON.stringify(sdkUrl)};\n`
  return {source: header + out, transformed: true}
}

/**
 * @param {string} message
 */
export function formatSceneLoadError(message) {
  if (/Failed to resolve module specifier|Invalid relative url|base scheme isn't hierarchical/i.test(message)) {
    return (
      '场景文件含有相对路径 import（如 ../physics/index.js），上传场景无法这样引用模块。' +
      '请改用 createScene(engine, sdk) 并从 sdk 解构，或仅使用与内置场景相同的 import 语法（加载器会自动转换）。'
    )
  }
  return message
}
