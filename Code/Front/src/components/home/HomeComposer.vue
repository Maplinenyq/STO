<template>
  <div class="composer" @mousedown="focusComposer">
    <div v-if="attachments.length" class="composer-files">
      <span v-for="(file, i) in attachments" :key="file.name + i" class="file-chip">
        <svg class="file-icon" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8l-5-5Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
          <path d="M14 3v5h5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
        </svg>
        <span class="file-name">{{ file.name }}</span>
        <button class="file-remove" type="button" :aria-label="$t('common.remove')" @click="removeAttachment(i)">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
        </button>
      </span>
    </div>
    <input
      ref="inputRef"
      class="composer-input"
      v-model="prompt"
      type="text"
      :placeholder="$t('home.placeholder')"
      @keyup.enter="onSubmit"
    />
    <div class="composer-toolbar">
      <div class="mode-chips">
        <button
          class="chip"
          :class="{ active: mode === 'prep' }"
          type="button"
          @click="mode = 'prep'"
        >
          <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
            <path d="M27.8 5.2c.06-.07.18-.03.18.09L28 21l10.8-.03c.09 0 .13.1.08.17L20.2 42.8c-.06.07-.18.03-.18-.09L20 27l-10.8.03c-.09 0-.13-.1-.08-.17L27.8 5.2Z" fill="none" stroke="currentColor" stroke-width="4" />
          </svg>
          {{ $t('home.prep') }}
        </button>
        <button
          class="chip"
          :class="{ active: mode === 'chat' }"
          type="button"
          @click="mode = 'chat'"
        >
          <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M21 12c0 4.4-4 8-9 8-1.1 0-2.2-.2-3.2-.5L4 21l1.4-3.7C4.5 16 4 14.1 4 12c0-4.4 4-8 9-8s8 3.6 8 8Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
          </svg>
          {{ $t('home.chatWithSto') }}
        </button>
        <span class="chip-divider" aria-hidden="true"></span>
        <button
          class="attach-btn"
          type="button"
          :title="$t('home.addAttachment')"
          :aria-label="$t('home.addAttachment')"
          @click="fileInput?.click()"
        >
          <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M20 11.5 11.6 20a5 5 0 0 1-7-7l8.7-8.7a3.4 3.4 0 0 1 4.8 4.8l-8.5 8.5a1.8 1.8 0 0 1-2.6-2.6l7.9-7.9" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <input
          ref="fileInput"
          class="file-input"
          type="file"
          multiple
          accept=".pdf,.ppt,.pptx,.doc,.docx,.txt,.md"
          @change="onPickFiles"
        />
      </div>
      <div class="composer-actions">
        <button
          class="voice-btn"
          :class="{ recording: voiceState === 'recording', busy: voiceState === 'recognizing' }"
          type="button"
          :title="voiceTitle"
          :aria-label="voiceTitle"
          :disabled="voiceState === 'recognizing'"
          @click="toggleVoice"
        >
          <span v-if="voiceState === 'recording'" class="voice-waves" aria-hidden="true"><i></i><i></i><i></i></span>
          <svg v-else class="icon" viewBox="0 0 24 24" aria-hidden="true">
            <rect x="9" y="3" width="6" height="11" rx="3" fill="none" stroke="currentColor" stroke-width="1.8" />
            <path d="M5 11a7 7 0 0 0 14 0M12 18v3" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
          </svg>
        </button>
        <button class="send-btn" type="button" :aria-label="$t('home.send')" @click="onSubmit">
          <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
            <path d="M24 6v36" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
            <path d="M12 18 24 6l12 12" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { useVoiceInput } from '@/composables/useVoiceInput'

const emit = defineEmits(['submit'])
const { t } = useI18n()

const prompt = ref('')
const mode = ref('prep')
const inputRef = ref(null)
const fileInput = ref(null)
const attachments = ref([])
const MAX_ATTACHMENTS = 5
const MAX_FILE_SIZE = 20 * 1024 * 1024

