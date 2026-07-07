import { defineConfig, presetIcons } from 'unocss'

export default defineConfig({
  safelist: [
    'i-carbon-play-filled',
    'i-carbon-pause-filled',
    'i-carbon-skip-back',
    'i-carbon-skip-back-filled',
    'i-carbon-skip-forward',
    'i-carbon-skip-forward-filled',
    'i-carbon-restart',
    'i-carbon-warning',
    'i-carbon-warning-alt',
    'i-carbon-close',
    'i-carbon-music',
    'i-carbon-volume-up',
    'i-carbon-volume-down',
    'i-carbon-volume-mute',
    'i-carbon-repeat',
    'i-carbon-repeat-one',
    'i-carbon-shuffle',
    'i-carbon-microphone',
    'i-carbon-chevron-up',
    'i-carbon-chevron-down',
    'animate-spin',
  ],
  presets: [
    presetIcons({
      scale: 1.2,
      collections: {
        carbon: () => import('@iconify-json/carbon/icons.json', { with: { type: 'json' } }).then(i => i.default),
      },
    }),
  ],
})
