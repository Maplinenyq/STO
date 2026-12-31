<template>
  <div ref="homeRef" class="home">
    <!-- 背景：网格 + 椭圆轨道 + 文具/电脑/AI 元素 -->
    <CanvasBackground anchor=".composer" />
    <!-- 鼠标跟随聚光（GPU 合成，不触发重绘） -->
    <MouseSpotlight />

    <!-- 顶栏 -->
    <HomeTopbar />

    <!-- Hero -->
    <main class="container hero">
      <a class="announce" href="javascript:;">
        <svg class="icon spark" viewBox="0 0 48 48" aria-hidden="true">
          <path d="M27.8 5.2c.06-.07.18-.03.18.09L28 21l10.8-.03c.09 0 .13.1.08.17L20.2 42.8c-.06.07-.18.03-.18-.09L20 27l-10.8.03c-.09 0-.13-.1-.08-.17L27.8 5.2Z" fill="none" stroke="currentColor" stroke-width="4" />
        </svg>
        {{ $t('home.announce') }}
      </a>

      <h1 class="hero-title">{{ $t('home.title') }}</h1>
      <p class="hero-subtitle">{{ $t('home.subtitle') }}</p>

      <!-- 输入卡片 -->
      <HomeComposer @submit="onSubmit" />

      <!-- 支持入口 -->
      <div class="support-pills">
        <button
          class="pill ghost-pill discover-toggle"
          type="button"
          :aria-expanded="showRecommend"
          aria-controls="course-recommendations"
          @click="toggleRecommend"
        >
          <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="1.8" />
            <path d="m15.5 8.5-2 5-5 2 2-5 5-2Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
          </svg>
          <span>{{ $t('home.recommend') }}</span>
          <svg class="icon chevron" viewBox="0 0 24 24" aria-hidden="true">
            <path :d="showRecommend ? 'm6 9 6 6 6-6' : 'm9 6 6 6-6 6'" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <div class="course-search" :class="{ expanded: searchOpen }">
          <button v-if="!searchOpen" class="pill ghost-pill search-trigger" type="button" @click="openCourseSearch">
            <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" />
              <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            {{ $t('home.searchCourse') }}
          </button>
          <form v-else class="course-search-form" @submit.prevent="submitCourseSearch">
            <svg class="search-input-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" />
              <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            <input
              ref="searchInput"
              v-model="searchKeyword"
              type="text"
              :placeholder="$t('home.courseNamePlaceholder')"
              :aria-label="$t('home.searchCourse')"
              @keyup.esc="closeCourseSearch"
            />
            <button class="search-submit" type="submit" :disabled="searching" :aria-label="$t('home.searchCourse')">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h13m0 0-5-5m5 5-5 5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
            </button>
            <button class="search-close" type="button" :aria-label="$t('common.close')" @click="closeCourseSearch">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
            </button>
          </form>
        </div>
        <button class="pill ghost-pill" type="button">
          <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
            <path d="M24 41c-8.8 0-16-5.4-16-12s7.2-12 16-12 16 5.4 16 12-7.2 12-16 12Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
            <path d="M21 29.5c.8.9 1.9 1.5 3 1.5s2.2-.6 3-1.5M24 34v3" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
          </svg>
          {{ $t('home.about') }}
        </button>
      </div>
    </main>

    <!-- 课程推荐与页内搜索：提交后替换为课程网格 -->
    <section
      id="course-recommendations"
      ref="recommendRef"
      class="container recommend"
      :class="{ 'is-revealed': sectionRevealed }"
      v-show="showRecommend"
    >
      <HomeSearchResults
        v-if="hasSearched"
        :searching="searching"
        :submitted-keyword="submittedKeyword"
        :results="searchResults"
        :total="searchTotal"
        :covers="covers"
        :search-token="searchToken"
        @open="openCourse"
      />
      <HomeRecommend
        v-else
        :list="recommendList"
        :loading="recommendLoading"
        :covers="covers"
        :token="recommendToken"
        :active="showRecommend"
        @open="openCourse"
        @refresh="loadRecommend"
      />
    </section>

    <!-- 页脚 -->
    <footer class="footer">
      <div class="container footer-inner">
        <span>{{ $t('home.footerPlatform') }}</span>
        <span>{{ $t('home.footerCredit') }}</span>
      </div>
    </footer>

    <!-- 课件预览弹窗：首页直接弹出，不再跳转课程管理页 -->
    <CoursewareViewer
      v-model="homeViewerVisible"
      :courseware="homeCw"
      :show-favorite="userStore.isStudent"
      :favorited="homeCw ? favoriteIds.has(homeCw.id) : false"
      @view="onHomeViewCount"
      @toggle-favorite="toggleHomeFavorite"
    />
  </div>
