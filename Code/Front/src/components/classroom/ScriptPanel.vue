<template>
  <div class="script-panel">
    <header class="script-head">
      <strong>{{ modelValue === 'edit' ? $t('classroom.editCourseware') : $t('classroom.scriptTitle') }}</strong>
      <span>{{ modelValue === 'edit' ? $t('classroom.editCoursewareSub') : $t('classroom.scriptSub') }}</span>
      <div class="script-switch" role="tablist" :aria-label="$t('classroom.scriptSwitchAria')">
        <span class="ss-thumb" :class="{ right: modelValue === 'script' }"></span>
        <button
          type="button"
          role="tab"
          :aria-selected="modelValue === 'edit'"
          :class="{ on: modelValue === 'edit' }"
          :title="$t('classroom.editCourseware')"
          :aria-label="$t('classroom.editCourseware')"
          @click="emit('update:modelValue', 'edit')"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M4 20h4L18.5 9.5a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
          </svg>
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="modelValue === 'script'"
          :class="{ on: modelValue === 'script' }"
          :title="$t('classroom.scriptTitle')"
          :aria-label="$t('classroom.scriptTitle')"
          @click="emit('update:modelValue', 'script')"
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M4 6a2 2 0 0 1 2-2h9.5v16H6a2 2 0 0 1-2-2V6Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
            <path d="M8 8.5h4.5M8 12h4.5M8 15.5h2.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
          </svg>
        </button>
      </div>
    </header>
    <div class="script-track">
      <Transition :name="'script-' + scriptDir">
        <div v-if="modelValue === 'edit'" ref="viewRef" key="edit-view" class="script-view" @wheel="onScriptWheel">
          <template v-if="preparing">
            <div v-for="n in 3" :key="'sk' + n" class="script-card script-skeleton">
              <span class="sk-line sk-idx"></span>
              <span class="sk-line sk-title"></span>
              <span class="sk-line sk-text"></span>
            </div>
          </template>
          <div v-else-if="!cards.length" class="script-empty">
            <span class="se-icon" aria-hidden="true">
              <svg viewBox="0 0 24 24">
                <rect x="3" y="4" width="18" height="13" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.5" />
                <path d="M7 9h6M7 12.5h9" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                <path d="M9 20h6" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
              </svg>
            </span>
            <p class="se-title">{{ $t('classroom.scriptEmptyTitle') }}</p>
            <p class="se-sub">{{ $t('classroom.scriptEmptySub') }}</p>
          </div>
          <template v-else>
            <button
              v-for="card in cards"
              :key="card.page"
              class="script-card"
              :class="{ active: card.page === pageNo }"
              type="button"
              @click="emit('go-page', card.page)"
            >
              <span class="script-idx">{{ String(card.page).padStart(2, '0') }}</span>
              <span class="script-title">{{ card.title }}</span>
              <span v-if="card.text" class="script-text">{{ card.text }}</span>
              <span class="script-actions">
                <span class="sa-btn" role="button" :title="$t('classroom.editPage')" :aria-label="$t('classroom.editPage')" @click.stop="emit('edit-page', card.page)">
                  <svg viewBox="0 0 16 16" aria-hidden="true">
                    <path d="M11.2 2.4l2.4 2.4L6 12.4 3.4 13l.6-2.6 7.2-7.2z" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linejoin="round" />
                  </svg>
                </span>
                <span class="sa-btn add" role="button" :title="$t('classroom.addPage')" :aria-label="$t('classroom.addPage')" @click.stop="emit('add-page', card.page)">
                  <svg viewBox="0 0 16 16" aria-hidden="true">
                    <path d="M3.4 2.8h6l3.2 3.2v7.2H3.4z" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linejoin="round" />
                    <path d="M8 7.2v4M6 9.2h4" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
                  </svg>
                </span>
                <span class="sa-btn del" role="button" :title="$t('classroom.deletePage')" :aria-label="$t('classroom.deletePage')" @click.stop="emit('delete-page', card.page)">
                  <svg viewBox="0 0 16 16" aria-hidden="true">
                    <path d="M3.4 4.8h9.2M6.4 4.8V3.2h3.2v1.6M4.9 4.8l.6 8h5l.6-8" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" />
                  </svg>
                </span>
              </span>
            </button>
          </template>
        </div>
        <!-- 讲课流程：按讲解段展示聚光与讲稿节点，点击节点跳页 -->
        <LectureFlow
          v-else
          key="script-view"
          embedded
          :beats="beats"
          :active-beat-id="activeBeatId"
          :loading="lectureLoading"
          :opening-text="openingText"
          @select-beat="emit('select-beat', $event)"
        />
      </Transition>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import LectureFlow from '@/components/classroom/LectureFlow.vue'

