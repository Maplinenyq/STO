<template>
  <div class="class-chat">
    <header class="cc-head">
      <strong>{{ $t('classroom.interactionTitle') }}</strong>
      <span>{{ $t('classroom.interactionSub') }}</span>
    </header>

    <div ref="listRef" class="cc-list">
      <div v-for="m in messages" :key="m.id" class="cc-msg" :class="m.role">
        <template v-if="m.role === 'assistant'">
          <div class="cc-avatar">
            <img v-if="teacherAvatar" :src="teacherAvatar" :alt="teacherName" class="cc-avatar-img" />
            <span v-else>AI</span>
          </div>
          <div class="cc-body">
            <div class="cc-name">{{ teacherName }}</div>
            <div class="cc-bubble">
              <p>
                {{ m.text }}<span v-if="m.streaming" class="caret"></span>
              </p>
              <button class="cc-play" type="button" :title="$t('classroom.playVoice')">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M8 5.5v13l11-6.5-11-6.5Z" fill="currentColor" />
                </svg>
              </button>
            </div>
            <div v-if="m.options && m.options.length && !m.streaming" class="ai-options">
              <button
                v-for="opt in m.options"
                :key="opt"
                class="opt-chip"
                type="button"
                @click="emit('quick-ask', opt)"
              >
                {{ opt }}
              </button>
            </div>
            <div v-if="!m.streaming" class="msg-actions">
              <button class="msg-act" type="button" :title="$t('classroom.copy')" :aria-label="$t('classroom.copy')" @click="emit('copy', m)">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="9" y="9" width="11" height="11" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                  <path d="M15 5.5H6.5A1.5 1.5 0 0 0 5 7v8.5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                </svg>
              </button>
              <button class="msg-act" type="button" :title="$t('classroom.regenerate')" :aria-label="$t('classroom.regenerate')" @click="emit('regenerate', m)">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M20 11a8 8 0 1 0-2.3 6.3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                  <path d="M20 5v6h-6" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
            </div>
          </div>
        </template>

        <template v-else>
          <div class="cc-user">
            <div class="cc-bubble me">{{ m.text }}</div>
            <div class="cc-user-actions">
              <button class="msg-act" type="button" :title="$t('classroom.edit')" :aria-label="$t('classroom.edit')" @click="emit('edit-user', m)">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 20h4l10-10a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                </svg>
              </button>
              <button class="msg-act" type="button" :title="$t('classroom.withdraw')" :aria-label="$t('classroom.withdraw')" @click="emit('withdraw-user', m)">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M5 7h14M10 7V5.5A1.5 1.5 0 0 1 11.5 4h1A1.5 1.5 0 0 1 14 5.5V7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                  <path d="M7 7l.8 12a1.5 1.5 0 0 0 1.5 1.4h5.4a1.5 1.5 0 0 0 1.5-1.4L17 7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                </svg>
              </button>
            </div>
          </div>
          <div class="cc-avatar"><QAvatar :size="26" /></div>
        </template>
      </div>

      <div v-if="thinking" class="cc-thinking">
        <span class="think-dot"></span>
        {{ $t('classroom.thinkingName', { name: teacherName }) }}<span class="think-dots"><i></i><i></i><i></i></span>
      </div>
    </div>

    <div class="cc-input">
      <input
        :value="modelValue"
        type="text"
        :placeholder="$t('classroom.askPlaceholder', { name: teacherName })"
        @input="emit('update:modelValue', $event.target.value)"
        @keydown.enter.prevent="emit('send')"
      />
      <button type="button" :disabled="!modelValue.trim() || thinking" @click="emit('send')">{{ $t('classroom.send') }}</button>
    </div>
  </div>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import QAvatar from '@/components/QAvatar.vue'

