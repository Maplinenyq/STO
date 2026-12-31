<template>
  <div class="msg" :class="m.role">
    <template v-if="m.role === 'user'">
      <div class="user-block">
        <div class="bubble user-bubble">{{ m.text }}</div>
        <div class="user-actions">
          <button class="msg-act" type="button" :title="$t('classroom.edit')" :aria-label="$t('classroom.edit')" @click="emit('edit-user')">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M4 20h4l10-10a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
            </svg>
          </button>
          <button class="msg-act" type="button" :title="$t('classroom.withdraw')" :aria-label="$t('classroom.withdraw')" @click="emit('withdraw-user')">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M5 7h14M10 7V5.5A1.5 1.5 0 0 1 11.5 4h1A1.5 1.5 0 0 1 14 5.5V7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
              <path d="M7 7l.8 12a1.5 1.5 0 0 0 1.5 1.4h5.4a1.5 1.5 0 0 0 1.5-1.4L17 7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
            </svg>
          </button>
        </div>
      </div>
      <div class="user-avatar"><QAvatar :size="30" /></div>
    </template>

    <template v-else>
      <div class="ai-block">
        <div class="ai-meta">
          <span class="ai-dot"></span>
          <span class="ai-meta-text">{{ meta }}</span>
          <button
            v-if="m.steps && m.steps.length"
            class="trace-toggle"
            type="button"
            :aria-expanded="traceOpen"
            :title="$t('classroom.thinkingTrace')"
            :aria-label="$t('classroom.thinkingTrace')"
            @click="traceOpen = !traceOpen"
          >
            <svg viewBox="0 0 16 16" aria-hidden="true">
              <path d="m6 4 4 4-4 4" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
        </div>
        <Transition name="trace">
          <div v-if="traceOpen && m.steps && m.steps.length" class="trace-panel">
            <p class="trace-caption">{{ $t('classroom.thinkingProcess') }}</p>
            <div v-for="(step, index) in m.steps" :key="step.id || index" class="trace-step">
              <span class="trace-marker" :class="step.status" aria-hidden="true">
                {{ step.status === 'failed' ? '!' : '✓' }}
              </span>
              <div class="trace-copy">
                <p class="trace-title">{{ step.title }}</p>
                <p v-if="step.detail" class="trace-detail">{{ step.detail }}</p>
              </div>
            </div>
          </div>
        </Transition>
        <div class="ai-card">
          <div v-if="m.generating" class="ai-generating">
            <span class="gen-dots" aria-hidden="true"><i></i><i></i><i></i></span>
            <span class="gen-label">{{ m.text }}</span>
            <span class="gen-elapsed">{{ $t('classroom.elapsedSeconds', { s: elapsed }) }}</span>
          </div>
          <p v-else class="ai-text">
            {{ m.text }}<span v-if="m.streaming" class="caret"></span>
          </p>
          <div v-if="m.generating" class="gen-bar" aria-hidden="true"><span></span></div>
          <div v-if="!m.generating && m.options && m.options.length && !m.streaming" class="ai-options">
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
          <div v-if="!m.streaming && !m.generating" class="msg-actions">
            <button class="msg-act" type="button" :title="$t('classroom.copy')" :aria-label="$t('classroom.copy')" @click="emit('copy')">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <rect x="9" y="9" width="11" height="11" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                <path d="M15 5.5H6.5A1.5 1.5 0 0 0 5 7v8.5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
              </svg>
            </button>
            <button class="msg-act" type="button" :title="$t('classroom.regenerate')" :aria-label="$t('classroom.regenerate')" @click="emit('regenerate')">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M20 11a8 8 0 1 0-2.3 6.3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                <path d="M20 5v6h-6" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>
        </div>
        <div v-if="m.coursewares && m.coursewares.length" class="rec-block">
          <p class="rec-title">
            {{ $t('classroom.recommendCourses') }}
            <span class="rec-sub">{{ $t('classroom.coursePickHint') }}</span>
          </p>
          <div class="rec-course-grid">
            <button
              v-for="c in m.coursewares"
              :key="'cw-' + c.id"
              class="rec-course-card"
              type="button"
              @click="emit('pick-course', c)"
            >
              <span class="rec-cover">
                <img v-if="covers[c.id]" :src="covers[c.id]" :alt="coursewareTitle(c, { bracket: false, withSubtitle: false })" />
                <span v-else class="rec-cover-fallback">
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <rect x="3" y="4" width="18" height="14" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                    <path d="M8 21h8M12 18v3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                  </svg>
                </span>
                <span class="rec-cover-chip">{{ $t('common.pages', { n: c.slideCount }) }}</span>
              </span>
              <span class="rec-course-name">{{ coursewareTitle(c) }}</span>
            </button>
          </div>
        </div>
        <div v-if="m.teachers && m.teachers.length" class="rec-block">
          <p class="rec-title">
            {{ $t('classroom.recommendTeachers') }}
            <span class="rec-sub">{{ $t('classroom.teacherPickHint') }}</span>
          </p>
          <div class="rec-teacher-grid">
            <button
              v-for="item in m.teachers"
              :key="'t-' + item.id"
              class="rec-teacher-card"
              :class="{ selected: selectedTeacherId === item.id }"
              type="button"
              @click="emit('pick-teacher', item)"
            >
              <img v-if="item.avatarUrl" class="rec-avatar" :src="item.avatarUrl" alt="" />
              <Live2DTeacher
                v-else-if="item.modelType === 'live2d' && item.live2dModel"
                :key="'rc-' + item.id + item.live2dModel"
                :model-url="item.live2dModel"
                :frame="teacherCardFrame(item)"
                class="rec-live2d"
              />
              <QAvatar v-else class="rec-avatar" :size="30" variant="teacher" />
              <span class="rec-main">
                <span class="rec-name">{{ teacherName(item) }}</span>
                <span class="rec-tag-row">
                  <span v-for="tag in teacherTagList(item)" :key="tag" class="rec-tag">{{ tag }}</span>
                </span>
              </span>
              <span v-if="selectedTeacherId === item.id" class="rec-check">✓</span>
            </button>
          </div>
        </div>
        <div v-if="m.switchButton" class="switch-class-row">
          <button class="switch-class-btn" type="button" @click="emit('switch-class')">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <rect x="3" y="4" width="18" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
              <path d="M10.2 7.6v4.8l4-2.4-4-2.4Z" fill="currentColor" />
            </svg>
            {{ $t('classroom.switchLearning') }}
          </button>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import Live2DTeacher from '@/components/Live2DTeacher.vue'
