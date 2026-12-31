<template>
  <section class="lecture-flow" :class="{ 'is-embedded': embedded }">
    <header v-if="!embedded" class="lf-head">
      <div class="lf-head-text">
        <strong>{{ $t('classroom.lectureFlowTitle') }}</strong>
        <span>{{ $t('classroom.lectureFlowSub') }}</span>
      </div>
      <span v-if="beats.length" class="lf-count">{{ $t('classroom.lectureFlowCount', { n: beats.length }) }}</span>
    </header>

    <div v-if="loading && !groups.length" class="lf-skeleton">
      <div v-for="n in 2" :key="n" class="lf-skeleton-group">
        <span class="lf-skeleton-no"></span>
        <div class="lf-skeleton-nodes">
          <span class="lf-skeleton-card narrow"></span>
          <span class="lf-skeleton-card wide"></span>
        </div>
      </div>
    </div>

    <div v-else-if="!groups.length" class="lf-empty">
      <span class="lf-empty-icon" aria-hidden="true">
        <svg viewBox="0 0 24 24">
          <path d="M5 6.5h14M5 12h8M5 17.5h5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
          <circle cx="17" cy="16.5" r="3.2" fill="none" stroke="currentColor" stroke-width="1.5" />
          <path d="M19.4 18.9 21.5 21" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
        </svg>
      </span>
      <p class="lf-empty-title">{{ $t('classroom.lectureFlowEmptyTitle') }}</p>
      <p class="lf-empty-sub">{{ $t('classroom.lectureFlowEmptySub') }}</p>
    </div>

    <div v-else ref="scrollerRef" class="lf-track" @wheel="onWheel">
      <div
        v-for="group in groups"
        :key="group.id"
        class="lf-group"
        :class="{ active: group.id === activeBeatId, 'is-opening': group.opening }"
        :title="group.title || undefined"
        :aria-current="group.id === activeBeatId ? 'step' : undefined"
      >
        <div class="lf-group-head">
          <span class="lf-no">{{ group.opening ? $t('classroom.lectureOpening') : group.indexLabel }}</span>
          <span v-if="!group.opening" class="lf-page">P{{ group.page }}</span>
        </div>
        <div class="lf-nodes">
          <button
            v-for="node in group.nodes"
            :key="node.id"
            type="button"
            class="lf-node"
            :class="[node.type === 'spotlight' ? 'is-spotlight' : 'is-speech']"
            @click="emit('select-beat', group)"
          >
            <template v-if="node.type === 'spotlight'">
              <span class="lf-node-head">
                <svg viewBox="0 0 20 20" aria-hidden="true">
                  <circle cx="10" cy="10" r="4.2" fill="none" stroke="currentColor" stroke-width="1.5" />
                  <path d="M10 1.8v2.4M10 15.8v2.4M1.8 10h2.4M15.8 10h2.4" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                  <circle cx="10" cy="10" r="1.2" fill="currentColor" />
                </svg>
                <span class="lf-node-label">{{ $t('classroom.lectureNodeSpotlight') }}</span>
              </span>
              <span class="lf-target">{{ targetText(node) }}</span>
            </template>
            <template v-else>
              <span class="lf-node-head">
                <svg viewBox="0 0 20 20" aria-hidden="true">
                  <rect x="7.4" y="2.4" width="5.2" height="9.2" rx="2.6" fill="none" stroke="currentColor" stroke-width="1.5" />
                  <path d="M4.8 9.6a5.2 5.2 0 0 0 10.4 0M10 14.8v2.6M7.4 17.4h5.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                </svg>
                <span class="lf-node-label lf-voice" :class="voiceClass(node)">{{ voiceLabel(node) }}</span>
                <span class="lf-play" :title="$t('classroom.lectureVoiceLater')" aria-hidden="true">
                  <svg viewBox="0 0 16 16">
                    <path d="M6.2 4.2 11 8l-4.8 3.8V4.2Z" fill="currentColor" />
                  </svg>
                </span>
              </span>
              <span class="lf-speech">{{ node.text || $t('classroom.lectureSpeechEmpty') }}</span>
            </template>
          </button>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({
  beats: { type: Array, default: () => [] },
  activeBeatId: { type: String, default: '' },
  loading: { type: Boolean, default: false },
  openingText: { type: String, default: '' },
  embedded: { type: Boolean, default: false }
})
const emit = defineEmits(['select-beat'])
const { t } = useI18n()

const scrollerRef = ref(null)

// 开场白不属于课件流程数据，由当前教师动态拼在最前面；其余按每页 note 生成的讲解段排列。
const groups = computed(() => {
  const list = []
  const beats = Array.isArray(props.beats) ? props.beats : []
  if (!beats.length) return list
  const opening = String(props.openingText || '').trim()
  if (opening) {
    list.push({
      id: 'opening',
      page: 1,
      title: t('classroom.lectureOpening'),
      opening: true,
      indexLabel: '',
      nodes: [{ id: 'opening-speech', type: 'speech', text: opening, voiceStatus: 'none' }]
    })
  }
  beats.forEach((beat, index) => {
    list.push({
      ...beat,
      opening: false,
      indexLabel: String(index + 1).padStart(2, '0'),
      nodes: Array.isArray(beat.nodes) ? beat.nodes : []
    })
  })
  return list
})

