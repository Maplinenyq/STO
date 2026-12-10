import { ref, watch } from 'vue'

const STORAGE_KEY = 'sto_ayou_enabled'
// 全局共享：设置面板与悬浮球入口使用同一份开关状态
const enabled = ref(localStorage.getItem(STORAGE_KEY) !== 'false')

watch(enabled, (value) => {
  localStorage.setItem(STORAGE_KEY, String(value))
})

export function useAyou() {
  return { enabled }
}