const props = defineProps({
  // edit：编辑课件；script：课件讲稿
  modelValue: { type: String, default: 'edit' },
  cards: { type: Array, default: () => [] },
  beats: { type: Array, default: () => [] },
  activeBeatId: { type: String, default: '' },
  lectureLoading: { type: Boolean, default: false },
  openingText: { type: String, default: '' },
  pageNo: { type: Number, default: 1 },
  preparing: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue', 'go-page', 'edit-page', 'add-page', 'delete-page', 'select-beat'])

// 滑块往右切到讲稿 = next，往左回编辑课件 = prev；两个视图据此对向滑动
const scriptDir = computed(() => (props.modelValue === 'script' ? 'next' : 'prev'))

const viewRef = ref(null)

// 当前页卡片如果不在可视区域内，横向滚动到中间，保证上面 PPT 翻到第 12 页时下面也能看到对应卡片
function scrollActiveIntoView(behavior = 'smooth') {
  const scroller = viewRef.value
  if (!scroller) return
  const active = scroller.querySelector('.script-card.active')
  if (!active) return
  const scrollerRect = scroller.getBoundingClientRect()
  const activeRect = active.getBoundingClientRect()
  const padding = 8
  const activeLeft = scroller.scrollLeft + activeRect.left - scrollerRect.left
  const activeRight = activeLeft + activeRect.width
  const viewLeft = scroller.scrollLeft
  const viewRight = viewLeft + scroller.clientWidth
  if (activeLeft >= viewLeft + padding && activeRight <= viewRight - padding) {
    return
  }
  const target = activeLeft - (scroller.clientWidth - activeRect.width) / 2
  const max = Math.max(0, scroller.scrollWidth - scroller.clientWidth)
  const reduce = typeof window !== 'undefined' && window.matchMedia
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  scroller.scrollTo({
    left: Math.min(max, Math.max(0, target)),
    behavior: reduce || behavior === 'auto' ? 'auto' : behavior
  })
}

watch(
  () => [props.pageNo, props.cards, props.modelValue],
  async () => {
    if (props.modelValue !== 'edit') return
    await nextTick()
    scrollActiveIntoView()
  }
)

onMounted(async () => {
  await nextTick()
  scrollActiveIntoView('auto')
})

// 讲稿卡片横向排列：鼠标在卡片区滚轮时转成横向滚动
function onScriptWheel(e) {
  const el = e.currentTarget
  if (!el || el.scrollWidth <= el.clientWidth) return
  const delta = e.deltaY || e.deltaX
  if (!delta) return
  e.preventDefault()
  el.scrollLeft += delta
}
</script>

<style scoped>
.script-panel {
  flex: none;
  height: 208px;
  display: flex;
  flex-direction: column;
  padding: 14px 16px 12px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
}
.script-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
}
.script-head strong {
  font-family: var(--sto-font-display);
  font-size: 13px;
  font-weight: 600;
}
.script-head > span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
/* 编辑课件 / 课件讲稿 切换开关：贴在卡片右上角 */
.script-switch {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  width: 58px;
  flex: none;
  margin-left: auto;
  padding: 2px;
  border-radius: 999px;
  background: rgba(240, 238, 250, 0.9);
  border: 1px solid rgba(109, 74, 255, 0.12);
  isolation: isolate;
}
.ss-thumb {
  position: absolute;
  z-index: 0;
  top: 2px;
  bottom: 2px;
  left: 2px;
  width: calc(50% - 2px);
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  box-shadow: 0 4px 10px rgba(109, 74, 255, 0.3);
  transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
}
.ss-thumb.right {
  transform: translateX(100%);
}
.script-switch button {
  position: relative;
  z-index: 1;
  display: grid;
  place-items: center;
  padding: 4px 0;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--sto-text-secondary);
  cursor: pointer;
  transition: color 0.22s ease;
}
.script-switch button svg {
  width: 13px;
  height: 13px;
}
.script-switch button.on {
  color: #fff;
}
.script-track {
  flex: 1;
  min-height: 0;
  position: relative;
  /* 切换时裁掉滑出的视图；横向滚动交给内部 .script-view */
  overflow: hidden;
}
.script-view {
  position: absolute;
  inset: 0;
  display: flex;
  gap: 12px;
  overflow-x: auto;
  /* 上下留出余量：卡片 hover 上浮 + 外圈光晕时顶部边线不会被滚动容器裁掉 */
  padding: 8px 2px 10px;
}
.script-view::-webkit-scrollbar {
  height: 5px;
}
.script-view::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}

