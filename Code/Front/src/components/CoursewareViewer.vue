<template>
  <BaseDialog
    :model-value="modelValue"
    :title="$t('viewer.title')"
    :description="subtitle"
    width="min(1080px, calc(110vh + 56px))"
    hide-footer
    @update:model-value="(value) => emit('update:modelValue', value)"
  >
    <div v-if="courseware" class="viewer">
      <div class="viewer-toolbar">
        <div class="viewer-pager">
          <button class="viewer-nav" type="button" :disabled="pageNo <= 1" :aria-label="$t('pager.prev')" @click="pageNo--">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m14 6-6 6 6 6" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
          <span class="page-info">
            <strong>{{ pageNo }}</strong>
            <em>/ {{ courseware.slideCount || 0 }}</em>
          </span>
          <button class="viewer-nav" type="button" :disabled="pageNo >= courseware.slideCount" :aria-label="$t('pager.next')" @click="pageNo++">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m10 6 6 6-6 6" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
        </div>

        <div class="viewer-actions">
          <span v-if="parseState" class="parse-badge" :class="parseState">
            <svg v-if="parseState === 'parsed'" viewBox="0 0 20 20" aria-hidden="true">
              <path d="m4.2 10.4 3.8 3.8 7.8-8.4" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <svg v-else-if="parseState === 'failed'" viewBox="0 0 20 20" aria-hidden="true">
              <path d="M10 3.2 17.2 16H2.8L10 3.2Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
              <path d="M10 8v3.6M10 14h.01" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
            </svg>
            <span v-else class="parse-spinner" aria-hidden="true"></span>
            {{ parseLabel }}
          </span>

          <button
            v-if="showFavorite"
            class="fav-toggle"
            :class="{ done: favorited }"
            type="button"
            @click="emit('toggle-favorite')"
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path
                d="M7 4h10v16l-5-3-5 3V4Z"
                :fill="favorited ? 'currentColor' : 'none'"
                stroke="currentColor"
                stroke-width="1.7"
                stroke-linejoin="round"
              />
            </svg>
            {{ favorited ? $t('viewer.favorited') : $t('viewer.favorite') }}
          </button>

          <button class="start-class-btn" type="button" @click="startClass">
            <span class="start-icon">
              <QAvatar :size="30" variant="teacher" />
            </span>
            <span class="start-text">{{ $t('viewer.startClass') }}</span>
          </button>
        </div>
      </div>

      <p v-if="courseware.status === 'FAILED'" class="fail-msg">{{ $t('viewer.parseFailed', { msg: courseware.errorMsg }) }}</p>

      <div class="slide-wrap">
        <img
          v-for="(layer, i) in layers"
          :key="i"
          :src="layer.url || undefined"
          class="slide-layer"
          :class="[layer.dirClass, { 'is-front': frontIndex === i, 'is-visible': layer.visible }]"
          :alt="$t('viewer.slideAlt')"
        />
        <Transition name="fade">
          <div v-if="imgLoading" class="slide-loading">
            <span class="slide-spinner"></span>
          </div>
        </Transition>
      </div>
    </div>
  </BaseDialog>
</template>

<script setup>
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import BaseDialog from '@/components/BaseDialog.vue'
import QAvatar from '@/components/QAvatar.vue'
import { getCoursewarePrepStatus, recordCoursewareView } from '@/api'
import { useUserStore } from '@/stores/user'
import { coursewareTitle } from '@/utils/courseware'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  courseware: { type: Object, default: null },
  // 学生视角显示收藏按钮
  showFavorite: { type: Boolean, default: false },
  favorited: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'view', 'toggle-favorite'])

const router = useRouter()
const { t } = useI18n()
const userStore = useUserStore()

const pageNo = ref(1)
const imgLoading = ref(false)
const prepStatus = ref(null)
let prepRequestSeq = 0

// 双图层交替：新页在另一层滑入盖住旧页，只动 transform/opacity，GPU 合成不重排
const layers = reactive([
  { url: '', visible: false, dirClass: '' },
  { url: '', visible: false, dirClass: '' }
])
const frontIndex = ref(0)
const displayedPage = ref(0)
let hideTimer = null

const slideCache = new Map()
const preloading = new Set()
let loadSeq = 0
let loadingTimer = null

const subtitle = computed(() => {
  if (!props.courseware) return ''
  return coursewareTitle(props.courseware)
})

const parseState = computed(() => {
  const cw = props.courseware
  if (!cw) return ''
  if (cw.status === 'READY' && (cw.slideCount || 0) > 0) return 'parsed'
  if (cw.status === 'PENDING' || cw.status === 'PARSING') return 'parsing'
  if (cw.status === 'FAILED') return 'failed'
  if (prepStatus.value?.parsed) return 'parsed'
  return ''
})

