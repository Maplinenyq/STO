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
    <textarea
      ref="inputRef"
      :value="modelValue"
      rows="1"
      :placeholder="$t('classroom.composerPlaceholder')"
      @input="onInput"
      @keydown.enter.exact.prevent="emit('send')"
    ></textarea>
    <div class="composer-bar">
      <div class="composer-tools">
        <button class="tool-attach" type="button" :title="$t('classroom.attach')" :aria-label="$t('classroom.attach')" @click="fileInput?.click()">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M21 11.5 12.5 20a5 5 0 0 1-7-7l8.5-8.5a3.5 3.5 0 0 1 5 5L10.5 18a2 2 0 0 1-2.8-2.8l7.8-7.8" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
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
          <svg v-else viewBox="0 0 24 24" aria-hidden="true">
            <rect x="9" y="3" width="6" height="11" rx="3" fill="none" stroke="currentColor" stroke-width="1.8" />
            <path d="M5 11a7 7 0 0 0 14 0M12 18v3" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
          </svg>
        </button>
        <button class="send-btn" type="button" :disabled="!modelValue.trim() || thinking" @click="emit('send')">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 19V6M6 12l6-6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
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

const props = defineProps({
  modelValue: { type: String, default: '' },
  thinking: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue', 'send', 'draft-input'])

const { t } = useI18n()
const inputRef = ref(null)

// 引入附件（本地选择，暂不上传）
const fileInput = ref(null)
const attachments = ref([])
const MAX_ATTACHMENTS = 5
const MAX_FILE_SIZE = 20 * 1024 * 1024

// 点击输入框周围的空白区域也能直接聚焦到输入框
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

function onInput(event) {
  emit('update:modelValue', event.target.value)
  emit('draft-input')
}

// 语音输入：与首页共用同一套录音转写逻辑
const { state: voiceState, title: voiceTitle, toggle: toggleVoice } = useVoiceInput((text) => {
  emit('update:modelValue', props.modelValue ? `${props.modelValue} ${text}` : text)
})
</script>

<style scoped>
/* ===== 输入区 ===== */
.composer {
  flex: none;
  margin: 0 12px 12px;
  padding: 10px 12px 8px;
  border: 1px solid rgba(109, 74, 255, 0.12);
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.55), rgba(238, 234, 255, 0.42));
  backdrop-filter: blur(14px) saturate(1.2);
  box-shadow: 0 10px 26px rgba(22, 35, 59, 0.05), inset 0 1px 0 rgba(255, 255, 255, 0.8);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}
.composer:focus-within {
  border-color: rgba(109, 74, 255, 0.32);
  box-shadow: 0 12px 30px rgba(109, 74, 255, 0.1);
}
.composer textarea {
  width: 100%;
  min-height: 42px;
  max-height: 96px;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  font-size: 13.5px;
  line-height: 1.7;
}
.composer textarea::placeholder {
  color: #9aa6bb;
}
.composer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.composer-tools {
  display: flex;
  align-items: center;
  gap: 4px;
}
.tool-attach {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  margin-left: 4px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #9aa6bb;
  cursor: pointer;
  transition: all 0.18s ease;
}
.tool-attach svg {
  width: 14px;
  height: 14px;
}
.tool-attach:hover {
  background: #f2f0ff;
  color: var(--sto-primary);
}
.composer-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.voice-btn {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: #f3f5fb;
  color: #8a97ab;
  cursor: pointer;
  transition: all 0.18s ease;
}
.voice-btn svg {
  width: 16px;
  height: 16px;
}
.voice-btn:hover {
  background: #f2f0ff;
  color: var(--sto-primary);
}
/* 录音中：红色底色 + 声波条 */
.voice-btn.recording {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
  box-shadow: 0 0 0 3px rgba(239, 68, 68, 0.16);
}
.voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
}
.voice-btn.busy {
  cursor: progress;
  opacity: 0.75;
}
.voice-waves {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  height: 14px;
}
.voice-waves i {
  width: 2px;
  height: 5px;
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
    height: 4px;
  }
  50% {
    height: 14px;
  }
}
.file-input {
  display: none;
}
.composer-files {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}
.file-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 220px;
  height: 26px;
  padding: 0 6px 0 9px;
  border-radius: 999px;
  background: rgba(124, 92, 255, 0.1);
  color: var(--sto-primary);
  font-size: 11.5px;
}
.file-icon {
  width: 13px;
  height: 13px;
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
  width: 16px;
  height: 16px;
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
  width: 11px;
  height: 11px;
}
.send-btn {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  cursor: pointer;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.28);
  transition: all 0.2s ease;
}
.send-btn svg {
  width: 16px;
  height: 16px;
}
.send-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(109, 74, 255, 0.36);
}
.send-btn:disabled {
  opacity: 0.4;
  cursor: default;
  box-shadow: none;
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .composer {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.09);
}
html[data-theme='dark'] .composer:focus-within {
  border-color: rgba(124, 92, 255, 0.5);
}
html[data-theme='dark'] .composer textarea::placeholder {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .tool-attach {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .tool-attach:hover {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .file-chip {
  background: rgba(124, 92, 255, 0.18);
}
html[data-theme='dark'] .voice-btn {
  background: rgba(255, 255, 255, 0.06);
  color: var(--sto-text-muted);
}
html[data-theme='dark'] .voice-btn:hover {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
}
/* 深色主题下录音态保持红色 */
html[data-theme='dark'] .voice-btn.recording,
html[data-theme='dark'] .voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
}
</style>
