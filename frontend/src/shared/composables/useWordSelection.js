import { ref, onMounted, onUnmounted } from 'vue'

export function useWordSelection({ enabled } = { enabled: false }) {
  const selectedText = ref('')
  const toolbarVisible = ref(false)
  const toolbarPosition = ref({ x: 0, y: 0 })
  let clickHandler = null

  function handleMouseUp() {
    setTimeout(() => {
      const selection = window.getSelection()
      const text = selection?.toString().trim()
      if (text && text.length > 1) {
        selectedText.value = text
        const range = selection.getRangeAt(0)
        const rect = range.getBoundingClientRect()
        toolbarPosition.value = {
          x: rect.left + rect.width / 2,
          y: rect.top - 12,
        }
        toolbarVisible.value = true
      } else {
        toolbarVisible.value = false
      }
    }, 100)
  }

  function hideToolbar() {
    toolbarVisible.value = false
  }

  if (enabled) {
    onMounted(() => {
      document.addEventListener('mouseup', handleMouseUp)
      clickHandler = () => {
        setTimeout(() => {
          const sel = window.getSelection()
          if (!sel || !sel.toString().trim()) {
            toolbarVisible.value = false
          }
        }, 200)
      }
      document.addEventListener('click', clickHandler)
    })

    onUnmounted(() => {
      document.removeEventListener('mouseup', handleMouseUp)
      if (clickHandler) {
        document.removeEventListener('click', clickHandler)
      }
    })
  }

  return { selectedText, toolbarVisible, toolbarPosition, hideToolbar }
}
