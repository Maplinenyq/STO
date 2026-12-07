<template>
  <div v-if="total > pageSize" class="sto-pager">
    <button
      class="pager-nav"
      type="button"
      :disabled="currentPage <= 1"
      :aria-label="$t('pager.prev')"
      @click="go(currentPage - 1)"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="m14 6-6 6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </button>

    <button
      v-for="item in pages"
      :key="item.key"
      class="pager-num"
      :class="{ active: item.page === currentPage, dots: item.dots }"
      type="button"
      :disabled="item.dots"
      :aria-label="item.dots ? undefined : $t('pager.page', { n: item.page })"
      @click="!item.dots && go(item.page)"
    >
      {{ item.dots ? '…' : item.page }}
    </button>

    <button
      class="pager-nav"
      type="button"
      :disabled="currentPage >= totalPages"
      :aria-label="$t('pager.next')"
      @click="go(currentPage + 1)"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="m10 6 6 6-6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </button>

    <div class="pager-jump">
      <span class="jump-label">{{ $t('pager.jumpTo') }}</span>
      <input
        v-model="jumpValue"
        class="jump-input"
        type="text"
        inputmode="numeric"
        :placeholder="String(currentPage)"
        @keyup.enter="submitJump"
        @blur="submitJump"
      />
      <span class="jump-label">{{ $t('pager.ofPages', { n: totalPages }) }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  total: { type: Number, default: 0 },
  pageSize: { type: Number, default: 12 },
  currentPage: { type: Number, default: 1 }
})

const emit = defineEmits(['update:currentPage', 'change'])

const jumpValue = ref('')

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))

// 页码序列：首尾固定，中间按当前页滑动，超出用省略号
const pages = computed(() => {
  const last = totalPages.value
  const current = props.currentPage
  if (last <= 7) {
    return Array.from({ length: last }, (_, i) => ({ page: i + 1, key: 'p' + (i + 1), dots: false }))
  }
  const list = [{ page: 1, key: 'p1', dots: false }]
  const start = Math.max(2, Math.min(current - 1, last - 3))
  const end = Math.min(last - 1, Math.max(current + 1, 4))
  if (start > 2) list.push({ key: 'dots-left', dots: true })
  for (let p = start; p <= end; p++) {
    list.push({ page: p, key: 'p' + p, dots: false })
  }
  if (end < last - 1) list.push({ key: 'dots-right', dots: true })
  list.push({ page: last, key: 'p' + last, dots: false })
  return list
})

function go(page) {
  const target = Math.min(Math.max(1, page), totalPages.value)
  jumpValue.value = ''
  if (target === props.currentPage) return
  emit('update:currentPage', target)
  emit('change', target)
}

// 输入页码跳转：超出范围自动收敛到首/尾页
function submitJump() {
  const value = Number.parseInt(jumpValue.value, 10)
  if (Number.isNaN(value)) {
    jumpValue.value = ''
    return
  }
  go(value)
}
</script>

<style scoped>
.sto-pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 36px;
}
.pager-nav,
.pager-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 36px;
  height: 36px;
  padding: 0 6px;
  border: 1px solid rgba(109, 74, 255, 0.12);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.72);
  color: var(--sto-text-muted);
  font-family: var(--sto-font);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(30, 45, 90, 0.04);
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease,
              background 0.22s ease,
              color 0.22s ease,
              border-color 0.22s ease;
}
.pager-nav svg {
  width: 15px;
  height: 15px;
}
.pager-nav:hover:not(:disabled),
.pager-num:hover:not(:disabled):not(.dots) {
  transform: translateY(-2px);
  background: #fff;
  border-color: rgba(109, 74, 255, 0.35);
  color: var(--sto-primary);
  box-shadow: 0 8px 18px rgba(30, 45, 90, 0.1);
}
.pager-nav:active:not(:disabled),
.pager-num:active:not(:disabled):not(.dots) {
  transform: translateY(0) scale(0.95);
}
.pager-nav:disabled {
  opacity: 0.35;
  cursor: not-allowed;
  box-shadow: none;
}
.pager-num.active {
  border-color: transparent;
  background: linear-gradient(135deg, #8a6bff 0%, #6d4aff 100%);
  color: #fff;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.35);
}
.pager-num.dots {
  border-color: transparent;
  background: transparent;
  box-shadow: none;
  cursor: default;
  letter-spacing: 1px;
}
.pager-jump {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: 10px;
  font-family: var(--sto-font);
  font-size: 12px;
  color: var(--sto-text-muted);
}
.jump-label {
  white-space: nowrap;
}
.jump-input {
  width: 48px;
  height: 34px;
  padding: 0 6px;
  border: 1px solid rgba(109, 74, 255, 0.14);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.8);
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  font-size: 13px;
  text-align: center;
  outline: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}
.jump-input::placeholder {
  color: #b6bfd0;
}
.jump-input:focus {
  background: #fff;
  border-color: rgba(109, 74, 255, 0.45);
  box-shadow: 0 0 0 3px rgba(109, 74, 255, 0.1);
}

/* ===== 深色主题 ===== */
html[data-theme='dark'] .pager-nav,
html[data-theme='dark'] .pager-num {
  border-color: rgba(124, 92, 255, 0.28);
  background: rgba(255, 255, 255, 0.06);
  color: var(--sto-text-secondary);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.25);
}

html[data-theme='dark'] .pager-nav:hover:not(:disabled),
html[data-theme='dark'] .pager-num:hover:not(:disabled):not(.dots) {
  background: rgba(124, 92, 255, 0.2);
  border-color: rgba(124, 92, 255, 0.5);
  color: #fff;
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.35);
}

html[data-theme='dark'] .pager-num.active {
  border-color: transparent;
  background: linear-gradient(135deg, #8a6bff 0%, #6d4aff 100%);
  color: #fff;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.35);
}

html[data-theme='dark'] .pager-num.dots {
  background: transparent;
  border-color: transparent;
  box-shadow: none;
}

html[data-theme='dark'] .jump-input {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.14);
  color: var(--sto-text-dark);
}

html[data-theme='dark'] .jump-input::placeholder {
  color: var(--sto-text-faint);
}

html[data-theme='dark'] .jump-input:focus {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(124, 92, 255, 0.5);
  box-shadow: 0 0 0 3px rgba(124, 92, 255, 0.15);
}
</style>