defineProps({
  messages: { type: Array, default: () => [] },
  thinking: { type: Boolean, default: false },
  teacherName: { type: String, default: '' },
  teacherAvatar: { type: String, default: '' },
  modelValue: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue', 'send', 'quick-ask', 'copy', 'regenerate', 'edit-user', 'withdraw-user'])

const listRef = ref(null)

async function scroll() {
  await nextTick()
  const el = listRef.value
  if (el) el.scrollTop = el.scrollHeight
}

defineExpose({ scroll })
</script>

<style scoped>
/* ===== 上课模式：课堂互动 ===== */
.class-chat {
  flex: none;
  /* 与编辑模式的讲稿面板同高，切换模式时课件区域不跳动 */
  height: 208px;
  display: flex;
  flex-direction: column;
  padding: 12px 16px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
}
.cc-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 8px;
}
.cc-head strong {
  font-family: var(--sto-font-display);
  font-size: 13px;
  font-weight: 600;
}
.cc-head span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.cc-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 2px 28px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  scroll-behavior: smooth;
}
.cc-list::-webkit-scrollbar {
  width: 5px;
}
.cc-list::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}
.cc-msg {
  display: flex;
  gap: 9px;
  /* 与模式切换滑块一致的水平移动感：AI 从左侧、用户从右侧滑入 */
  animation: msg-in-left 0.28s cubic-bezier(0.4, 0, 0.2, 1) both;
}
.cc-msg.user {
  justify-content: flex-end;
  animation-name: msg-in-right;
}
.cc-avatar {
  width: 28px;
  height: 28px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #cbbcff, #7c5cff 60%, #4b2cc9 100%);
  box-shadow: 0 6px 14px rgba(109, 74, 255, 0.3);
  color: #fff;
  font-size: 9.5px;
  font-weight: 700;
  overflow: hidden;
}
.cc-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: top center;
}
.cc-body {
  max-width: 76%;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.cc-name {
  font-size: 10px;
  color: var(--sto-text-secondary);
}
.cc-bubble {
  position: relative;
  padding: 9px 12px;
  border-radius: 12px 12px 12px 4px;
  background: #f7f8fc;
  border: 1px solid rgba(22, 35, 59, 0.06);
}
.cc-bubble p {
  margin: 0;
  padding-right: 20px;
  font-size: 11.5px;
  line-height: 1.7;
  color: #24324a;
  white-space: pre-wrap;
}
.cc-user {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  min-width: 0;
  max-width: 76%;
}
.cc-user-actions {
  position: absolute;
  z-index: 3;
  top: 50%;
  right: 100%;
  margin-right: 6px;
  padding: 2px;
  display: flex;
  gap: 1px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(22, 35, 59, 0.08);
  box-shadow: 0 6px 14px rgba(22, 35, 59, 0.12);
  opacity: 0;
  pointer-events: none;
  transform: translateY(-50%);
  transition: opacity 0.18s ease;
}
/* 透明桥接区：覆盖气泡与按钮之间的空隙，移动鼠标时不会丢失悬停态 */
.cc-user-actions::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 100%;
  width: 7px;
}
.cc-user-actions .msg-act {
  width: 20px;
  height: 20px;
}
.cc-msg.user:hover .cc-user-actions,
.cc-msg.user:focus-within .cc-user-actions {
  opacity: 1;
  pointer-events: auto;
}
.cc-bubble.me {
  max-width: 100%;
  padding: 9px 13px;
  border: none;
  border-radius: 12px 4px 12px 12px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-size: 11.5px;
  line-height: 1.6;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.2);
}
.cc-play {
  position: absolute;
  right: 7px;
  bottom: 5px;
  width: 18px;
  height: 18px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: #fff;
  color: var(--sto-primary);
  box-shadow: 0 3px 8px rgba(22, 35, 59, 0.14);
  cursor: pointer;
}
.cc-play svg {
  width: 10px;
  height: 10px;
}
.cc-thinking {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 4px;
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.cc-input {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 5px 5px 5px 14px;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 999px;
  background: #fff;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}
.cc-input:focus-within {
  border-color: rgba(109, 74, 255, 0.32);
  box-shadow: 0 8px 20px rgba(109, 74, 255, 0.08);
}
.cc-input input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-family: var(--sto-font);
  font-size: 11.5px;
  color: var(--sto-text-dark);
}
.cc-input input::placeholder {
  color: #9aa6bb;
}
.cc-input button {
  flex: none;
  padding: 6px 14px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-family: var(--sto-font);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.cc-input button:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 14px rgba(109, 74, 255, 0.28);
}
.cc-input button:disabled {
  opacity: 0.4;
  cursor: default;
}
.caret {
  display: inline-block;
  width: 2px;
  height: 13px;
  margin-left: 2px;
  vertical-align: -2px;
  background: var(--sto-primary);
  animation: blink 0.9s steps(1) infinite;
}
.think-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
}
.think-dots {
  display: inline-flex;
  gap: 3px;
}
.think-dots i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #9aa6bb;
  animation: dot-bounce 1.1s infinite;
}
.think-dots i:nth-child(2) {
  animation-delay: 0.15s;
}
.think-dots i:nth-child(3) {
  animation-delay: 0.3s;
}
.ai-options {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 7px;
  margin-top: 11px;
}
.opt-chip {
  width: fit-content;
  max-width: 100%;
  padding: 8px 12px;
  text-align: left;
  white-space: normal;
  word-break: break-word;
  line-height: 1.5;
  border: 1px solid rgba(109, 74, 255, 0.16);
  border-radius: 999px;
  background: #f7f5ff;
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.18s ease;
}
.opt-chip:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
  transform: translateY(-1px);
}
.msg-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 8px;
  opacity: 0.55;
  transition: opacity 0.18s ease;
}
.msg-act {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  padding: 0;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #9aa6bb;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}
.msg-act svg {
  width: 14px;
  height: 14px;
}
.msg-act:hover:not(:disabled) {
  background: rgba(109, 74, 255, 0.1);
  color: var(--sto-primary);
}
.msg-act:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

@keyframes panel-in {
  from {
    opacity: 0;
    transform: translateX(18px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@keyframes msg-in-left {
  from {
    opacity: 0;
    transform: translateX(-18px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@keyframes msg-in-right {
  from {
    opacity: 0;
    transform: translateX(18px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@keyframes blink {
  50% {
    opacity: 0;
  }
}
@keyframes dot-bounce {
  0%,
  100% {
    transform: translateY(0);
    opacity: 0.5;
  }
  50% {
    transform: translateY(-3px);
    opacity: 1;
  }
}

@media (prefers-reduced-motion: reduce) {
  .class-chat,
  .cc-msg {
    animation: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .class-chat {
  background: rgba(20, 29, 48, 0.92);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .cc-input {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.09);
}
html[data-theme='dark'] .cc-input:focus-within {
  border-color: rgba(124, 92, 255, 0.5);
}
html[data-theme='dark'] .cc-input input::placeholder {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .cc-bubble {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .cc-bubble p {
  color: var(--sto-text);
}
html[data-theme='dark'] .cc-bubble.me {
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  border-color: transparent;
  color: #fff;
}
html[data-theme='dark'] .cc-play {
  background: rgba(255, 255, 255, 0.14);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .cc-user-actions {
  background: rgba(28, 36, 56, 0.96);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.45);
}
html[data-theme='dark'] .opt-chip {
  background: rgba(124, 92, 255, 0.14);
}
html[data-theme='dark'] .msg-act {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .msg-act:hover:not(:disabled) {
  background: rgba(124, 92, 255, 0.18);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .cc-list::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.18);
}
</style>
