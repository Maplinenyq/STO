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
        <button class="sto-dialog-close" type="button" :aria-label="$t('common.close')" @click="close">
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
          <button class="dialog-btn" type="button" @click="close">{{ $t('common.cancel') }}</button>
          <button class="dialog-btn dialog-btn--primary" type="button" @click="emit('confirm')">{{ $t('common.confirm') }}</button>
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
  position: relative;
  padding: 0;
  border-radius: 20px;
  overflow: hidden;
  background: linear-gradient(180deg, #ffffff 0%, #fbfaff 100%);
  box-shadow: 0 24px 64px rgba(22, 35, 59, 0.18);
}

/* 顶部品牌色细线，弱化纯白弹窗的单调感 */
.sto-dialog::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, #8a6bff 0%, #6d4aff 50%, #b9a7ff 100%);
  z-index: 2;
}

/* 遮罩层加一点模糊，弹窗层级更清晰 */
.el-overlay {
  background-color: rgba(10, 17, 32, 0.46);
  backdrop-filter: blur(3px);
}

/* 表单类弹窗内容较高时可滚动，预览类弹窗不受限 */
.sto-dialog:not(.sto-dialog--no-footer) .el-dialog__body {
  max-height: calc(84vh - 190px);
  overflow-y: auto;
  overscroll-behavior: contain;
}

@media (max-width: 640px) {
  .sto-dialog {
    width: calc(100vw - 28px) !important;
  }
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
  padding: 20px 28px 24px;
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

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .sto-dialog {
  background: linear-gradient(180deg, #182342 0%, #131c31 100%);
  box-shadow: 0 24px 64px rgba(0, 0, 0, 0.55);
}
html[data-theme='dark'] .el-overlay {
  background-color: rgba(3, 7, 16, 0.62);
}
html[data-theme='dark'] .sto-dialog-close {
  color: #8c9ab2;
}
html[data-theme='dark'] .sto-dialog-close:hover {
  background: rgba(255, 255, 255, 0.08);
  color: var(--sto-text-dark);
}
html[data-theme='dark'] .dialog-btn {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.14);
  color: var(--sto-text-dark);
}
html[data-theme='dark'] .dialog-btn:hover:not(:disabled) {
  border-color: rgba(124, 92, 255, 0.5);
  color: var(--sto-primary-light);
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.35);
}
/* 深色下主按钮保留品牌渐变，避免被通用深色按钮规则覆盖成半透明白底 */
html[data-theme='dark'] .dialog-btn--primary {
  border: none;
  color: #fff;
  background: linear-gradient(135deg, #8a6bff 0%, #6d4aff 100%);
  box-shadow: 0 8px 22px rgba(109, 74, 255, 0.4);
}
html[data-theme='dark'] .dialog-btn--primary:hover:not(:disabled) {
  color: #fff;
  border: none;
  box-shadow: 0 12px 28px rgba(109, 74, 255, 0.5);
}
html[data-theme='dark'] .dialog-btn--danger {
  border: none;
  color: #fff;
  background: linear-gradient(135deg, #e46363 0%, #d64545 100%);
  box-shadow: 0 8px 22px rgba(214, 69, 69, 0.35);
}
html[data-theme='dark'] .dialog-btn--danger:hover:not(:disabled) {
  color: #fff;
  border: none;
  box-shadow: 0 12px 28px rgba(214, 69, 69, 0.45);
}
</style>