const parseLabel = computed(() => {
  if (parseState.value === 'parsed') return t('viewer.parsed')
  if (parseState.value === 'parsing') return t('viewer.parsing')
  if (parseState.value === 'failed') return t('viewer.parseFailedShort')
  return ''
})

// 查一下课件是否已被某个历史会话解析/使用；有的话点按钮直接回原会话，不再新开一条
async function loadPrepStatus() {
  const cw = props.courseware
  if (!cw || !cw.id || !props.modelValue) return
  const seq = ++prepRequestSeq
  prepStatus.value = null
  try {
    const res = await getCoursewarePrepStatus(cw.id)
    if (seq === prepRequestSeq && props.courseware?.id === cw.id) {
      prepStatus.value = res?.data || null
    }
  } catch (e) {
    if (seq === prepRequestSeq) prepStatus.value = null
  }
}

function showSlide(url, target) {
  clearTimeout(hideTimer)
  const next = frontIndex.value === 0 ? 1 : 0
  const prev = next === 0 ? 1 : 0
  const dirClass = target >= displayedPage.value ? 'enter-next' : 'enter-prev'

  layers[next].url = url
  layers[next].dirClass = dirClass
  layers[next].visible = false
  frontIndex.value = next
  displayedPage.value = target

  // 等起始位移样式先生效，再切到终点，形成滑入动画
  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      layers[next].visible = true
      layers[next].dirClass = ''
    })
  })
  hideTimer = setTimeout(() => { layers[prev].visible = false }, 340)
}

function releaseSlides() {
  loadSeq++
  clearTimeout(loadingTimer)
  clearTimeout(hideTimer)
  imgLoading.value = false
  slideCache.forEach((url) => URL.revokeObjectURL(url))
  slideCache.clear()
  preloading.clear()
  layers.forEach((layer) => {
    layer.url = ''
    layer.visible = false
    layer.dirClass = ''
  })
  frontIndex.value = 0
  displayedPage.value = 0
}

function resetViewer() {
  releaseSlides()
  pageNo.value = 1
}

async function fetchBlob(url) {
  const headers = {}
  if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
  const resp = await fetch(url, { headers })
  if (!resp.ok) throw new Error('HTTP ' + resp.status)
  return resp.blob()
}

async function loadSlide() {
  const cw = props.courseware
  if (!cw || !props.modelValue) return
  const target = pageNo.value
  const cached = slideCache.get(target)
  if (cached) {
    showSlide(cached, target)
    preloadAdjacent()
    return
  }

  const seq = ++loadSeq
  // spinner 延迟 180ms 才出现，快速翻页不会一闪而过
  clearTimeout(loadingTimer)
  loadingTimer = setTimeout(() => {
    if (seq === loadSeq) imgLoading.value = true
  }, 180)
  try {
    const blob = await fetchBlob(`/api/coursewares/${cw.id}/slides/${target}`)
    if (seq !== loadSeq || !props.courseware) return
    const url = URL.createObjectURL(blob)
    slideCache.set(target, url)
    showSlide(url, target)
    preloadAdjacent()
  } catch (e) {
    if (seq === loadSeq) ElMessage.error(t('viewer.loadFailed', { msg: e.message }))
  } finally {
    if (seq === loadSeq) {
      clearTimeout(loadingTimer)
      imgLoading.value = false
    }
  }
}

// 预取相邻页，点下一页时基本都在缓存里
function preloadAdjacent() {
  const cw = props.courseware
  if (!cw) return
  const total = cw.slideCount || 0
  ;[pageNo.value + 1, pageNo.value - 1].forEach((p) => {
    if (p < 1 || p > total || slideCache.has(p) || preloading.has(p)) return
    preloading.add(p)
    fetchBlob(`/api/coursewares/${cw.id}/slides/${p}`)
      .then((blob) => {
        const url = URL.createObjectURL(blob)
        // 预览已关闭或换了课件，直接释放
        if (!props.courseware || props.courseware.id !== cw.id) {
          URL.revokeObjectURL(url)
          return
        }
        slideCache.set(p, url)
      })
      .catch(() => {})
      .finally(() => preloading.delete(p))
  })
}

// 每次打开记录一次浏览，先本地 +1 反馈，再用后端返回值校正
function reportView() {
  const cw = props.courseware
  if (!cw || !cw.id) return
  emit('view', { id: cw.id, count: (cw.viewCount || 0) + 1 })
  recordCoursewareView(cw.id)
    .then((res) => {
      if (typeof res?.data === 'number') emit('view', { id: cw.id, count: res.data })
    })
    .catch(() => {
      // 统计失败不影响预览
    })
}