import QAvatar from '@/components/QAvatar.vue'
import { coursewareTitle } from '@/utils/courseware'
import { localizeTeacherName, localizeTeacherTags } from '@/utils/teacherText'

defineProps({
  m: { type: Object, required: true },
  // 顶部的状态说明由父组件按时长 / 场景算好传入
  meta: { type: String, default: '' },
  elapsed: { type: Number, default: 0 },
  covers: { type: Object, default: () => ({}) },
  selectedTeacherId: { type: [Number, String], default: null }
})
const emit = defineEmits([
  'edit-user',
  'withdraw-user',
  'copy',
  'regenerate',
  'quick-ask',
  'pick-course',
  'pick-teacher',
  'switch-class'
])
const { t, locale } = useI18n()
const traceOpen = ref(false)

function teacherTagList(item) {
  const tags = localizeTeacherTags(item?.tags, locale.value).slice(0, 2)
  return tags.length ? tags : [t('classroom.onlineStatus')]
}

function teacherName(item) {
  return localizeTeacherName(item?.name, locale.value)
}

// 与教师管理页一致：全身校服模型裁半身，胸像模型完整展示
function teacherCardFrame(item) {
  const url = item?.live2dModel || ''
  return ['/chitose/', '/hibiki/', '/tsumiki/', '/z16/', '/haru/'].some((key) => url.includes(key))
    ? 'bust'
    : 'contain'
}
</script>

