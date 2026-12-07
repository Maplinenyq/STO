<template>
  <Transition name="sms">
    <div v-if="visible" class="sms-notice" role="status">
      <div class="sms-card">
        <span class="sms-dot"></span>
        <span class="sms-label">{{ $t('common.smsLabel') }}</span>
        <span class="sms-code">{{ code }}</span>
        <span class="sms-hint">{{ $t('common.smsHint', { phone: maskedPhone }) }}</span>
        <button class="sms-close" type="button" :aria-label="$t('common.close')" @click="hide">×</button>
      </div>
    </div>
  </Transition>
</template>

<script setup>
import { onBeforeUnmount, ref } from 'vue'

const visible = ref(false)
const code = ref('')
const maskedPhone = ref('')
let timer = null

function show(nextCode, phone) {
  code.value = nextCode
  maskedPhone.value = phone ? `${phone.slice(0, 3)}****${phone.slice(7)}` : ''
  visible.value = true
  clearTimeout(timer)
  timer = setTimeout(hide, 6000)
}

function hide() {
  visible.value = false
  clearTimeout(timer)
}

onBeforeUnmount(() => clearTimeout(timer))

defineExpose({ show, hide })
</script>

<style scoped>
.sms-notice {
  position: fixed;
  top: 22px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 90;
  pointer-events: none;
}

.sms-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 18px;
  border-radius: 16px;
  background: rgba(238, 233, 255, 0.94);
  color: var(--sto-text-dark);
  box-shadow: 0 16px 38px rgba(69, 48, 160, 0.16), 0 0 0 1px rgba(109, 74, 255, 0.14) inset;
  backdrop-filter: blur(12px);
  pointer-events: auto;
  font-size: 13px;
}

.sms-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #4ad07f;
  box-shadow: 0 0 10px rgba(74, 208, 127, 0.75);
  flex: none;
}

.sms-label {
  color: var(--sto-text-muted);
  white-space: nowrap;
}

.sms-code {
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 20px;
  letter-spacing: 4px;
  color: var(--sto-primary);
  text-shadow: 0 0 14px rgba(109, 74, 255, 0.35);
}

.sms-hint {
  color: var(--sto-text-faint);
  white-space: nowrap;
}

.sms-close {
  margin-left: 4px;
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 50%;
  background: rgba(109, 74, 255, 0.1);
  color: var(--sto-primary);
  font-size: 15px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.2s ease;
}
.sms-close:hover {
  background: rgba(109, 74, 255, 0.2);
}

.sms-enter-active,
.sms-leave-active {
  transition: opacity 0.32s ease, transform 0.32s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.sms-enter-from,
.sms-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-18px);
}

@media (max-width: 640px) {
  .sms-card {
    flex-wrap: wrap;
    max-width: calc(100vw - 32px);
    justify-content: center;
  }
  .sms-hint {
    display: none;
  }
}
</style>