async function startClass() {
  const cw = props.courseware
  if (!cw || !cw.id) return
  if (!prepStatus.value) await loadPrepStatus()
  const conversationId = prepStatus.value?.conversationId
  // 先关闭预览弹窗，进入课堂页的编辑模式：已解析过的课件回到它所属的会话
  emit('update:modelValue', false)
  if (conversationId) {
    router.push({
      name: 'classroom',
      params: { id: 'new' },
      query: { mode: 'prep', title: subtitle.value || cw.fileName || '', conversationId }
    })
    return
  }
  // 没有关联会话时才作为新课件进入，由阿优助教确认是否开始解析
  router.push({
    name: 'classroom',
    params: { id: cw.id },
    query: { title: cw.fileName || '', mode: 'prep' }
  })
}

watch(
  () => props.modelValue,
  (open) => {
    if (!open) {
      releaseSlides()
      prepStatus.value = null
      prepRequestSeq += 1
      return
    }
    resetViewer()
    loadSlide()
    reportView()
    loadPrepStatus()
  }
)

watch(
  () => (props.courseware ? props.courseware.id : null),
  (id, oldId) => {
    if (!props.modelValue || !id || id === oldId) return
    resetViewer()
    loadSlide()
    reportView()
    loadPrepStatus()
  }
)

watch(pageNo, () => loadSlide())

onBeforeUnmount(() => {
  releaseSlides()
})
</script>

<style scoped>
.viewer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.viewer-pager {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 5px 10px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid rgba(109, 74, 255, 0.12);
  box-shadow: 0 2px 10px rgba(30, 45, 90, 0.05);
}
.viewer-nav {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  padding: 0;
  border: none;
  border-radius: 10px;
  background: rgba(109, 74, 255, 0.06);
  color: var(--sto-text-muted);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}
.viewer-nav svg {
  width: 17px;
  height: 17px;
}
.viewer-nav:hover:not(:disabled) {
  background: rgba(109, 74, 255, 0.14);
  color: var(--sto-primary);
}
.viewer-nav:active:not(:disabled) {
  transform: scale(0.92);
}
.viewer-nav:disabled {
  opacity: 0.32;
  cursor: not-allowed;
}
.page-info {
  min-width: 58px;
  text-align: center;
  font-family: var(--sto-font);
  line-height: 1;
}
.page-info strong {
  font-size: 16px;
  font-weight: 600;
  color: var(--sto-primary);
}
.page-info em {
  margin-left: 5px;
  font-style: normal;
  font-size: 12px;
  color: var(--sto-text-muted);
}
.viewer-actions {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.parse-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 12px;
  box-sizing: border-box;
  border: 1px solid transparent;
  border-radius: 999px;
  font-family: var(--sto-font);
  font-size: 12px;
  font-weight: 500;
  line-height: 1;
  white-space: nowrap;
}
.parse-badge svg {
  width: 14px;
  height: 14px;
  flex: none;
}
.parse-badge.parsed {
  color: #0e9b78;
  background: rgba(16, 168, 132, 0.1);
  border-color: rgba(16, 168, 132, 0.24);
}
.parse-badge.parsing {
  color: #7c6bb0;
  background: rgba(109, 74, 255, 0.08);
  border-color: rgba(109, 74, 255, 0.18);
}
.parse-badge.failed {
  color: #c05a5a;
  background: rgba(226, 87, 87, 0.1);
  border-color: rgba(226, 87, 87, 0.22);
}
.parse-spinner {
  width: 13px;
  height: 13px;
  flex: none;
  border: 2px solid currentColor;
  border-right-color: transparent;
  border-radius: 50%;
  animation: parse-spin 0.8s linear infinite;
}
@keyframes parse-spin {
  to {
    transform: rotate(360deg);
  }
}
/* 收藏按钮：放在“智能解析并开始上课”左侧 */
.fav-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 16px;
  border: 1px solid rgba(109, 74, 255, 0.2);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.78);
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}
.fav-toggle svg {
  width: 15px;
  height: 15px;
}
.fav-toggle:hover {
  background: rgba(109, 74, 255, 0.1);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.14);
  transform: translateY(-1px);
}
.fav-toggle.done {
  background: var(--sto-primary-soft);
  border-color: rgba(109, 74, 255, 0.28);
}
/* 上课按钮：白底 + 渐变描边 + Q 版教师头像 */
.start-class-btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  height: 44px;
  padding: 0 20px 0 7px;
  border: 1px solid transparent;
  border-radius: 999px;
  background:
    linear-gradient(#fff, #fff) padding-box,
    linear-gradient(135deg, #c2b4ff 0%, #8f78ff 100%) border-box;
  color: #5b46d6;
  font-family: var(--sto-font);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.2px;
  cursor: pointer;
  box-shadow: 0 6px 18px rgba(109, 74, 255, 0.14);
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease,
              color 0.22s ease;
}
.start-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  transition: transform 0.22s ease;
}
.start-icon :deep(.q-avatar) {
  box-shadow: 0 0 0 2px #fff, 0 0 0 3px rgba(109, 74, 255, 0.24);
}
.start-class-btn:hover {
  transform: translateY(-2px);
  color: #4b36c9;
  box-shadow: 0 12px 26px rgba(109, 74, 255, 0.22);
}
.start-class-btn:hover .start-icon {
  transform: rotate(-8deg) scale(1.06);
}
.start-class-btn:active {
  transform: translateY(0) scale(0.97);
}
.fail-msg {
  margin: 0 0 12px;
  color: #d64545;
  font-size: 13px;
}
.slide-wrap {
  position: relative;
  width: 100%;
  aspect-ratio: 16 / 9;
  height: auto;
  border-radius: 16px;
  background: linear-gradient(180deg, #f7f8fc 0%, #eef1f8 100%);
  border: 1px solid rgba(22, 35, 59, 0.05);
  overflow: hidden;
}
/* 双图层：固定比例 + 绝对定位，切换只改 opacity/transform，不重排不卸载 */
.slide-layer {
  position: absolute;
  inset: 12px;
  margin: auto;
  max-width: calc(100% - 24px);
  max-height: calc(100% - 24px);
  border-radius: 8px;
  box-shadow: 0 14px 36px rgba(22, 35, 59, 0.16);
  opacity: 0;
  z-index: 1;
  transition: opacity 0.3s ease, transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.slide-layer.enter-next {
  transform: translateX(30px);
}
.slide-layer.enter-prev {
  transform: translateX(-30px);
}
.slide-layer.is-front {
  z-index: 2;
}
.slide-layer.is-visible {
  opacity: 1;
  transform: translateX(0);
}
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
.slide-loading {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 16px;
  background: rgba(247, 248, 252, 0.55);
  backdrop-filter: blur(2px);
}
.slide-spinner {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: 3px solid rgba(109, 74, 255, 0.16);
  border-top-color: var(--sto-primary);
  animation: slide-spin 0.8s linear infinite;
}
@keyframes slide-spin {
  to {
    transform: rotate(360deg);
  }
}

/* ===== 深色主题：预览弹窗 ===== */
html[data-theme='dark'] .viewer-pager {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.28);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.3);
}