</template>

<script setup>
import { nextTick, ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import gsap from 'gsap'
import CanvasBackground from '@/components/CanvasBackground.vue'
import MouseSpotlight from '@/components/MouseSpotlight.vue'
import CoursewareViewer from '@/components/CoursewareViewer.vue'
import HomeTopbar from '@/components/home/HomeTopbar.vue'
import HomeComposer from '@/components/home/HomeComposer.vue'
import HomeRecommend from '@/components/home/HomeRecommend.vue'
import HomeSearchResults from '@/components/home/HomeSearchResults.vue'
import { useUserStore } from '@/stores/user'
import { favoriteCourseware, listFavoriteCoursewares, recommendCoursewares, searchCoursewares, unfavoriteCourseware } from '@/api'

const router = useRouter()
const userStore = useUserStore()
const { t } = useI18n()

const homeRef = ref(null)

// ---------- 首页课程搜索与收藏 ----------
const searchOpen = ref(false)
const searchInput = ref(null)
const searchKeyword = ref('')
const submittedKeyword = ref('')
const searchResults = ref([])
const searchTotal = ref(0)
const searching = ref(false)
const hasSearched = ref(false)
const searchToken = ref(0)
const favoriteIds = ref(new Set())
let searchSeq = 0

// 首页课件预览弹窗
const homeViewerVisible = ref(false)
const homeCw = ref(null)

async function openCourseSearch() {
  searchOpen.value = true
  await nextTick()
  searchInput.value?.focus()
}

function closeCourseSearch() {
  const shouldRestoreRecommend = hasSearched.value
  searchSeq++
  searchOpen.value = false
  searchKeyword.value = ''
  submittedKeyword.value = ''
  searchResults.value = []
  searchTotal.value = 0
  searching.value = false
  hasSearched.value = false
  if (shouldRestoreRecommend) {
    showRecommend.value = true
  }
}

async function submitCourseSearch() {
  const keyword = searchKeyword.value.trim()
  if (!keyword) {
    ElMessage.info(t('home.searchEmpty'))
    searchInput.value?.focus()
    return
  }

  const seq = ++searchSeq
  showRecommend.value = true
  searching.value = true
  hasSearched.value = true
  submittedKeyword.value = keyword
  try {
    const res = await searchCoursewares({ q: keyword, current: 1, size: 20 })
    if (seq !== searchSeq) return
    const records = res.data?.records || []
    const seenNames = new Set()
    searchResults.value = records.filter((c) => {
      if (c.status !== 'READY' || !(c.slideCount > 0)) return false
      const name = stripExt(c.fileName).trim().toLowerCase()
      if (seenNames.has(name)) return false
      seenNames.add(name)
      return true
    }).slice(0, 12)
    searchTotal.value = searchResults.value.length
    loadCovers(searchResults.value)
  } catch (e) {
    if (seq === searchSeq) {
      searchResults.value = []
      searchTotal.value = 0
    }
  } finally {
    if (seq === searchSeq) {
      searching.value = false
      searchToken.value++
    }
  }
}

async function loadFavoriteIds() {
  // 管理员页面不需要收藏功能，直接跳过收藏状态查询
  if (!userStore.isLoggedIn || userStore.isAdmin) return
  try {
    const res = await listFavoriteCoursewares()
    favoriteIds.value = new Set((res.data || []).map((c) => c.id))
  } catch (e) {
    // 收藏状态读取失败不影响课程搜索
  }
}

// ---------- 课程推荐：随机真实课件（轮播由 HomeRecommend 负责） ----------
const recommendList = ref([])
const recommendLoading = ref(false)
const showRecommend = ref(true)
// 推荐区滚入视口后再播放入场动画，避免首屏下方内容在看不见时就播完
const recommendRef = ref(null)
const sectionRevealed = ref(false)
let revealObserver = null
let revealTimer = null
// 每次加载递增，配合 :key 强制重建网格以重新播放入场动画
const recommendToken = ref(0)
const covers = ref({})
const stripExt = (name) => (name || '').replace(/\.[^.]+$/, '')

function toggleRecommend() {
  showRecommend.value = !showRecommend.value
}

async function loadRecommend() {
  recommendLoading.value = true
  try {
    const res = await recommendCoursewares(50)
    const seenNames = new Set()
    recommendList.value = (res.data || []).filter((c) => {
      const name = stripExt(c.fileName).trim().toLowerCase()
      if (seenNames.has(name)) return false
      seenNames.add(name)
      return true
    }).slice(0, 12)
    loadCovers()
  } catch (e) {
    // 拦截器已提示
  } finally {
    recommendLoading.value = false
    // 换 key 让网格重新挂载，触发 CSS 入场动画（刷新与换一批都能生效）
    recommendToken.value++
  }
}

function loadCovers(list = recommendList.value) {
  list.forEach(async (c) => {
    if (covers.value[c.id]) return
    try {
      const headers = {}
      if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
      const resp = await fetch(`/api/coursewares/${c.id}/slides/1`, { headers })
      if (!resp.ok) return
      const blob = await resp.blob()
      covers.value = { ...covers.value, [c.id]: URL.createObjectURL(blob) }
    } catch (e) {
      // 单张封面失败不影响整体
    }
  })
}

// 首页直接打开预览弹窗，不跳转课程管理页
function openCourse(c) {
  if (!c) return
  homeCw.value = c
  homeViewerVisible.value = true
}

// 弹窗内收藏 / 取消收藏
async function toggleHomeFavorite() {
  const c = homeCw.value
  if (!c) return
  if (!userStore.isLoggedIn) {
    ElMessage.info(t('home.loginToFavorite'))
    return
  }
  try {
    if (favoriteIds.value.has(c.id)) {
      await unfavoriteCourseware(c.id)
      favoriteIds.value = new Set([...favoriteIds.value].filter((id) => id !== c.id))
      ElMessage.success(t('home.unfavorited'))
    } else {
      await favoriteCourseware(c.id)
      favoriteIds.value = new Set([...favoriteIds.value, c.id])
      ElMessage.success(t('home.favorited'))
    }
  } catch (e) {
    // 拦截器已提示
  }
}

// 弹窗上报浏览次数后同步到卡片
function onHomeViewCount({ id, count }) {
  recommendList.value.forEach((item) => {
    if (item.id === id) item.viewCount = count
  })
  searchResults.value.forEach((item) => {
    if (item.id === id) item.viewCount = count
  })
  if (homeCw.value && homeCw.value.id === id) homeCw.value.viewCount = count
}

function onSubmit({ text, mode }) {
  router.push({
    name: 'classroom',
    params: { id: 'new' },
    query: { title: text, mode }
  })
}

// 首屏入场：元素自下而上依次浮现，与背景光照应
let introCtx = null

onMounted(() => {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return

  introCtx = gsap.context(() => {
    // clearProps：动画结束后清掉 GSAP 写入的行内样式，
    // 否则行内 transform 会压过 CSS 的 :hover 放大效果
    const tl = gsap.timeline({
      defaults: { ease: 'power3.out', clearProps: 'transform,opacity' }
    })

    tl.from('.topbar-inner', { y: -18, opacity: 0, duration: 0.6 })
      .from('.announce', { y: 14, opacity: 0, duration: 0.55 }, '-=0.3')
      .from('.hero-title', { y: 26, opacity: 0, duration: 0.8 }, '-=0.35')
      .from('.hero-subtitle', { y: 16, opacity: 0, duration: 0.6 }, '-=0.5')
      .from('.composer', { y: 32, opacity: 0, scale: 0.985, duration: 0.75 }, '-=0.45')
      .from('.support-pills .pill', { y: 14, opacity: 0, duration: 0.5, stagger: 0.06 }, '-=0.4')
      .from('.footer-inner', { opacity: 0, duration: 0.5 }, '-=0.25')
  }, homeRef.value)
})

// 推荐区进入视口后再触发入场动画：首屏看不到下方卡片时先不播放
function setupReveal() {
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches
    || !recommendRef.value
    || typeof IntersectionObserver === 'undefined') {
    sectionRevealed.value = true
    return
  }
  // 首屏其余内容的入场约 2s 结束，推荐区排在其后作为最后一块入场
  const INTRO_DURATION = 2000
  const startedAt = performance.now()
  revealObserver = new IntersectionObserver((entries) => {
    if (!entries.some((entry) => entry.isIntersecting)) return
    revealObserver?.disconnect()
    revealObserver = null
    const wait = Math.max(0, INTRO_DURATION - (performance.now() - startedAt))
    revealTimer = setTimeout(() => {
      sectionRevealed.value = true
      revealTimer = null
    }, wait)
  }, { threshold: 0.25 })
  revealObserver.observe(recommendRef.value)
}