// 点击输入卡片的空白区域（包括右侧留白）时，把焦点交回输入框；按钮和输入框本身保持原行为
function focusComposer(event) {
  if (event.button !== 0) return
  const target = event.target
  if (target instanceof Element && target.closest('button, a, input, textarea, select, label, [role="button"], [contenteditable="true"]')) {
    return
  }
  event.preventDefault()
  inputRef.value?.focus()
}

function onPickFiles(event) {
  const files = Array.from(event.target.files || [])
  for (const file of files) {
    if (attachments.value.length >= MAX_ATTACHMENTS) {
      ElMessage.warning(t('home.attachmentLimit', { count: MAX_ATTACHMENTS }))
      break
    }
    if (file.size > MAX_FILE_SIZE) {
      ElMessage.warning(t('home.attachmentTooLarge', { size: 20 }))
      continue
    }
    if (attachments.value.some((item) => item.name === file.name && item.size === file.size)) {
      continue
    }
    attachments.value.push({ name: file.name, size: file.size, raw: file })
  }
  event.target.value = ''
}

function removeAttachment(index) {
  attachments.value.splice(index, 1)
}

// 语音输入：与课堂共用同一套录音转写逻辑
const { state: voiceState, title: voiceTitle, toggle: toggleVoice } = useVoiceInput((text) => {
  prompt.value = prompt.value ? `${prompt.value} ${text}` : text
})

function onSubmit() {
  const text = prompt.value.trim()
  if (!text) {
    ElMessage.info(t('home.enterTopic'))
    return
  }
  emit('submit', { text, mode: mode.value })
}
</script>

