<template>
  <div class="recommend-head">
    <h2 class="section-title">{{ $t('home.forYou') }}</h2>
    <button class="refresh" type="button" :disabled="loading" @click="emit('refresh')">{{ $t('home.refresh') }}</button>
  </div>

  <div v-if="list.length" :key="'rec-' + token" class="discover-grid" v-loading="loading">
    <!-- 轮播 -->
    <div class="featured" @mouseenter="stopAuto" @mouseleave="startAuto">
      <button class="featured-cover" type="button" @click="emit('open', featured)">
        <img v-if="covers[featured.id]" :src="covers[featured.id]" :alt="coursewareTitle(featured, { bracket: false, withSubtitle: false })" />
        <span class="view-badge" :title="$t('common.views', { n: featured.viewCount || 0 })">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
            <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
          </svg>
          {{ featured.viewCount || 0 }}
        </span>
        <span class="page-chip">{{ $t('common.pages', { n: featured.slideCount }) }}</span>
      </button>
      <div class="featured-footer">
        <h3 class="featured-title">{{ coursewareTitle(featured) }}</h3>
        <div class="carousel-bar">
          <div class="dots">
            <button
              v-for="(c, i) in carouselList"
              :key="c.id"
              class="dot"
              :class="{ active: i === activeIndex }"
              type="button"
              :aria-label="$t('home.slideTo', { n: i + 1 })"
              @click="goSlide(i)"
            ></button>
          </div>
          <div class="arrows">
            <button class="arrow-btn" type="button" :aria-label="$t('home.prevCourse')" @click="goSlide(activeIndex - 1)">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m14 6-6 6 6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </button>
            <button class="arrow-btn" type="button" :aria-label="$t('home.nextCourse')" @click="goSlide(activeIndex + 1)">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m10 6 6 6-6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 随机小卡片 -->
    <div class="mini-cards">
      <HomeCourseCard
        v-for="c in miniList"
        :key="c.id"
        :course="c"
        :cover="covers[c.id]"
        @open="emit('open', $event)"
      />
    </div>
  </div>

  <div v-if="moreList.length" :key="'more-' + token" class="more-cards" v-loading="loading">
    <HomeCourseCard
      v-for="c in moreList"
      :key="c.id"
      :course="c"
      :cover="covers[c.id]"
      @open="emit('open', $event)"
    />
  </div>
  <el-empty v-if="!list.length && !loading" :description="$t('home.emptyCourseware')" />
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import HomeCourseCard from '@/components/home/HomeCourseCard.vue'
import { coursewareTitle } from '@/utils/courseware'

const props = defineProps({
  list: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  covers: { type: Object, default: () => ({}) },
  token: { type: Number, default: 0 },
  active: { type: Boolean, default: true }
})

const emit = defineEmits(['open', 'refresh'])

const activeIndex = ref(0)
let autoTimer = null

// 轮播与旁边卡片使用互不重叠的数据段，切换左侧时其他卡片保持不变
const carouselList = computed(() => props.list.slice(0, 4))
const featured = computed(() => carouselList.value[activeIndex.value] || null)
const miniList = computed(() => props.list.slice(4, 8))
const moreList = computed(() => props.list.slice(8, 12))

function goSlide(i) {
  const n = carouselList.value.length
  if (!n) return
  activeIndex.value = ((i % n) + n) % n
}

function startAuto() {
  stopAuto()
  if (props.active && !props.loading && carouselList.value.length > 1) {
    autoTimer = setInterval(() => goSlide(activeIndex.value + 1), 5000)
  }
}

function stopAuto() {
  if (autoTimer) {
    clearInterval(autoTimer)
    autoTimer = null
  }
}

// 换一批后回到第一张并重新自动轮播
watch(
  () => props.list,
  () => {
    activeIndex.value = 0
    startAuto()
  }
)

// 推荐区被收起或搜索替换时暂停轮播
watch(
  () => props.active,
  (on) => {
    if (on) startAuto()
    else stopAuto()
  }
)