onMounted(() => {
  setupReveal()
  loadRecommend()
  loadFavoriteIds()
})

onBeforeUnmount(() => {
  revealObserver?.disconnect()
  revealObserver = null
  if (revealTimer) clearTimeout(revealTimer)
  revealTimer = null
  Object.values(covers.value).forEach((url) => URL.revokeObjectURL(url))
  introCtx?.revert()
})
</script>

<style scoped>
.home {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  overflow: hidden;
  background: var(--sto-bg);
}
/* 背景由 CanvasBackground 组件负责，内容整体压在背景层之上 */
.hero,
.recommend,
.footer {
  z-index: 1;
}
.container {
  position: relative;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}
/* 通用 pill（加强动效：hover 放大 + 底部紫色光晕） */
.pill {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 18px;
  border: none;
  border-radius: var(--sto-radius-pill);
  font-family: var(--sto-font);
  font-size: 13.5px;
  cursor: pointer;
  /* 过渡：放大、上浮、阴影、背景、底部光晕（伪元素 opacity） */
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease,
              background 0.22s ease;
}
.pill::after {
  /* 底部光晕：用伪元素画一条贴近按钮底部的紫色模糊光带 */
  content: '';
  position: absolute;
  left: 12%;
  right: 12%;
  bottom: -8px;
  height: 10px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.45) 0%,
    rgba(109, 74, 255, 0.18) 45%,
    rgba(109, 74, 255, 0) 75%
  );
  opacity: 0;
  filter: blur(2px);
  transform: scaleX(0.6);
  transform-origin: center;
  transition: opacity 0.22s ease, transform 0.22s ease;
  z-index: -1;
  pointer-events: none;
}
.pill:hover {
  transform: translateY(-2px) scale(1.04);
}
.pill:hover::after {
  opacity: 1;
  transform: scaleX(1);
}
.pill:active {
  transform: translateY(0) scale(0.97);
}
.pill .icon {
  width: 15px;
  height: 15px;
  transition: transform 0.2s ease;
}
.pill:hover .icon {
  transform: translateY(-1px);
}

