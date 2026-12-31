<template>
  <div class="search-results-view">
    <!-- 检索中：骨架屏 + 旋转搜索图标，避免长时间空白等待 -->
    <div v-if="searching" class="search-skeleton" aria-live="polite">
      <div class="skeleton-head">
        <svg class="search-spinner" viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" stroke-dasharray="22 14" stroke-linecap="round" />
          <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
        </svg>
        <span>{{ $t('home.searching', { keyword: submittedKeyword }) }}</span>
      </div>
      <div class="skeleton-grid">
        <div v-for="i in 8" :key="i" class="skeleton-card">
          <div class="skeleton-cover"></div>
          <div class="skeleton-line"></div>
        </div>
      </div>
    </div>

    <template v-else>
      <div class="search-result-head">
        <h2 class="section-title">{{ $t('home.searchResultTitle', { keyword: submittedKeyword }) }}</h2>
        <span>{{ $t('home.totalCourses', { n: total }) }}</span>
      </div>
      <div v-if="results.length" :key="'search-' + searchToken" class="search-result-grid">
        <HomeCourseCard
          v-for="c in results"
          :key="c.id"
          :course="c"
          :cover="covers[c.id]"
          variant="search"
          @open="emit('open', $event)"
        />
      </div>
      <el-empty v-else :description="$t('home.noResult')" />
    </template>
  </div>
</template>

<script setup>
import HomeCourseCard from '@/components/home/HomeCourseCard.vue'

defineProps({
  searching: { type: Boolean, default: false },
  submittedKeyword: { type: String, default: '' },
  results: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  covers: { type: Object, default: () => ({}) },
  searchToken: { type: Number, default: 0 }
})

const emit = defineEmits(['open'])
</script>

<style scoped>
/* 区块标题：与搜索标题共用同一套优雅字体 */
.section-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: var(--sto-text-secondary);
}
/* 搜索后的课程网格，与「我的课程」卡片布局一致 */
.search-results-view {
  position: relative;
  min-height: 180px;
}
/* 检索中的骨架屏：让长耗时搜索有明确的等待反馈 */
.search-skeleton {
  position: relative;
}
.skeleton-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 24px;
  font-family: var(--sto-font);
  font-size: 13px;
  color: var(--sto-text-muted);
}
.search-spinner {
  flex: none;
  width: 16px;
  height: 16px;
  color: var(--sto-primary);
  animation: skeleton-spin 0.9s linear infinite;
}
.skeleton-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 30px 24px;
}
.skeleton-card {
  min-width: 0;
}
.skeleton-cover {
  aspect-ratio: 16 / 9;
  border-radius: 12px;
  background: linear-gradient(
    100deg,
    rgba(255, 255, 255, 0.42) 28%,
    rgba(255, 255, 255, 0.92) 46%,
    rgba(255, 255, 255, 0.42) 64%
  );
  background-size: 220% 100%;
  animation: skeleton-shimmer 1.4s ease-in-out infinite;
}
.skeleton-line {
  width: 68%;
  height: 12px;
  margin-top: 12px;
  border-radius: var(--sto-radius-pill);
  background: linear-gradient(
    100deg,
    rgba(255, 255, 255, 0.42) 28%,
    rgba(255, 255, 255, 0.92) 46%,
    rgba(255, 255, 255, 0.42) 64%
  );
  background-size: 220% 100%;
  animation: skeleton-shimmer 1.4s ease-in-out infinite;
}
.skeleton-card:nth-child(2n) .skeleton-cover,
.skeleton-card:nth-child(2n) .skeleton-line {
  animation-delay: 0.16s;
}
@keyframes skeleton-shimmer {
  0% {
    background-position: 130% 0;
  }
  100% {
    background-position: -50% 0;
  }
}
@keyframes skeleton-spin {
  to {
    transform: rotate(360deg);
  }
}
.search-result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}
.search-result-head span {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--sto-text-muted);
}
.search-result-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 30px 24px;
}
/* 搜索结果入场 */
.recommend:not(.is-revealed) .search-result-head,
.recommend:not(.is-revealed) .search-result-grid {
  opacity: 0;
}
@keyframes rise-in {
  from {
    opacity: 0;
    transform: translateY(26px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.recommend.is-revealed .search-result-head {
  animation: rise-in 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.recommend.is-revealed .search-result-grid .mini-card {
  animation: rise-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.search-result-grid .mini-card:nth-child(1) { animation-delay: 0.12s; }
.search-result-grid .mini-card:nth-child(2) { animation-delay: 0.19s; }
.search-result-grid .mini-card:nth-child(3) { animation-delay: 0.26s; }
.search-result-grid .mini-card:nth-child(4) { animation-delay: 0.33s; }
.search-result-grid .mini-card:nth-child(5) { animation-delay: 0.4s; }
.search-result-grid .mini-card:nth-child(6) { animation-delay: 0.47s; }
.search-result-grid .mini-card:nth-child(7) { animation-delay: 0.54s; }
.search-result-grid .mini-card:nth-child(8) { animation-delay: 0.61s; }
@media (max-width: 960px) {
  .search-result-grid,
  .skeleton-grid {
    grid-template-columns: 1fr 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .search-spinner,
  .skeleton-cover,
  .skeleton-line,
  .search-result-head,
  .search-result-grid .mini-card {
    animation: none !important;
  }
}
</style>