<style scoped>
/* 输入卡片：紫色渐变描边 + 柔和外发光 */
.composer {
  position: relative;
  width: 100%;
  margin-top: 40px;
  padding: 36px 48px 20px;
  background: var(--sto-glass);
  border-radius: var(--sto-radius-lg);
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.22),
    0 0 26px rgba(124, 92, 255, 0.16),
    0 18px 48px rgba(20, 10, 60, 0.14);
  text-align: left;
  transition: box-shadow 0.3s ease;
}
.composer::before {
  content: '';
  position: absolute;
  inset: 0;
  padding: 1px;
  border-radius: inherit;
  background: linear-gradient(
    120deg,
    rgba(168, 142, 255, 0.9),
    rgba(124, 92, 255, 0.35) 36%,
    rgba(124, 92, 255, 0.16) 62%,
    rgba(168, 142, 255, 0.72)
  );
  -webkit-mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
  -webkit-mask-composite: xor;
  mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
  mask-composite: exclude;
  pointer-events: none;
}
.composer:focus-within {
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.5),
    0 0 36px rgba(124, 92, 255, 0.26),
    0 18px 48px rgba(20, 10, 60, 0.18);
}
.composer-input {
  width: 100%;
  border: none;
  outline: none;
  background: transparent;
  font-family: var(--sto-font);
  font-size: 16px;
  color: var(--sto-text-dark);
}
.composer-input::placeholder {
  color: var(--sto-text-faint);
}
.composer-files {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}
.file-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 240px;
  height: 30px;
  padding: 0 8px 0 10px;
  border-radius: var(--sto-radius-pill);
  background: rgba(124, 92, 255, 0.1);
  color: var(--sto-primary);
  font-size: 12px;
}
.file-icon {
  width: 14px;
  height: 14px;
  flex: none;
}
.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.file-remove {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  flex: none;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: currentColor;
  cursor: pointer;
  opacity: 0.7;
  transition: opacity 0.2s ease, background 0.2s ease;
}
.file-remove:hover {
  opacity: 1;
  background: rgba(124, 92, 255, 0.16);
}
.file-remove svg {
  width: 12px;
  height: 12px;
}
.file-input {
  display: none;
}
.chip-divider {
  width: 1px;
  height: 18px;
  margin: 0 2px;
  background: rgba(22, 35, 59, 0.12);
}
.attach-btn {
  display: inline-grid;
  place-items: center;
  width: 28px;
  height: 40px;
  padding: 0;
  border: none;
  background: transparent;
  color: #8a97ab;
  cursor: pointer;
  transition: color 0.2s ease;
}
.attach-btn .icon {
  width: 18px;
  height: 18px;
}
.attach-btn:hover {
  color: var(--sto-primary);
}
.composer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 28px;
}
.mode-chips {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 12px;
  min-width: 0;
}
/* chip（模式切换）：hover 放大 + 底部光效 */
.chip {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 18px;
  border: 1px solid rgba(124, 92, 255, 0.14);
  border-radius: var(--sto-radius-pill);
  background: rgba(255, 255, 255, 0.92);
  color: var(--sto-text-muted);
  font-family: var(--sto-font);
  font-size: 13px;
  font-weight: 500;
  letter-spacing: 0.2px;
  cursor: pointer;
  box-shadow: 0 3px 10px rgba(22, 35, 59, 0.06);
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              background 0.22s ease,
              color 0.22s ease,
              border-color 0.22s ease,
              box-shadow 0.22s ease;
}
.chip::after {
  content: '';
  position: absolute;
  left: 15%;
  right: 15%;
  bottom: -6px;
  height: 8px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.35) 0%,
    rgba(109, 74, 255, 0) 70%
  );
  opacity: 0;
  filter: blur(2px);
  transform: scaleX(0.6);
  transition: opacity 0.22s ease, transform 0.22s ease;
  z-index: -1;
  pointer-events: none;
}
.chip:hover {
  transform: translateY(-2px) scale(1.05);
  background: #fff;
  border-color: rgba(124, 92, 255, 0.36);
  color: var(--sto-text);
  box-shadow: 0 8px 18px rgba(22, 35, 59, 0.1);
}
.chip:hover::after {
  opacity: 1;
  transform: scaleX(1);
}
.chip:active {
  transform: translateY(0) scale(0.97);
}
.chip .icon {
  width: 15px;
  height: 15px;
  transition: transform 0.2s ease;
}
.chip:hover .icon {
  transform: rotate(-8deg) scale(1.05);
}
.chip.active {
  background: linear-gradient(135deg, #f1ecff, #e3dbff);
  border-color: rgba(124, 92, 255, 0.28);
  color: #6d4aff;
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.16);
}
.chip.active:hover {
  background: linear-gradient(135deg, #e9e2ff, #dcd2ff);
  border-color: rgba(124, 92, 255, 0.38);
  box-shadow: 0 10px 22px rgba(109, 74, 255, 0.24);
}
.chip.active::after {
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.32) 0%,
    rgba(109, 74, 255, 0) 70%
  );
}