<style scoped>
/* 与模式切换滑块一致的水平移动感：AI 从左侧、用户从右侧滑入各自位置 */
.msg {
  animation: msg-in-left 0.28s cubic-bezier(0.4, 0, 0.2, 1) both;
}
.msg.user {
  animation-name: msg-in-right;
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
  gap: 8px;
}
.user-block {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  min-width: 0;
  max-width: 82%;
}
.user-avatar {
  flex: none;
  margin-top: 1px;
  filter: drop-shadow(0 4px 8px rgba(22, 35, 59, 0.12));
}
.user-bubble {
  max-width: 100%;
  padding: 10px 14px;
  border-radius: 16px 4px 16px 16px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-size: 14px;
  line-height: 1.7;
  box-shadow: 0 8px 20px rgba(109, 74, 255, 0.24);
}
/* 悬停或聚焦时在学生气泡左侧浮出编辑 / 撤回 */
.user-actions {
  position: absolute;
  z-index: 3;
  top: 50%;
  right: 100%;
  margin-right: 7px;
  padding: 3px;
  display: flex;
  gap: 2px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(22, 35, 59, 0.08);
  box-shadow: 0 6px 16px rgba(22, 35, 59, 0.12);
  opacity: 0;
  pointer-events: none;
  transform: translateY(-50%);
  transition: opacity 0.18s ease;
}
/* 透明桥接区：覆盖气泡与按钮之间的空隙，移动鼠标时不会丢失悬停态 */
.user-actions::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 100%;
  width: 8px;
}
.user-actions .msg-act {
  width: 22px;
  height: 22px;
}
.msg.user:hover .user-actions,
.msg.user:focus-within .user-actions {
  opacity: 1;
  pointer-events: auto;
}
.ai-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0 2px 7px;
  font-size: 11.5px;
  color: var(--sto-text-secondary);
}
.ai-meta-text {
  line-height: 1.4;
}
.trace-toggle {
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
  color: var(--sto-text-muted);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}
.trace-toggle svg {
  width: 13px;
  height: 13px;
  transition: transform 0.18s ease;
}
.trace-toggle[aria-expanded='true'] svg {
  transform: rotate(90deg);
}
.trace-toggle:hover {
  background: rgba(109, 74, 255, 0.08);
  color: var(--sto-primary);
}
.trace-panel {
  margin: -2px 0 9px;
  padding: 10px 12px;
  border: 1px solid rgba(255, 255, 255, 0.68);
  border-radius: 12px;
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.62), rgba(255, 255, 255, 0.38));
  -webkit-backdrop-filter: blur(14px) saturate(1.2);
  backdrop-filter: blur(14px) saturate(1.2);
  box-shadow:
    0 6px 18px rgba(35, 50, 90, 0.05),
    0 1px 0 rgba(255, 255, 255, 0.7) inset;
}
.trace-caption {
  margin: 0 0 8px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: var(--sto-text-faint);
}
.trace-step {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.trace-step + .trace-step {
  margin-top: 8px;
}
.trace-marker {
  flex: none;
  display: grid;
  place-items: center;
  width: 16px;
  height: 16px;
  margin-top: 1px;
  border-radius: 50%;
  background: rgba(16, 168, 132, 0.12);
  color: #0e9b78;
  font-size: 10px;
  font-weight: 700;
  line-height: 1;
}
.trace-marker.failed {
  background: rgba(226, 87, 87, 0.12);
  color: #c05a5a;
}
.trace-copy {
  min-width: 0;
}
.trace-title {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
  color: var(--sto-text-dark);
}
.trace-detail {
  margin: 2px 0 0;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--sto-text-muted);
  word-break: break-word;
}
.trace-enter-active,
.trace-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.trace-enter-from,
.trace-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
.ai-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
}
.ai-card {
  padding: 12px 14px;
  border: 1px solid rgba(255, 255, 255, 0.72);
  border-radius: 14px;
  /* 浅色主题也使用半透明磨砂玻璃，和深色主题的透明卡片保持同一种质感 */
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.72), rgba(255, 255, 255, 0.46));
  -webkit-backdrop-filter: blur(18px) saturate(1.25);
  backdrop-filter: blur(18px) saturate(1.25);
  box-shadow:
    0 10px 28px rgba(35, 50, 90, 0.07),
    0 1px 0 rgba(255, 255, 255, 0.85) inset,
    0 0 0 1px rgba(22, 35, 59, 0.025);
}
.ai-text {
  margin: 0;
  font-size: 14px;
  line-height: 1.8;
  color: #24324a;
  white-space: pre-wrap;
  word-break: break-word;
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
/* 生成中：跳动三点 + 流光进度条，替代静态占位 */
.ai-generating {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 22px;
}
.gen-elapsed {
  margin-left: auto;
  flex: none;
  font-size: 11.5px;
  color: var(--sto-text-faint);
  font-variant-numeric: tabular-nums;
}
.gen-dots {
  display: inline-flex;
  gap: 4px;
}
.gen-dots i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--sto-primary);
  animation: dot-bounce 1.1s infinite;
}
.gen-dots i:nth-child(2) {
  animation-delay: 0.15s;
}
.gen-dots i:nth-child(3) {
  animation-delay: 0.3s;
}
.gen-label {
  font-size: 14px;
  color: #24324a;
}
.gen-bar {
  position: relative;
  height: 4px;
  margin-top: 10px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(109, 74, 255, 0.1);
}
.gen-bar span {
  position: absolute;
  top: 0;
  left: -40%;
  width: 40%;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(
    90deg,
    rgba(109, 74, 255, 0) 0%,
    var(--sto-primary) 50%,
    rgba(109, 74, 255, 0) 100%
  );
  animation: gen-slide 1.4s ease-in-out infinite;
}
@keyframes gen-slide {
  0% {
    left: -40%;
  }
  100% {
    left: 100%;
  }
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
  border: 1px solid rgba(109, 74, 255, 0.18);
  border-radius: 999px;
  background: linear-gradient(145deg, rgba(247, 245, 255, 0.72), rgba(255, 255, 255, 0.5));
  color: var(--sto-primary);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
  box-shadow:
    0 2px 8px rgba(35, 50, 90, 0.04),
    0 1px 0 rgba(255, 255, 255, 0.75) inset;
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
/* 单条回复底部：复制 / 编辑 / 撤回 */
.msg-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 8px;
  opacity: 0.55;
  transition: opacity 0.18s ease;
}
.ai-card:hover .msg-actions {
  opacity: 1;
}