function targetText(node) {
  const prefix = node.target === 'page'
    ? t('classroom.lectureTargetPage')
    : t('classroom.lectureTargetText')
  return node.targetLabel ? `→ ${prefix} · ${node.targetLabel}` : `→ ${prefix}`
}

function voiceClass(node) {
  const status = node.voiceStatus || 'none'
  return ['ready', 'generating', 'failed'].includes(status) ? `voice-${status}` : 'voice-none'
}

function voiceLabel(node) {
  const status = node.voiceStatus || 'none'
  if (status === 'ready') return t('classroom.lectureVoiceReady')
  if (status === 'generating') return t('classroom.lectureVoiceGenerating')
  if (status === 'failed') return t('classroom.lectureVoiceFailed')
  return t('classroom.lectureVoiceNone')
}

// 当前页变化时把对应流程组滚动到可视区中间
function scrollActiveIntoView(behavior = 'smooth') {
  const scroller = scrollerRef.value
  if (!scroller) return
  const active = scroller.querySelector('.lf-group.active')
  if (!active) return
  const scrollerRect = scroller.getBoundingClientRect()
  const activeRect = active.getBoundingClientRect()
  const padding = 12
  const activeLeft = scroller.scrollLeft + activeRect.left - scrollerRect.left
  const activeRight = activeLeft + activeRect.width
  const viewLeft = scroller.scrollLeft
  const viewRight = viewLeft + scroller.clientWidth
  if (activeLeft >= viewLeft + padding && activeRight <= viewRight - padding) return
  const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  scroller.scrollTo({
    left: Math.max(0, activeLeft - (scroller.clientWidth - activeRect.width) / 2),
    behavior: reduce || behavior === 'auto' ? 'auto' : behavior
  })
}

watch(
  () => [props.activeBeatId, props.beats, props.loading, props.openingText],
  async () => {
    await nextTick()
    scrollActiveIntoView()
  }
)

onMounted(async () => {
  await nextTick()
  scrollActiveIntoView('auto')
})

function onWheel(e) {
  const el = e.currentTarget
  if (!el || el.scrollWidth <= el.clientWidth) return
  const delta = e.deltaY || e.deltaX
  if (!delta) return
  e.preventDefault()
  el.scrollLeft += delta
}
</script>

