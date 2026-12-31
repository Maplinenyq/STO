<template>
  <BaseDialog
    :model-value="modelValue"
    :title="mode === 'rename' ? $t('settings.historyRename') : $t('course.delete')"
    width="420px"
    @update:model-value="(value) => emit('update:modelValue', value)"
    @confirm="emit('confirm')"
  >
    <div v-if="mode === 'rename'" class="form">
      <label class="form-item">
        <span class="form-label">{{ $t('settings.historyRename') }}</span>
        <el-input
          :model-value="title"
          maxlength="30"
          @update:model-value="(value) => emit('update:title', value)"
          @keyup.enter="emit('confirm')"
        />
      </label>
    </div>
    <p v-else class="history-dialog-text">
      {{ $t('settings.historyDeleteConfirm', { name: conversation?.title || '' }) }}
    </p>
    <template #footer>
      <button class="dialog-btn" type="button" @click="emit('update:modelValue', false)">
        {{ $t('common.cancel') }}
      </button>
      <button
        class="dialog-btn"
        :class="mode === 'delete' ? 'dialog-btn--danger' : 'dialog-btn--primary'"
        type="button"
        @click="emit('confirm')"
      >
        {{ $t('common.confirm') }}
      </button>
    </template>
  </BaseDialog>
</template>

<script setup>
import BaseDialog from '@/components/BaseDialog.vue'

defineProps({
  modelValue: { type: Boolean, default: false },
  mode: { type: String, default: 'rename' },
  conversation: { type: Object, default: null },
  title: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'update:title', 'confirm'])
</script>

<style scoped>
.history-dialog-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--sto-text-secondary);
}
.form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}

.form-label {
  font-size: 12.5px;
  color: var(--sto-text-secondary);
}

.form :deep(.el-input__wrapper) {
  min-height: 44px;
  padding: 0 14px;
  border-radius: 11px;
  background: rgba(246, 247, 251, 0.9);
  box-shadow: 0 0 0 1px rgba(22, 35, 59, 0.1) inset;
}

.form :deep(.el-input__inner) {
  font-size: 14px;
}

.form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--sto-primary) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.12) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.1);
}
</style>