/* 智能搜索：推荐课程 / 老师卡片 */
.rec-block {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-top: 10px;
}
.rec-title {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  color: var(--sto-text-secondary);
}
.rec-sub {
  margin-left: 6px;
  font-weight: 400;
  opacity: 0.8;
}
/* 推荐老师：两列小卡片，露出头像即可 */
.rec-teacher-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.rec-teacher-card {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
  padding: 6px 8px;
  text-align: left;
  border: 1px solid rgba(109, 74, 255, 0.14);
  border-radius: 10px;
  background: #f9f8ff;
  font-family: var(--sto-font);
  cursor: pointer;
  transition: all 0.18s ease;
}
.rec-teacher-card:hover {
  border-color: rgba(109, 74, 255, 0.4);
  background: #f3f0ff;
  transform: translateY(-1px);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.1);
}
.rec-teacher-card.selected {
  border-color: var(--sto-primary);
  background: #f1edff;
}
.switch-class-row {
  margin-top: 10px;
}
.switch-class-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #5a3fd0);
  color: #fff;
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.25);
  transition: all 0.18s ease;
}
.switch-class-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 12px 22px rgba(109, 74, 255, 0.32);
}
.switch-class-btn svg {
  width: 15px;
  height: 15px;
}
/* 推荐课程：两列封面卡片 */
.rec-course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.rec-course-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 0;
  text-align: left;
  border: none;
  background: transparent;
  font-family: var(--sto-font);
  cursor: pointer;
}
.rec-cover {
  position: relative;
  display: block;
  width: 100%;
  aspect-ratio: 16 / 10;
  border: 1px solid rgba(109, 74, 255, 0.14);
  border-radius: 10px;
  overflow: hidden;
  background: linear-gradient(135deg, #efeaff, #e6f0ff);
}
.rec-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.25s ease;
}
.rec-course-card:hover .rec-cover img {
  transform: scale(1.04);
}
.rec-cover-fallback {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: var(--sto-primary);
}
.rec-cover-fallback svg {
  width: 22px;
  height: 22px;
}
.rec-cover-chip {
  position: absolute;
  right: 6px;
  bottom: 6px;
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.6);
  color: #fff;
  font-size: 10px;
  line-height: 1.5;
}
.rec-course-name {
  font-size: 12.5px;
  color: #24324a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rec-teacher-card .rec-name {
  font-size: 12px;
}
.rec-tag-row {
  display: flex;
  gap: 3px;
  overflow: hidden;
}
.rec-tag {
  flex: none;
  max-width: 62px;
  padding: 1px 5px;
  border-radius: 999px;
  background: #efeaff;
  color: var(--sto-primary);
  font-size: 10px;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rec-check {
  flex: none;
  margin-left: auto;
  width: 16px;
  height: 16px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: var(--sto-primary);
  color: #fff;
  font-size: 10px;
  line-height: 1;
}
.rec-avatar {
  flex: none;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
  background: #efeaff;
}
/* Live2D 老师：卡片里展示与管理页一致的真实形象 */
.rec-live2d {
  flex: none;
  width: 40px;
  height: 46px;
  border-radius: 10px;
  overflow: hidden;
  background: linear-gradient(160deg, #efeaff, #e6f0ff);
}
.rec-live2d :deep(.live2d-fallback) {
  gap: 0;
}
.rec-live2d :deep(.fallback-orb) {
  width: 100%;
  height: 100%;
  border-radius: 10px;
  font-size: 9px;
  box-shadow: none;
}
.rec-live2d :deep(.live2d-fallback p) {
  display: none;
}
.rec-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.rec-name {
  font-size: 13px;
  color: #24324a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
  .msg {
    animation: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .ai-card {
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.085), rgba(255, 255, 255, 0.035));
  border-color: rgba(255, 255, 255, 0.12);
  -webkit-backdrop-filter: blur(18px) saturate(1.2);
  backdrop-filter: blur(18px) saturate(1.2);
  box-shadow:
    0 10px 28px rgba(0, 0, 0, 0.28),
    0 1px 0 rgba(255, 255, 255, 0.08) inset;
}
html[data-theme='dark'] .ai-text {
  color: var(--sto-text);
}
html[data-theme='dark'] .trace-toggle {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .trace-toggle:hover {
  background: rgba(124, 92, 255, 0.18);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .trace-panel {
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.075), rgba(255, 255, 255, 0.03));
  border-color: rgba(255, 255, 255, 0.11);
  box-shadow:
    0 8px 20px rgba(0, 0, 0, 0.25),
    0 1px 0 rgba(255, 255, 255, 0.06) inset;
}
html[data-theme='dark'] .trace-title {
  color: var(--sto-text);
}
html[data-theme='dark'] .trace-marker {
  background: rgba(52, 211, 173, 0.16);
  color: #6fe0c0;
}
html[data-theme='dark'] .trace-marker.failed {
  background: rgba(248, 113, 113, 0.16);
  color: #f09696;
}
html[data-theme='dark'] .opt-chip {
  background: linear-gradient(145deg, rgba(124, 92, 255, 0.2), rgba(124, 92, 255, 0.1));
  border-color: rgba(160, 140, 255, 0.24);
  box-shadow: 0 1px 0 rgba(255, 255, 255, 0.06) inset;
}
html[data-theme='dark'] .opt-chip:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.28);
}
html[data-theme='dark'] .msg-act {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .msg-act:hover:not(:disabled) {
  background: rgba(124, 92, 255, 0.18);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .user-actions {
  background: rgba(28, 36, 56, 0.96);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.45);
}

/* 智能搜索：暗色下的推荐卡片 */
html[data-theme='dark'] .rec-title,
html[data-theme='dark'] .rec-sub {
  color: var(--sto-text-secondary);
}
html[data-theme='dark'] .rec-teacher-card {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.1);
}
html[data-theme='dark'] .rec-teacher-card:hover {
  background: rgba(124, 92, 255, 0.16);
  border-color: rgba(124, 92, 255, 0.42);
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.35);
}
html[data-theme='dark'] .rec-teacher-card.selected {
  background: rgba(124, 92, 255, 0.22);
  border-color: var(--sto-primary-light);
}
html[data-theme='dark'] .rec-name,
html[data-theme='dark'] .rec-course-name {
  color: var(--sto-text);
}
html[data-theme='dark'] .rec-tag {
  background: rgba(124, 92, 255, 0.2);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .rec-cover {
  background: linear-gradient(135deg, rgba(124, 92, 255, 0.24), rgba(56, 189, 248, 0.14));
  border-color: rgba(255, 255, 255, 0.1);
}
html[data-theme='dark'] .rec-live2d {
  background: linear-gradient(160deg, rgba(124, 92, 255, 0.26), rgba(56, 189, 248, 0.12));
}
html[data-theme='dark'] .rec-cover-fallback {
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .switch-class-btn {
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.4);
}
</style>
