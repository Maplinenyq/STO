<template>
  <div class="mode-switch" :class="{ compact }" role="tablist" :aria-label="$t('classroom.modeAria')">
    <span class="mode-thumb" :class="{ right: modelValue === 'class' }"></span>
    <button
      type="button"
      role="tab"
      :aria-selected="modelValue === 'edit'"
      :class="{ on: modelValue === 'edit' }"
      :title="$t('classroom.editMode')"
      :aria-label="$t('classroom.editMode')"
      @click="emit('update:modelValue', 'edit')"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M4 20h4L18.5 9.5a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
      </svg>
    </button>
    <button
      type="button"
      role="tab"
      :aria-selected="modelValue === 'class'"
      :class="{ on: modelValue === 'class' }"
      :title="$t('classroom.classMode')"
      :aria-label="$t('classroom.classMode')"
      @click="emit('update:modelValue', 'class')"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <rect x="3" y="4" width="18" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
        <path d="M10.2 7.6v4.8l4-2.4-4-2.4Z" fill="currentColor" />
        <path d="M12 16v4M8.5 20h7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
      </svg>
    </button>
  </div>
</template>

<script setup>
defineProps({
  modelValue: { type: String, default: 'edit' },
  // 聊天头部空间更窄，图标按钮内边距略小
  compact: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])
</script>

<style scoped>
/* ===== 模式切换（纯图标分段控件） ===== */
.mode-switch {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  width: 78px;
  flex: none;
  padding: 3px;
  border-radius: 999px;
  background: rgba(240, 238, 250, 0.9);
  border: 1px solid rgba(109, 74, 255, 0.12);
  isolation: isolate;
}
.mode-thumb {
  position: absolute;
  z-index: 0;
  top: 3px;
  bottom: 3px;
  left: 3px;
  width: calc(50% - 3px);
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  box-shadow: 0 5px 14px rgba(109, 74, 255, 0.32);
  transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
}
.mode-thumb.right {
  transform: translateX(100%);
}
.mode-switch button {
  position: relative;
  z-index: 1;
  width: 100%;
  display: grid;
  place-items: center;
  padding: 6px 0;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--sto-text-secondary);
  cursor: pointer;
  transition: color 0.22s ease;
}
.mode-switch.compact button {
  padding: 5px 0;
}
.mode-switch button svg {
  width: 15px;
  height: 15px;
  display: block;
}
.mode-switch button:hover:not(.on) {
  color: var(--sto-primary);
}
.mode-switch button.on {
  color: #fff;
  font-weight: 600;
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .mode-switch {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .mode-switch button.on {
  color: #fff;
}
</style>
