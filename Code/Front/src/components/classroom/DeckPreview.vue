<template>
  <div class="slide-panel">
    <div class="slide-stage" :class="{ loading, empty: !url }">
      <Transition name="slide-fade" mode="out-in">
        <div v-if="preparing || editingPage === pageNo || deletingPage === pageNo || insertingPage === pageNo" key="deck-skeleton" class="deck-skeleton">
          <span class="deck-line w1"></span>
          <span class="deck-line w2"></span>
          <div class="deck-row">
            <span class="deck-card"></span>
            <span class="deck-card"></span>
          </div>
          <p class="deck-hint"><i class="deck-dot"></i>{{ editingPage === pageNo ? $t('classroom.pageUpdating') : (deletingPage === pageNo ? $t('classroom.pageDeleting') : (insertingPage === pageNo ? $t('classroom.pageInserting') : $t('classroom.deckGenerating'))) }}<span class="deck-timer">{{ $t('classroom.elapsedSeconds', { s: elapsed }) }}</span></p>
        </div>
        <div v-else-if="url" :key="pageNo" class="slide-frame">
          <img class="slide-img" :src="url" :alt="$t('classroom.slideAlt', { n: pageNo })" />
        </div>
        <div v-else-if="loading" key="skeleton" class="slide-holder">
          <div class="slide-skeleton"></div>
        </div>
        <div v-else key="empty" class="slide-holder">
          <div class="slide-empty">
            <span class="empty-icon">
              <svg viewBox="0 0 48 48" aria-hidden="true">
                <rect x="7" y="10" width="34" height="23" rx="4" fill="none" stroke="currentColor" stroke-width="2.2" />
                <path d="M24 33v6M18 39h12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" />
                <path d="M20.5 17.5v7.5l6.5-3.75-6.5-3.75Z" fill="currentColor" />
              </svg>
            </span>
            <p class="empty-title">{{ isSearchMode ? $t('classroom.searchSlideTitle') : $t('classroom.slidePreparing') }}</p>
            <p class="empty-hint">{{ isSearchMode ? $t('classroom.searchSlideHint') : $t('classroom.slidePreparingHint') }}</p>
          </div>
        </div>
      </Transition>

      <!-- 左右翻页按钮，占用两侧留白，不遮挡课件 -->
      <button v-if="total" class="slide-arrow prev" type="button" :disabled="pageNo <= 1" :title="$t('pager.prev')" @click="emit('prev')">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M14 6l-6 6 6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </button>
      <button v-if="total" class="slide-arrow next" type="button" :disabled="pageNo >= (total || 1)" :title="$t('pager.next')" @click="emit('next')">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M10 6l6 6-6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </button>

      <div class="progress-line">
        <span :style="{ width: progress + '%' }"></span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  url: { type: String, default: '' },
  total: { type: Number, default: 0 },
  pageNo: { type: Number, default: 1 },
  // 整份课件正在生成
  preparing: { type: Boolean, default: false },
  editingPage: { type: Number, default: 0 },
  deletingPage: { type: Number, default: 0 },
  // 正在新增的那一页（当前页之后），单独显示生成过场
  insertingPage: { type: Number, default: 0 },
  elapsed: { type: Number, default: 0 },
  loading: { type: Boolean, default: false },
  isSearchMode: { type: Boolean, default: false }
})
const emit = defineEmits(['prev', 'next'])

const progress = computed(() => {
  if (!props.total) return 0
  return Math.round((props.pageNo / props.total) * 100)
})
</script>

