<template>
  <section class="teacher-stage">
    <div class="ts-glow glow-a"></div>
    <div class="ts-glow glow-b"></div>

    <header class="ts-head">
      <div class="teacher-orb small" :class="{ speaking }">
        <img v-if="teacherAvatar" :src="teacherAvatar" alt="" class="orb-img" />
        <QAvatar v-else :size="36" variant="teacher" />
        <span class="orb-ring"></span>
      </div>
      <div class="chat-ident">
        <strong>{{ $t('classroom.classMode') }} · {{ title }}</strong>
        <span class="ident-status">
          <i class="live-dot"></i>{{ speaking ? $t('classroom.speakingStatus', { name: teacherName }) : $t('classroom.lecturing', { name: teacherName }) }}
        </span>
      </div>
      <div class="chat-actions">
        <ModeSwitch :model-value="mode" @update:model-value="emit('update:mode', $event)" />
        <button class="icon-btn" type="button" :title="$t('classroom.exitClass')" :aria-label="$t('classroom.exitClass')" @click="emit('exit')">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M15 5 8 12l7 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
      </div>
    </header>

    <div class="ts-figure" :class="{ speaking }">
      <Live2DTeacher
        v-if="isLive2D"
        :key="modelUrl"
        :model-url="modelUrl"
        :speaking="speaking"
      />
      <div v-else class="ts-portrait">
        <img v-if="teacherAvatar" :src="teacherAvatar" :alt="teacherName" />
        <div v-else class="portrait-fallback">{{ teacherName.slice(0, 1) }}</div>
      </div>
    </div>

    <div class="ts-caption">
      <span class="cap-bar"></span>
      <p>{{ latestText }}</p>
    </div>

    <div class="ts-tags">
      <span>{{ $t('classroom.tagVoice') }}</span>
      <span>{{ $t('classroom.tagQA') }}</span>
      <span>{{ $t('classroom.tagQuiz') }}</span>
    </div>
    <p class="ts-credit">{{ isLive2D ? $t('classroom.creditLive2d') : $t('classroom.creditAi') }}</p>
  </section>
</template>

<script setup>
import Live2DTeacher from '@/components/Live2DTeacher.vue'
import QAvatar from '@/components/QAvatar.vue'
import ModeSwitch from './ModeSwitch.vue'

defineProps({
  mode: { type: String, default: 'class' },
  teacherAvatar: { type: String, default: '' },
  teacherName: { type: String, default: '' },
  speaking: { type: Boolean, default: false },
  title: { type: String, default: '' },
  isLive2D: { type: Boolean, default: true },
  modelUrl: { type: String, default: '' },
  // 最新一句讲解，显示在教师形象下方的字幕里
  latestText: { type: String, default: '' }
})
const emit = defineEmits(['update:mode', 'exit'])
</script>

