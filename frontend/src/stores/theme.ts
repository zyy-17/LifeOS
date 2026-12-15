import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export type ThemeMode = 'LIGHT' | 'DARK' | 'SYSTEM'
const THEME_KEY = 'lifeos_theme'

export const useThemeStore = defineStore('theme', () => {
  const mode = ref<ThemeMode>((localStorage.getItem(THEME_KEY) as ThemeMode) || 'SYSTEM')
  const systemDark = ref<boolean>(window.matchMedia('(prefers-color-scheme: dark)').matches)

  const isDark = computed(() => {
    if (mode.value === 'DARK') return true
    if (mode.value === 'LIGHT') return false
    return systemDark.value
  })

  function applyClass() {
    document.documentElement.classList.toggle('dark', isDark.value)
  }

  function setMode(next: ThemeMode) {
    mode.value = next
    localStorage.setItem(THEME_KEY, next)
    applyClass()
  }

  function init() {
    const mq = window.matchMedia('(prefers-color-scheme: dark)')
    systemDark.value = mq.matches
    mq.addEventListener('change', (e) => {
      systemDark.value = e.matches
      applyClass()
    })
    applyClass()
  }

  return { mode, isDark, setMode, init }
})