<style scoped>
.slide-panel {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 8px 10px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
  animation: panel-in 0.45s cubic-bezier(0.4, 0, 0.2, 1) both;
}
.slide-stage {
  position: relative;
  flex: 1;
  min-height: 0;
  display: grid;
  place-items: center;
  /* 课件铺满可用区域，翻页按钮浮在两侧 */
  padding: 0;
  border-radius: 14px;
  background: #fff;
  overflow: hidden;
}
/* 尚无课件时的占位：浅紫光晕 + 点阵，不再是一整块纯白 */
.slide-stage.empty {
  padding: 0;
  background:
    radial-gradient(circle at 50% 42%, rgba(124, 92, 255, 0.09), transparent 58%),
    radial-gradient(circle at 1px 1px, rgba(109, 74, 255, 0.07) 1px, transparent 0) 0 0 / 18px 18px,
    #fcfbff;
}
/* 画框铺满课件区，图片竖向填满、横向按比例留白，永不裁切 */
.slide-frame {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  overflow: hidden;
}
.slide-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
}
.slide-holder {
  position: relative;
  z-index: 1;
  display: grid;
  place-items: center;
  width: 100%;
  height: 100%;
  color: var(--sto-text-secondary);
  font-size: 12px;
}
.slide-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
  text-align: center;
}
.empty-icon {
  display: grid;
  place-items: center;
  width: 58px;
  height: 58px;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(124, 92, 255, 0.16), rgba(56, 189, 248, 0.12));
  box-shadow: inset 0 0 0 1px rgba(124, 92, 255, 0.14);
  color: #7c5cff;
}
.empty-icon svg {
  width: 28px;
  height: 28px;
}
.empty-title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--sto-text);
}
.empty-hint {
  margin: 0;
  font-size: 11.5px;
  color: var(--sto-text-faint);
}
.slide-skeleton {
  width: 78%;
  aspect-ratio: 16 / 9;
  border-radius: 10px;
  background: linear-gradient(100deg, #eef1f8 20%, #f9fafd 40%, #eef1f8 60%);
  background-size: 200% 100%;
  animation: shimmer 1.4s linear infinite;
}
/* 生成课件时的过场动画：标题 + 双卡片骨架，配合流光与呼吸点 */
.deck-skeleton {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
  height: 100%;
  padding: 30px 26px;
  box-sizing: border-box;
}
.deck-line,
.deck-card {
  display: block;
  background: linear-gradient(100deg, #eef1f8 20%, #f9fafd 40%, #eef1f8 60%);
  background-size: 200% 100%;
  animation: shimmer 1.4s linear infinite;
  border-radius: 8px;
}
.deck-line.w1 {
  width: 46%;
  height: 20px;
}
.deck-line.w2 {
  width: 30%;
  height: 12px;
}
.deck-row {
  display: flex;
  gap: 12px;
  flex: 1;
  min-height: 0;
}
.deck-card {
  flex: 1;
  border-radius: 12px;
}
.deck-hint {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 0;
  font-size: 11.5px;
  color: var(--sto-text-faint);
}
.deck-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #7c5cff;
  animation: deck-pulse 1s ease-in-out infinite;
}
.deck-timer {
  margin-left: 4px;
  font-variant-numeric: tabular-nums;
}
@keyframes deck-pulse {
  0%, 100% { opacity: 0.35; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1.15); }
}
.slide-arrow {
  position: absolute;
  z-index: 3;
  top: 50%;
  transform: translateY(-50%);
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: var(--sto-text-secondary);
  cursor: pointer;
  box-shadow: 0 8px 20px rgba(22, 35, 59, 0.1);
  backdrop-filter: blur(8px);
  transition: all 0.2s ease;
}
.slide-arrow.prev {
  left: 9px;
}
.slide-arrow.next {
  right: 9px;
}
.slide-arrow svg {
  width: 18px;
  height: 18px;
}
.slide-arrow:hover:not(:disabled) {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
  box-shadow: 0 10px 24px rgba(109, 74, 255, 0.3);
}
.slide-arrow:disabled {
  opacity: 0.35;
  cursor: default;
}
.progress-line {
  position: absolute;
  z-index: 2;
  left: 0;
  right: 0;
  bottom: 0;
  height: 3px;
  background: rgba(109, 74, 255, 0.08);
}
.progress-line span {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #7c5cff, #a78bfa);
  transition: width 0.35s ease;
}

/* ===== 动效 ===== */
/* 与模式切换滑块一致：课件卡片左右滑动切换，不再用缩放淡入 */
.slide-fade-enter-active {
  transition: opacity 0.45s cubic-bezier(0.4, 0, 0.2, 1), transform 0.45s cubic-bezier(0.4, 0, 0.2, 1);
}
.slide-fade-leave-active {
  transition: opacity 0.3s cubic-bezier(0.4, 0, 0.2, 1), transform 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}
.slide-fade-enter-from {
  opacity: 0;
  transform: translateX(18px);
}
.slide-fade-leave-to {
  opacity: 0;
  transform: translateX(-18px);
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

@media (max-width: 1180px) {
  .slide-stage {
    padding: 0 42px;
  }
  .slide-arrow {
    width: 32px;
    height: 32px;
  }
  .slide-arrow.prev {
    left: 5px;
  }
  .slide-arrow.next {
    right: 5px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .slide-panel,
  .slide-skeleton {
    animation: none;
  }
  .slide-fade-enter-active,
  .slide-fade-leave-active {
    transition: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .slide-panel {
  background: rgba(20, 29, 48, 0.92);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .slide-stage {
  background: #0b1322;
}
html[data-theme='dark'] .slide-stage.empty {
  background:
    radial-gradient(circle at 50% 42%, rgba(124, 92, 255, 0.16), transparent 58%),
    radial-gradient(circle at 1px 1px, rgba(124, 92, 255, 0.12) 1px, transparent 0) 0 0 / 18px 18px,
    #0b1322;
}
html[data-theme='dark'] .progress-line {
  background: rgba(124, 92, 255, 0.18);
}
html[data-theme='dark'] .slide-arrow {
  background: rgba(22, 31, 52, 0.92);
  border-color: rgba(255, 255, 255, 0.1);
  color: var(--sto-text-secondary);
}
html[data-theme='dark'] .slide-skeleton {
  background: linear-gradient(100deg, #16213a 20%, #1e2b47 40%, #16213a 60%);
  background-size: 200% 100%;
}
html[data-theme='dark'] .deck-line,
html[data-theme='dark'] .deck-card {
  background: linear-gradient(100deg, #16213a 20%, #1e2b47 40%, #16213a 60%);
  background-size: 200% 100%;
}
</style>
