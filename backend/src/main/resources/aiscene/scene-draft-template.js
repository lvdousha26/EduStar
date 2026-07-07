export const meta = {
  group: 'AI创作',
  id: 'ai-draft',
  name: '新场景',
  hint: '空格 暂停 · 1/2/3 倍速 · Esc 停止 · WASD 移动视角',
  input: {
    type: 'step',
    title: '场景演示',
    description: '点击确认开始演示',
    confirmLabel: '确认',
  },
}

export function createScene(engine, sdk) {
  const {registerSceneApi} = sdk

  let busy = false

  registerSceneApi(engine, {
    isBusy: () => busy,
    stop() {
      busy = false
    },
    run() {
      if (busy) return {ok: false, error: '动画进行中，请先停止'}
      busy = true
      engine.startCoroutine(function* () {
        try {
          yield 0.1
        } finally {
          busy = false
        }
      }())
      return {ok: true}
    },
  })
}

export function cleanup(engine, sdk) {
  sdk.unregisterSceneApi(engine)
  sdk.clearCodePanel()
}
