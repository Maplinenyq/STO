<template>
  <article
    class="mini-card"
    :class="{ 'search-result-card': variant === 'search' }"
    @click="emit('open', course)"
  >
    <div class="mini-cover">
      <img v-if="cover" :src="cover" :alt="coursewareTitle(course, { bracket: false, withSubtitle: false })" />
      <span class="view-badge" :title="$t('common.views', { n: course.viewCount || 0 })">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
          <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
        </svg>
        {{ course.viewCount || 0 }}
      </span>
      <span class="page-chip">{{ $t('common.pages', { n: course.slideCount }) }}</span>
    </div>
    <div v-if="variant === 'search'" class="search-result-footer">
      <h3 class="mini-title">{{ coursewareTitle(course) }}</h3>
    </div>
    <h3 v-else class="mini-title">{{ coursewareTitle(course) }}</h3>
  </article>
</template>

<script setup>
import { coursewareTitle } from '@/utils/courseware'

defineProps({
  course: { type: Object, required: true },
  cover: { type: String, default: '' },
  // search：标题收进卡片底部（搜索结果）；默认标题在封面下方
  variant: { type: String, default: 'grid' }
})

const emit = defineEmits(['open'])
</script>

<style scoped>
/* 卡片左上角浏览次数 */
.view-badge {
  position: absolute;
  bottom: 8px;
  right: 8px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 6px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.5);
  color: #fff;
  font-size: 10px;
  line-height: 1.4;
  backdrop-filter: blur(4px);
}
.view-badge svg {
  width: 11px;
  height: 11px;
}
.page-chip {
  display: none;
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 3px 9px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.55);
  color: #fff;
  font-size: 11px;
  font-family: var(--sto-font);
  backdrop-filter: blur(4px);
}
.mini-card {
  cursor: pointer;
  min-width: 0;
}
.mini-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  border-radius: 12px;
  overflow: hidden;
  background: var(--sto-card);
  box-shadow: var(--sto-shadow-card);
}
.mini-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.4s ease;
}
.mini-card:hover .mini-cover img {
  transform: scale(1.05);
}
.mini-title {
  margin: 10px 2px 0;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.5;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.search-result-card {
  cursor: pointer;
}
.search-result-footer {
  display: flex;
  align-items: center;
  gap: 8px;
}
.search-result-footer .mini-title {
  flex: 1;
  min-width: 0;
}
</style>