<style scoped>
.teacher-stage {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 20px 18px;
  border-radius: 20px;
  background: linear-gradient(165deg, #fbfaff 0%, #f3f0ff 48%, #eef3ff 100%);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
  overflow: hidden;
  animation: panel-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.ts-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(46px);
  opacity: 0.55;
  pointer-events: none;
}
.glow-a {
  width: 260px;
  height: 260px;
  top: -70px;
  right: -80px;
  background: #cbbcff;
}
.glow-b {
  width: 240px;
  height: 240px;
  bottom: -80px;
  left: -70px;
  background: #bcd2ff;
}
.ts-head {
  position: relative;
  z-index: 1;
  width: 100%;
  flex: none;
  display: flex;
  align-items: center;
  gap: 11px;
  padding-bottom: 13px;
  border-bottom: 1px solid rgba(22, 35, 59, 0.06);
}
.teacher-orb {
  position: relative;
  width: 44px;
  height: 44px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #c7b8ff, #7c5cff 55%, #4c2fd6 100%);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.32);
}
.teacher-orb.small {
  width: 36px;
  height: 36px;
}
.orb-img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
  object-position: top center;
}
.orb-ring {
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  border: 1px solid rgba(109, 74, 255, 0.35);
  animation: ring-breathe 3.2s ease-in-out infinite;
}
.teacher-orb.speaking .orb-ring {
  border-color: rgba(109, 74, 255, 0.65);
  animation-duration: 1.4s;
}
.chat-ident {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  overflow: hidden;
}
.chat-ident strong {
  font-size: 14px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.chat-ident span {
  font-size: 12px;
  color: var(--sto-text-secondary);
}
.ident-status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
/* 头部右侧：模式切换 + 返回 */
.chat-actions {
  margin-left: auto;
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
}
.icon-btn {
  width: 34px;
  height: 34px;
  flex: none;
  display: grid;
  place-items: center;
  border: 1px solid var(--sto-primary);
  border-radius: 50%;
  background: var(--sto-primary);
  color: #fff;
  cursor: pointer;
  transition: all 0.2s ease;
}
.icon-btn svg {
  width: 17px;
  height: 17px;
}
.icon-btn:hover {
  color: #fff;
  background: #5a3fd0;
  border-color: #5a3fd0;
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.28);
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.5);
  animation: pulse-dot 2s infinite;
}
.ts-figure {
  position: relative;
  z-index: 1;
  margin-top: 6px;
  width: 100%;
  flex: 1;
  min-height: 0;
}
.ts-portrait {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
.ts-portrait img {
  height: 100%;
  width: auto;
  max-width: 100%;
  object-fit: contain;
  object-position: bottom center;
  border-radius: 18px;
  box-shadow: 0 18px 42px rgba(22, 35, 59, 0.16);
}
.portrait-fallback {
  width: 120px;
  height: 120px;
  display: grid;
  place-items: center;
  margin-bottom: 40px;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #d6caff, #7c5cff 58%, #4b2cc9 100%);
  box-shadow: 0 20px 44px rgba(109, 74, 255, 0.34);
  color: #fff;
  font-family: var(--sto-font-display);
  font-size: 40px;
}
.ts-caption {
  position: relative;
  z-index: 1;
  width: 100%;
  margin-top: 12px;
  padding: 12px 14px;
  display: flex;
  gap: 9px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(109, 74, 255, 0.14);
  backdrop-filter: blur(8px);
}
.cap-bar {
  flex: none;
  width: 3px;
  border-radius: 999px;
  background: linear-gradient(180deg, #7c5cff, #a78bfa);
}
.ts-caption p {
  margin: 0;
  font-size: 11px;
  line-height: 1.7;
  color: #3c4a66;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.ts-tags {
  position: relative;
  z-index: 1;
  margin-top: auto;
  padding-top: 18px;
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  justify-content: center;
}
.ts-tags span {
  padding: 5px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(22, 35, 59, 0.06);
  font-size: 10px;
  color: var(--sto-text-secondary);
}
.ts-credit {
  position: relative;
  z-index: 1;
  margin: 8px 0 0;
  font-size: 9px;
  letter-spacing: 0.04em;
  color: #a6b0c3;
}

@keyframes panel-in {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@keyframes pulse-dot {
  0% {
    box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.45);
  }
  70% {
    box-shadow: 0 0 0 6px rgba(34, 197, 94, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(34, 197, 94, 0);
  }
}
@keyframes ring-breathe {
  0%,
  100% {
    transform: scale(1);
    opacity: 0.5;
  }
  50% {
    transform: scale(1.08);
    opacity: 0.9;
  }
}

@media (prefers-reduced-motion: reduce) {
  .teacher-stage,
  .live-dot,
  .orb-ring {
    animation: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .icon-btn {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
}
html[data-theme='dark'] .icon-btn:hover {
  background: #5a3fd0;
  border-color: #5a3fd0;
  color: #fff;
}
html[data-theme='dark'] .ts-head {
  border-bottom-color: rgba(255, 255, 255, 0.07);
}
html[data-theme='dark'] .teacher-stage {
  background: linear-gradient(165deg, #141d32 0%, #171e35 48%, #121a2c 100%);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .glow-a {
  background: #6d4aff;
  opacity: 0.3;
}
html[data-theme='dark'] .glow-b {
  background: #3b6bd6;
  opacity: 0.24;
}
html[data-theme='dark'] .ts-caption {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.24);
}
html[data-theme='dark'] .ts-caption p {
  color: var(--sto-text);
}
html[data-theme='dark'] .ts-tags span {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .ts-credit {
  color: var(--sto-text-faint);
}
</style>