/* ===== 编辑课件 ↔ 课件讲稿：两个视图一左一右对向滑动，跟随滑块方向 ===== */
.script-next-enter-active,
.script-next-leave-active,
.script-prev-enter-active,
.script-prev-leave-active {
  transition: opacity 0.45s cubic-bezier(0.4, 0, 0.2, 1),
    transform 0.45s cubic-bezier(0.4, 0, 0.2, 1);
}
/* 切到讲稿：新视图从右侧进来（往左移），旧视图往左退出 */
.script-next-enter-from {
  opacity: 0;
  transform: translateX(56px);
}
.script-next-leave-to {
  opacity: 0;
  transform: translateX(-56px);
}
/* 回到编辑课件：新视图从左侧进来（往右移），旧视图往右退出 */
.script-prev-enter-from {
  opacity: 0;
  transform: translateX(-56px);
}
.script-prev-leave-to {
  opacity: 0;
  transform: translateX(56px);
}
/* 还没生成课件：讲稿栏展示空状态，不再显示通用讲稿卡片 */
.script-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 16px;
  border: 1px dashed rgba(22, 35, 59, 0.14);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.55);
  text-align: center;
}
.se-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  margin-bottom: 2px;
  border-radius: 12px;
  background: rgba(124, 107, 176, 0.1);
  color: var(--sto-primary);
}
.se-icon svg {
  width: 20px;
  height: 20px;
}
.se-title {
  margin: 0;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--sto-text-secondary);
}
.se-sub {
  margin: 0;
  font-size: 11px;
  color: var(--sto-text-faint);
}
.script-card {
  flex: none;
  width: 208px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 12px 14px;
  border: 1.5px solid rgba(22, 35, 59, 0.16);
  border-radius: 14px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: transform 0.24s cubic-bezier(0.22, 1, 0.36, 1),
    border-color 0.24s ease, box-shadow 0.24s ease, background 0.24s ease;
}
.script-card:hover {
  transform: translateY(-3px);
  border-color: rgba(109, 74, 255, 0.55);
  box-shadow: 0 14px 28px rgba(22, 35, 59, 0.1), 0 0 0 3px rgba(124, 92, 255, 0.09);
}
.script-card:focus-visible {
  outline: none;
  border-color: rgba(109, 74, 255, 0.7);
  box-shadow: 0 0 0 3px rgba(124, 92, 255, 0.16);
}
.script-card.active {
  border-color: rgba(109, 74, 255, 0.72);
  box-shadow: 0 14px 30px rgba(109, 74, 255, 0.16), inset 0 0 0 1px rgba(124, 92, 255, 0.18);
  background: linear-gradient(180deg, #faf8ff, #fff);
}
.script-idx {
  font-size: 10px;
  color: #9aa6bb;
  letter-spacing: 0.08em;
}
.script-card.active .script-idx {
  color: var(--sto-primary);
}
.script-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--sto-text-dark);
}
.script-text {
  font-size: 10.5px;
  line-height: 1.6;
  color: var(--sto-text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
/* 三等分操作区：编辑 / 新增 / 删除，正好撑满卡片内容宽度；聚焦时才浮出，无外框 */
.script-actions {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 6px;
  width: 100%;
  box-sizing: border-box;
  margin-top: auto;
  padding-top: 6px;
  opacity: 0;
  transform: translateY(3px);
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.script-card:hover .script-actions,
.script-card:focus-visible .script-actions {
  opacity: 1;
  transform: translateY(0);
}
.sa-btn {
  position: relative;
  display: grid;
  place-items: center;
  width: 100%;
  height: 32px;
  border: none;
  border-radius: 10px;
  background: rgba(124, 92, 255, 0.12);
  color: #6b5bd2;
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.18s cubic-bezier(0.22, 1, 0.36, 1),
    box-shadow 0.18s ease, background 0.18s ease, color 0.18s ease;
}
/* 悬停时的一道扫光，让「点哪个按钮」更明确 */
.sa-btn::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(100deg, transparent 32%, rgba(255, 255, 255, 0.6) 50%, transparent 68%);
  transform: translateX(-120%);
  transition: transform 0.55s ease;
}
.sa-btn:hover::after {
  transform: translateX(120%);
}
.sa-btn svg {
  width: 16px;
  height: 16px;
  transition: transform 0.24s cubic-bezier(0.22, 1, 0.36, 1);
}
.sa-btn:hover {
  transform: translateY(-2px);
  background: rgba(124, 92, 255, 0.24);
  box-shadow: 0 6px 14px rgba(124, 92, 255, 0.2);
}
.sa-btn:hover svg {
  transform: scale(1.14) rotate(-6deg);
}
.sa-btn:active {
  transform: translateY(0) scale(0.94);
}
.sa-btn.add {
  background: rgba(16, 168, 132, 0.12);
  color: #0e9b78;
}
.sa-btn.add:hover {
  background: rgba(16, 168, 132, 0.24);
  box-shadow: 0 6px 14px rgba(16, 168, 132, 0.2);
}
.sa-btn.add:hover svg {
  transform: scale(1.14) rotate(90deg);
}
.sa-btn.del {
  background: rgba(226, 87, 87, 0.1);
  color: #c05a5a;
}
.sa-btn.del:hover {
  background: rgba(255, 92, 92, 0.2);
  color: #d64545;
  box-shadow: 0 6px 14px rgba(226, 87, 87, 0.18);
}
.script-skeleton {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  pointer-events: none;
}
.sk-line {
  display: block;
  background: linear-gradient(100deg, #eef1f8 20%, #f9fafd 40%, #eef1f8 60%);
  background-size: 200% 100%;
  animation: shimmer 1.4s linear infinite;
  border-radius: 8px;
}
.script-skeleton .sk-idx {
  width: 28px;
  height: 13px;
  border-radius: 6px;
}
.script-skeleton .sk-title {
  width: 64%;
  height: 13px;
}
.script-skeleton .sk-text {
  width: 88%;
  height: 11px;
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
@keyframes shimmer {
  from {
    background-position: 120% 0;
  }
  to {
    background-position: -80% 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .script-panel {
    animation: none;
  }
  .script-next-enter-active,
  .script-next-leave-active,
  .script-prev-enter-active,
  .script-prev-leave-active {
    transition: none;
  }
  .script-card,
  .script-actions,
  .sa-btn,
  .sa-btn svg,
  .sa-btn::after {
    transition: none;
  }
  .script-card:hover,
  .sa-btn:hover,
  .sa-btn:active {
    transform: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .script-panel {
  background: rgba(20, 29, 48, 0.92);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .script-card {
  background: rgba(255, 255, 255, 0.04);
  border-color: rgba(255, 255, 255, 0.17);
}
html[data-theme='dark'] .script-card:hover {
  border-color: rgba(160, 140, 255, 0.6);
}
html[data-theme='dark'] .script-card.active {
  border-color: rgba(160, 140, 255, 0.75);
}
html[data-theme='dark'] .script-empty {
  border-color: rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.03);
}
html[data-theme='dark'] .script-switch {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .script-card.active {
  background: linear-gradient(180deg, rgba(124, 92, 255, 0.2), rgba(255, 255, 255, 0.04));
}
html[data-theme='dark'] .script-idx {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .script-track::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.18);
}
html[data-theme='dark'] .sk-line {
  background: linear-gradient(100deg, #16213a 20%, #1e2b47 40%, #16213a 60%);
  background-size: 200% 100%;
}
html[data-theme='dark'] .sa-btn {
  background: rgba(160, 140, 255, 0.14);
  color: #b9a5ff;
}
html[data-theme='dark'] .sa-btn.add {
  background: rgba(52, 211, 173, 0.13);
  color: #5fd4b2;
}
html[data-theme='dark'] .sa-btn.del {
  background: rgba(248, 113, 113, 0.12);
  color: #f09696;
}
</style>
