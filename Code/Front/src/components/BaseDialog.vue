<template>
  <el-dialog
    :model-value="modelValue"
    :width="width"
    align-center
    append-to-body
    class="sto-dialog"
    :class="{ 'sto-dialog--no-footer': hideFooter }"
    :show-close="false"
    @update:model-value="(value) => emit('update:modelValue', value)"
  >
    <template #header>
      <div class="sto-dialog-head">
        <div class="sto-dialog-heading">
          <h3 class="sto-dialog-title">{{ title }}</h3>
          <p v-if="description" class="sto-dialog-desc">{{ description }}</p>
        </div>
        <button class="sto-dialog-close" type="button" aria-label="关闭" @click="close">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m6 6 12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
          </svg>
        </button>
      </div>
    </template>

    <div class="sto-dialog-body">
      <slot />
    </div>

    <template v-if="!hideFooter" #footer>
      <div class="sto-dialog-footer">
        <slot name="footer">
          <button class="dialog-btn" type="button" @click="close">取消</button>
          <button class="dialog-btn dialog-btn--primary" type="button" @click="emit('confirm')">确定</button>
        </slot>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ElDialog } from 'element-plus'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '' },
  description: { type: String, default: '' },
  width: { type: String, default: '440px' },
  hideFooter: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'confirm'])

function close() {
  emit('update:modelValue', false)
}
</script>

<style>
/* 弹窗挂载在 body 上，样式需全局；类名限定在 .sto-dialog 内避免污染 */
.sto-dialog {
  padding: 0;
  border-radius: 20px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 24px 64px rgba(22, 35, 59, 0.18);
}
.sto-dialog .el-dialog__header {
  padding: 0;
  margin: 0;
}
.sto-dialog .el-dialog__body {
  padding: 0;
}
.sto-dialog .el-dialog__footer {
  padding: 0;
}
.sto-dialog-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 26px 26px 0 28px;
}
.sto-dialog-title {
  margin: 0;
  font-family: var(--sto-font);
  font-size: 18px;
  font-weight: 600;
  line-height: 1.45;
  color: var(--sto-text-dark);
}
.sto-dialog-desc {
  margin: 8px 0 0;
  font-family: var(--sto-font);
  font-size: 13px;
  line-height: 1.7;
  color: var(--sto-text-muted);
}
.sto-dialog-close {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #9aa4b8;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}
.sto-dialog-close:hover {
  background: rgba(22, 35, 59, 0.06);
  color: var(--sto-text-dark);
  transform: rotate(90deg);
}
.sto-dialog-close svg {
  width: 15px;
  height: 15px;
}
.sto-dialog-body {
  padding: 18px 28px 0;
}
.sto-dialog--no-footer .sto-dialog-body {
  padding-bottom: 26px;
}
.sto-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 24px 28px 26px;
}
.dialog-btn {
  height: 40px;
  padding: 0 20px;
  border-radius: 11px;
  border: 1px solid rgba(22, 35, 59, 0.12);
  background: #fff;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  font-size: 13px;
  cursor: pointer;
  transition: transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.2s ease,
              background 0.2s ease,
              border-color 0.2s ease;
}
.dialog-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  border-color: rgba(109, 74, 255, 0.35);
  color: var(--sto-primary);
  box-shadow: 0 8px 18px rgba(22, 35, 59, 0.08);
}
.dialog-btn:active:not(:disabled) {
  transform: translateY(0) scale(0.97);
}
.dialog-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.dialog-btn--primary {
  border: none;
  color: #fff;
  background: linear-gradient(135deg, #8a6bff 0%, #6d4aff 100%);
  box-shadow: 0 8px 20px rgba(109, 74, 255, 0.3);
}
.dialog-btn--primary:hover:not(:disabled) {
  color: #fff;
  border: none;
  box-shadow: 0 12px 26px rgba(109, 74, 255, 0.38);
}
.dialog-btn--danger {
  border: none;
  color: #fff;
  background: linear-gradient(135deg, #e46363 0%, #d64545 100%);
  box-shadow: 0 8px 20px rgba(214, 69, 69, 0.28);
}
.dialog-btn--danger:hover:not(:disabled) {
  color: #fff;
  border: none;
  box-shadow: 0 12px 26px rgba(214, 69, 69, 0.36);
}
</style>