/* send-btn（圆形发送）：hover 放大 + 脉冲光环 + 底部光效 */
.composer-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}
.voice-btn {
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  border: 1px solid rgba(124, 92, 255, 0.18);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: #8a97ab;
  cursor: pointer;
  transition: all 0.2s ease;
}
.voice-btn .icon {
  width: 18px;
  height: 18px;
}
.voice-btn:hover {
  color: var(--sto-primary);
  background: #f2f0ff;
  transform: translateY(-2px);
}
/* 录音中：红色脉冲 + 声波条 */
.voice-btn.recording {
  color: #fff;
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  border-color: transparent;
  box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.16);
  transform: none;
}
.voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
  transform: none;
}
.voice-btn.busy {
  cursor: progress;
  opacity: 0.75;
}
.voice-waves {
  display: inline-flex;
  align-items: center;
  gap: 2.5px;
  height: 16px;
}
.voice-waves i {
  width: 2.5px;
  height: 6px;
  border-radius: 2px;
  background: currentColor;
  animation: voice-wave 0.9s ease-in-out infinite;
}
.voice-waves i:nth-child(2) {
  animation-delay: 0.15s;
}
.voice-waves i:nth-child(3) {
  animation-delay: 0.3s;
}
@keyframes voice-wave {
  0%,
  100% {
    height: 5px;
  }
  50% {
    height: 16px;
  }
}
.send-btn {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  flex: none;
  border: none;
  border-radius: 50%;
  background: var(--sto-primary);
  color: #fff;
  cursor: pointer;
  box-shadow: var(--sto-shadow-pop);
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease;
}
/* 脉冲环：默认隐藏，hover 时扩散 */
.send-btn::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 50%;
  border: 2px solid var(--sto-primary);
  opacity: 0;
  transform: scale(0.6);
  transition: opacity 0.3s ease, transform 0.3s ease;
}
/* 底部光效 */
.send-btn::after {
  content: '';
  position: absolute;
  left: -2px;
  right: -2px;
  bottom: -12px;
  height: 16px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.55) 0%,
    rgba(109, 74, 255, 0.2) 40%,
    rgba(109, 74, 255, 0) 75%
  );
  opacity: 0;
  filter: blur(2px);
  transition: opacity 0.22s ease, transform 0.22s ease;
  z-index: -1;
  pointer-events: none;
}
.send-btn:hover {
  transform: translateY(-3px) scale(1.1);
  box-shadow: 0 18px 36px rgba(109, 74, 255, 0.45);
}
.send-btn:hover::before {
  opacity: 0.45;
  transform: scale(1.5);
}
.send-btn:hover::after {
  opacity: 1;
  transform: scale(1.1);
}
.send-btn:active {
  transform: translateY(0) scale(0.92);
}
.send-btn:active::before {
  opacity: 0;
}
.send-btn .icon {
  width: 20px;
  height: 20px;
  transition: transform 0.2s ease;
}
.send-btn:hover .icon {
  transform: translateY(-2px);
}

@media (prefers-reduced-motion: reduce) {
  .chip, .chip::after,
  .send-btn, .send-btn::before, .send-btn::after,
  .chip .icon, .send-btn .icon {
    transition: none !important;
    transform: none !important;
    opacity: 1 !important;
  }
}
html[data-theme='dark'] .composer {
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.32),
    0 0 30px rgba(124, 92, 255, 0.2),
    0 18px 48px rgba(0, 0, 0, 0.5);
}

html[data-theme='dark'] .composer:focus-within {
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.58),
    0 0 40px rgba(124, 92, 255, 0.3),
    0 18px 48px rgba(0, 0, 0, 0.55);
}

html[data-theme='dark'] .voice-btn {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.1);
  color: var(--sto-text-muted);
}

html[data-theme='dark'] .voice-btn:hover {
  background: rgba(124, 92, 255, 0.18);
  color: var(--sto-primary-light);
}

/* 深色主题下录音态保持红色，不被上面的深色底覆盖 */
html[data-theme='dark'] .voice-btn.recording,
html[data-theme='dark'] .voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  border-color: transparent;
  color: #fff;
}

html[data-theme='dark'] .attach-btn {
  color: var(--sto-text-muted);
}

html[data-theme='dark'] .attach-btn:hover {
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .chip {
  background: rgba(30, 43, 70, 0.92);
  border-color: rgba(255, 255, 255, 0.12);
  color: var(--sto-text-muted);
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.24);
}

html[data-theme='dark'] .chip:hover {
  background: rgba(42, 58, 94, 0.98);
  border-color: rgba(124, 92, 255, 0.48);
}

html[data-theme='dark'] .chip.active,
html[data-theme='dark'] .chip.active:hover {
  background: rgba(124, 92, 255, 0.26);
  border-color: rgba(124, 92, 255, 0.42);
  color: #d9d0ff;
}

html[data-theme='dark'] .file-chip {
  background: rgba(124, 92, 255, 0.18);
  color: #c9bcff;
}

html[data-theme='dark'] .chip-divider {
  background: rgba(255, 255, 255, 0.16);
}
</style>
