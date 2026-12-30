import { createI18n } from 'vue-i18n'
import zhCN from './locales/zh-CN'
import enUS from './locales/en-US'
import jaJP from './locales/ja-JP'

const STORAGE_KEY = 'sto-locale'
const SUPPORTED = ['zh-CN', 'en-US', 'ja-JP']
const DEFAULT_LOCALE = 'zh-CN'

function readSavedLocale() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return SUPPORTED.includes(saved) ? saved : DEFAULT_LOCALE
  } catch (e) {
    return DEFAULT_LOCALE
  }
}

const i18n = createI18n({
  legacy: false,
  globalInjection: true,
  locale: readSavedLocale(),
  fallbackLocale: DEFAULT_LOCALE,
  messages: {
    'zh-CN': zhCN,
    'en-US': enUS,
    'ja-JP': jaJP
  }
})

function applyDocumentLang(locale) {
  if (typeof document !== 'undefined') {
    document.documentElement.lang = locale
  }
}

export function setLocale(locale) {
  if (!SUPPORTED.includes(locale)) return
  i18n.global.locale.value = locale
  try {
    localStorage.setItem(STORAGE_KEY, locale)
  } catch (e) {
    // 隐私模式下可能无法写入，忽略即可
  }
  applyDocumentLang(locale)
}

export function toggleLocale() {
  const next = { 'zh-CN': 'en-US', 'en-US': 'ja-JP', 'ja-JP': 'zh-CN' }
  setLocale(next[i18n.global.locale.value] || DEFAULT_LOCALE)
}

applyDocumentLang(i18n.global.locale.value)

export default i18n
