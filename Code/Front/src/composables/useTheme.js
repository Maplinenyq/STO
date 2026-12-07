import { computed, ref } from 'vue'

const STORAGE_KEY = 'sto-theme'
const THEMES = ['light', 'dark', 'system']
const theme = ref('light')

const mediaQuery = typeof window !== 'undefined' && window.matchMedia
  ? window.matchMedia('(prefers-color-scheme: dark)')
  : null
const systemDark = ref(Boolean(mediaQuery?.matches))

function readSavedTheme() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return THEMES.includes(saved) ? saved : 'light'
  } catch (e) {
    return 'light'
  }
}

function resolveTheme(pref) {
  if (pref === 'system') return systemDark.value ? 'dark' : 'light'
  return pref === 'dark' ? 'dark' : 'light'
}

function paint(pref) {
  theme.value = pref
  const resolved = resolveTheme(pref)
  const root = document.documentElement
  root.dataset.theme = resolved
  root.classList.toggle('dark', resolved === 'dark')
}

function applyTheme(pref) {
  paint(pref)
  try {
    localStorage.setItem(STORAGE_KEY, pref)
  } catch (e) {
    // 隐私模式下可能无法写入，忽略即可
  }
}

// 系统主题变化时，只有「跟随系统」需要实时响应
mediaQuery?.addEventListener?.('change', (event) => {
  systemDark.value = event.matches
  if (theme.value === 'system') paint('system')
})

// 模块加载时立刻应用，避免首屏闪烁
applyTheme(readSavedTheme())

export function useTheme() {
  const isDark = computed(() => resolveTheme(theme.value) === 'dark')

  function setTheme(next) {
    applyTheme(THEMES.includes(next) ? next : 'light')
  }

  function toggleTheme() {
    const order = ['light', 'dark', 'system']
    const index = order.indexOf(theme.value)
    setTheme(order[(index + 1) % order.length])
  }

  return { theme, isDark, setTheme, toggleTheme }
}