html[data-theme='dark'] .viewer-nav {
  background: rgba(124, 92, 255, 0.14);
  color: var(--sto-text-secondary);
}

html[data-theme='dark'] .viewer-nav:hover:not(:disabled) {
  background: rgba(124, 92, 255, 0.26);
  color: #fff;
}

html[data-theme='dark'] .page-info em {
  color: var(--sto-text-muted);
}

html[data-theme='dark'] .fav-toggle {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.35);
  color: var(--sto-primary-light);
}

html[data-theme='dark'] .fav-toggle:hover {
  background: rgba(124, 92, 255, 0.18);
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.35);
}

html[data-theme='dark'] .fav-toggle.done {
  background: rgba(124, 92, 255, 0.22);
  border-color: rgba(124, 92, 255, 0.5);
}

html[data-theme='dark'] .parse-badge.parsed {
  color: #6fe0c0;
  background: rgba(52, 211, 173, 0.14);
  border-color: rgba(52, 211, 173, 0.3);
}

html[data-theme='dark'] .parse-badge.parsing {
  color: #b9a5ff;
  background: rgba(124, 92, 255, 0.16);
  border-color: rgba(124, 92, 255, 0.32);
}

html[data-theme='dark'] .parse-badge.failed {
  color: #f09696;
  background: rgba(248, 113, 113, 0.14);
  border-color: rgba(248, 113, 113, 0.28);
}

html[data-theme='dark'] .start-class-btn {
  background: linear-gradient(135deg, #8a6bff 0%, #6d4aff 100%) padding-box;
  border-color: transparent;
  color: #fff;
  box-shadow: 0 6px 18px rgba(109, 74, 255, 0.3);
}

html[data-theme='dark'] .start-class-btn:hover {
  color: #fff;
  box-shadow: 0 12px 26px rgba(109, 74, 255, 0.4);
}

html[data-theme='dark'] .start-icon :deep(.q-avatar) {
  box-shadow: 0 0 0 2px #16213a, 0 0 0 3px rgba(124, 92, 255, 0.4);
}

html[data-theme='dark'] .slide-wrap {
  background: linear-gradient(180deg, #1a2438 0%, #131c31 100%);
  border-color: rgba(255, 255, 255, 0.08);
}

html[data-theme='dark'] .slide-layer {
  box-shadow: 0 14px 36px rgba(0, 0, 0, 0.5);
}

html[data-theme='dark'] .slide-loading {
  background: rgba(19, 28, 49, 0.6);
}

@media (prefers-reduced-motion: reduce) {
  .parse-spinner {
    animation: none;
  }
}
</style>