.ghost-pill {
  background: var(--sto-glass);
  color: var(--sto-text);
  box-shadow: 0 4px 12px rgba(22, 35, 59, 0.05);
}
.ghost-pill:hover {
  box-shadow: 0 10px 24px rgba(22, 35, 59, 0.1),
              0 0 0 1px rgba(109, 74, 255, 0.08);
  color: var(--sto-primary);
}
/* Hero */
.hero {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding-top: 56px;
}
.announce {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  line-height: 18px;
  color: var(--sto-text-secondary);
}
.announce .icon {
  width: 14px;
  height: 14px;
  color: var(--sto-primary);
}
.hero-title {
  margin: 44px 0 0;
  font-family: var(--sto-font-display);
  font-size: 58px;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: 4px;
  color: var(--sto-text-dark);
}

/* 英文标题较长：压缩字号并保持单行 */
html[lang^='en'] .hero-title {
  font-size: clamp(30px, 3.6vw, 46px);
  letter-spacing: 2px;
  white-space: nowrap;
}
.hero-subtitle {
  margin: 12px 0 0;
  font-size: 13.5px;
  color: var(--sto-text-muted);
}
/* 支持入口 */
.support-pills {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 24px;
}
/* 推荐：发现 + 换一批 */
.recommend {
  margin-top: 64px;
  padding-bottom: 36px;
}
.discover-toggle .chevron {
  margin-left: 4px;
}
.course-search {
  width: 128px;
  height: 40px;
  transition: width 0.28s ease;
}
.course-search.expanded {
  width: min(320px, calc(100vw - 48px));
}
.search-trigger {
  width: 100%;
  white-space: nowrap;
}
.course-search-form {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  height: 40px;
  padding: 0 7px 0 13px;
  box-sizing: border-box;
  border-radius: var(--sto-radius-pill);
  background: var(--sto-glass);
  box-shadow: 0 4px 12px rgba(22, 35, 59, 0.05);
}
.search-input-icon {
  flex-shrink: 0;
  width: 15px;
  height: 15px;
  color: var(--sto-text-muted);
}
.course-search-form input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  color: var(--sto-text);
  font-family: var(--sto-font);
  font-size: 13.5px;
}
.course-search-form input::placeholder {
  color: var(--sto-text-faint);
}
.search-submit,
.search-close {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 27px;
  height: 27px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: var(--sto-text-muted);
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease;
}
.search-submit svg,
.search-close svg {
  width: 16px;
  height: 16px;
}
.search-submit:hover:not(:disabled),
.search-close:hover {
  color: var(--sto-primary);
  background: var(--sto-primary-soft);
}
.search-submit:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
/* 页脚 */
.footer {
  position: relative;
  z-index: 2;
  margin-top: auto;
  border-top: 1px solid rgba(43, 74, 122, 0.1);
  padding: 16px 0;
}
.footer-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: var(--sto-text-faint);
}
/* 响应式 */
@media (max-width: 960px) {
  .hero-title {
    font-size: 40px;
    letter-spacing: 2px;
  }
  html[lang^='en'] .hero-title {
    font-size: 34px;
    letter-spacing: 1px;
  }
  .support-pills {
    flex-wrap: wrap;
    justify-content: center;
  }
}

@media (max-width: 640px) {
  html[lang^='en'] .hero-title {
    white-space: normal;
    font-size: 30px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .pill, .pill::after, .pill .icon {
    transition: none !important;
    transform: none !important;
    opacity: 1 !important;
  }
}
/* ===== 深色主题局部适配 ===== */
html[data-theme='dark'] .ghost-pill {
  background: rgba(124, 92, 255, 0.16);
  border: 1px solid rgba(124, 92, 255, 0.32);
  color: #e3ddff;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.28);
}

html[data-theme='dark'] .ghost-pill:hover {
  background: rgba(124, 92, 255, 0.26);
  border-color: rgba(124, 92, 255, 0.5);
  color: #fff;
}
</style>