<style scoped>
.lecture-flow {
  height: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.lecture-flow:not(.is-embedded) {
  padding: 14px 16px 12px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
}
.lf-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
}
.lf-head-text {
  display: flex;
  align-items: baseline;
  gap: 10px;
  min-width: 0;
}
.lf-head-text strong {
  font-family: var(--sto-font-display);
  font-size: 13px;
  font-weight: 600;
  color: var(--sto-text-dark);
  white-space: nowrap;
}
.lf-head-text span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.lf-count {
  flex: none;
  margin-left: auto;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(124, 107, 176, 0.1);
  color: var(--sto-text-secondary);
  font-size: 10px;
}
.lf-track {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: flex-start;
  gap: 26px;
  overflow-x: auto;
  overflow-y: hidden;
  padding: 2px 2px 8px;
  scrollbar-width: thin;
}
.lf-track::-webkit-scrollbar {
  height: 5px;
}
.lf-track::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.16);
  border-radius: 999px;
}
.lf-group {
  position: relative;
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.lf-group:not(:last-child)::after {
  content: '';
  position: absolute;
  top: 59px;
  right: -17px;
  width: 8px;
  height: 8px;
  border-top: 1.5px solid rgba(22, 35, 59, 0.2);
  border-right: 1.5px solid rgba(22, 35, 59, 0.2);
  transform: rotate(45deg);
}
.lf-group-head {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 16px;
}
.lf-no {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 16px;
  padding: 0 7px;
  box-sizing: border-box;
  border-radius: 999px;
  background: rgba(124, 107, 176, 0.12);
  color: #7c6bb0;
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.04em;
}
.lf-group.active .lf-no {
  background: linear-gradient(135deg, #8a6bff, #6d4aff);
  color: #fff;
  box-shadow: 0 4px 10px rgba(109, 74, 255, 0.24);
}
.lf-page {
  font-size: 9.5px;
  color: var(--sto-text-faint);
  letter-spacing: 0.04em;
}
.lf-nodes {
  display: flex;
  align-items: stretch;
  gap: 8px;
}
.lf-node {
  display: flex;
  flex-direction: column;
  gap: 6px;
  height: 112px;
  box-sizing: border-box;
  padding: 10px 11px;
  border: 1.5px solid rgba(22, 35, 59, 0.14);
  border-radius: 12px;
  background: #fff;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  text-align: left;
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.22s cubic-bezier(0.22, 1, 0.36, 1),
    border-color 0.22s ease, box-shadow 0.22s ease, background 0.22s ease;
}
.lf-node.is-spotlight {
  width: 104px;
  flex: none;
}
.lf-node.is-speech {
  width: 300px;
  flex: none;
}
.lf-node:hover {
  transform: translateY(-2px);
  border-color: rgba(109, 74, 255, 0.5);
  box-shadow: 0 10px 22px rgba(22, 35, 59, 0.08);
}
.lf-node:focus-visible {
  outline: none;
  border-color: rgba(109, 74, 255, 0.72);
  box-shadow: 0 0 0 3px rgba(124, 92, 255, 0.16);
}
.lf-group.active .lf-node {
  border-color: rgba(109, 74, 255, 0.62);
  background: linear-gradient(180deg, #fbfaff, #fff);
  box-shadow: 0 10px 24px rgba(109, 74, 255, 0.12);
}
.lf-node-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
}
.lf-node-head svg {
  width: 13px;
  height: 13px;
  flex: none;
}
.lf-node.is-spotlight .lf-node-head {
  color: var(--sto-primary);
}
.lf-node.is-speech .lf-node-head {
  color: #4b8f7d;
}
.lf-node-label {
  font-size: 10.5px;
  font-weight: 600;
  color: var(--sto-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.lf-voice.voice-none {
  color: #b58a2e;
}
.lf-voice.voice-ready {
  color: #0e9b78;
}
.lf-voice.voice-generating {
  color: #7c6bb0;
}
.lf-voice.voice-failed {
  color: #c05a5a;
}
.lf-play {
  flex: none;
  margin-left: auto;
  display: grid;
  place-items: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: rgba(22, 35, 59, 0.04);
  color: var(--sto-text-faint);
  opacity: 0.55;
}
.lf-play svg {
  width: 12px;
  height: 12px;
}
.lf-target {
  display: -webkit-box;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 11px;
  line-height: 1.55;
  color: var(--sto-text-muted);
  word-break: break-word;
}
.lf-speech {
  flex: 1;
  display: -webkit-box;
  line-clamp: 3;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 12px;
  line-height: 1.58;
  color: var(--sto-text-dark);
  word-break: break-word;
}
.lf-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
  padding: 12px;
  border: 1px dashed rgba(22, 35, 59, 0.14);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.55);
  text-align: center;
}
.lf-empty-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  margin-bottom: 2px;
  border-radius: 11px;
  background: rgba(124, 107, 176, 0.1);
  color: var(--sto-primary);
}
.lf-empty-icon svg {
  width: 19px;
  height: 19px;
}
.lf-empty-title {
  margin: 0;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--sto-text-secondary);
}
.lf-empty-sub {
  margin: 0;
  font-size: 11px;
  color: var(--sto-text-faint);
}
.lf-skeleton {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: flex-start;
  gap: 26px;
  overflow: hidden;
}
.lf-skeleton-group {
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.lf-skeleton-no,
.lf-skeleton-card {
  display: block;
  background: linear-gradient(100deg, #eef1f8 20%, #f9fafd 40%, #eef1f8 60%);
  background-size: 200% 100%;
  animation: lf-shimmer 1.4s linear infinite;
  border-radius: 8px;
}
.lf-skeleton-no {
  width: 28px;
  height: 14px;
  border-radius: 6px;
}
.lf-skeleton-nodes {
  display: flex;
  gap: 8px;
}
.lf-skeleton-card {
  height: 108px;
  border-radius: 12px;
}
.lf-skeleton-card.narrow {
  width: 104px;
}
.lf-skeleton-card.wide {
  width: 300px;
}
@keyframes lf-shimmer {
  from {
    background-position: 120% 0;
  }
  to {
    background-position: -80% 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .lf-node {
    transition: none;
  }
  .lf-node:hover {
    transform: none;
  }
  .lf-skeleton-no,
  .lf-skeleton-card {
    animation: none;
  }
}

html[data-theme='dark'] .lecture-flow:not(.is-embedded) {
  background: rgba(20, 29, 48, 0.92);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .lf-node {
  background: rgba(255, 255, 255, 0.04);
  border-color: rgba(255, 255, 255, 0.16);
  color: var(--sto-text);
}
html[data-theme='dark'] .lf-group.active .lf-node {
  background: linear-gradient(180deg, rgba(124, 92, 255, 0.2), rgba(255, 255, 255, 0.04));
  border-color: rgba(160, 140, 255, 0.72);
}
html[data-theme='dark'] .lf-node:hover {
  border-color: rgba(160, 140, 255, 0.6);
}
html[data-theme='dark'] .lf-no {
  background: rgba(255, 255, 255, 0.08);
  color: #b9a5ff;
}
html[data-theme='dark'] .lf-group.active .lf-no {
  background: linear-gradient(135deg, #8a6bff, #6d4aff);
  color: #fff;
}
html[data-theme='dark'] .lf-speech {
  color: var(--sto-text);
}
html[data-theme='dark'] .lf-target {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .lf-empty {
  border-color: rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.03);
}
html[data-theme='dark'] .lf-skeleton-no,
html[data-theme='dark'] .lf-skeleton-card {
  background: linear-gradient(100deg, #16213a 20%, #1e2b47 40%, #16213a 60%);
  background-size: 200% 100%;
}
html[data-theme='dark'] .lf-play {
  background: rgba(255, 255, 255, 0.08);
}
</style>