// 刷新（换一批）加载期间暂停轮播，加载完成后再恢复
watch(
  () => props.loading,
  (loading) => {
    if (loading) stopAuto()
    else if (props.active) startAuto()
  }
)

onMounted(startAuto)
onBeforeUnmount(stopAuto)
</script>

<style scoped>
.recommend-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
}
/* 区块标题：与搜索标题共用同一套优雅字体 */
.section-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: var(--sto-text-secondary);
}
.refresh {
  border: none;
  background: transparent;
  color: var(--sto-primary);
  font-size: 12.5px;
  font-family: var(--sto-font);
  cursor: pointer;
}
.refresh:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 左轮播 + 右 2×2 小卡片 */
.discover-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
  align-items: start;
}
.featured-cover {
  display: block;
  width: 100%;
  padding: 0;
  border: none;
  cursor: pointer;
  position: relative;
  border-radius: 16px;
  overflow: hidden;
  aspect-ratio: 16 / 9;
  background: var(--sto-card);
  box-shadow: var(--sto-shadow-card);
}
.featured-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.5s ease;
}
.featured-cover:hover img {
  transform: scale(1.03);
}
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
.featured-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
  padding: 0 4px;
}
.featured-title {
  flex: 1;
  min-width: 0;
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.carousel-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}
.dots {
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 6px;
  height: 6px;
  padding: 0;
  border: none;
  border-radius: 999px;
  background: rgba(109, 74, 255, 0.2);
  cursor: pointer;
  transition: width 0.25s ease, background 0.25s ease;
}
.dot.active {
  width: 18px;
  background: var(--sto-primary);
}
.arrows {
  display: flex;
  gap: 8px;
}
.arrow-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  padding: 0;
  border: 1px solid rgba(22, 35, 59, 0.12);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.45);
  color: var(--sto-text-muted);
  cursor: pointer;
  transition: color 0.2s ease, border-color 0.2s ease, background 0.2s ease;
}
.arrow-btn svg {
  width: 14px;
  height: 14px;
}
.arrow-btn:hover {
  color: var(--sto-primary);
  border-color: rgba(109, 74, 255, 0.35);
  background: rgba(255, 255, 255, 0.8);
}
.mini-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 22px 28px;
}
.more-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px 28px;
  margin-top: 30px;
}
/* 推荐 / 搜索结果入场：未进入视口前完全不可见，进入后卡片按从左到右的顺序依次向上浮现 */
.recommend:not(.is-revealed) .recommend-head,
.recommend:not(.is-revealed) .discover-grid,
.recommend:not(.is-revealed) .more-cards {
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
.recommend.is-revealed .recommend-head {
  animation: rise-in 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.recommend.is-revealed .discover-grid .featured,
.recommend.is-revealed .discover-grid .mini-card,
.recommend.is-revealed .more-cards .mini-card {
  animation: rise-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.discover-grid .mini-card:nth-child(1),
.more-cards .mini-card:nth-child(1) {
  animation-delay: 0.12s;
}
.discover-grid .mini-card:nth-child(2),
.more-cards .mini-card:nth-child(2) {
  animation-delay: 0.19s;
}
.discover-grid .mini-card:nth-child(3),
.more-cards .mini-card:nth-child(3) {
  animation-delay: 0.26s;
}
.discover-grid .mini-card:nth-child(4),
.more-cards .mini-card:nth-child(4) {
  animation-delay: 0.33s;
}
@media (max-width: 960px) {
  .discover-grid {
    grid-template-columns: 1fr;
  }
  .mini-cards,
  .more-cards {
    grid-template-columns: 1fr 1fr;
  }
}
@media (prefers-reduced-motion: reduce) {
  .recommend-head,
  .discover-grid .featured,
  .discover-grid .mini-card,
  .more-cards .mini-card {
    animation: none !important;
  }
}
html[data-theme='dark'] .arrow-btn {
  border-color: rgba(255, 255, 255, 0.14);
  background: rgba(30, 43, 70, 0.6);
}

html[data-theme='dark'] .arrow-btn:hover {
  background: rgba(45, 60, 95, 0.9);
}
</style>
