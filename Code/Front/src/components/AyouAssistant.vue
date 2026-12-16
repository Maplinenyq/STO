<template>
  <div class="ayou-root">
    <Transition name="ayou-panel">
      <section v-if="open" class="ayou-panel" :style="panelStyle" role="dialog" :aria-label="$t('ayou.title')">
        <header class="ayou-head">
          <span class="ayou-avatar"><img :src="ayouAvatar" alt="" /></span>
          <div class="ayou-ident">
            <strong>{{ $t('ayou.title') }}</strong>
            <span>{{ $t('ayou.subtitle') }}</span>
          </div>
          <button class="ayou-close" type="button" :aria-label="$t('ayou.close')" @click="open = false">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="m6 6 12 12M18 6 6 18" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
            </svg>
          </button>
        </header>

        <div ref="listRef" class="ayou-list">
          <div v-for="m in messages" :key="m.id" class="ayou-msg" :class="m.role">
            <p>{{ m.text }}</p>
            <div v-if="m.actions && m.actions.length" class="ayou-links">
              <button v-for="a in m.actions" :key="a" type="button" @click="goto(a)">
                {{ $t(ACTION_KEYS[a]) }}
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M7 17 17 7M9 7h8v8" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
            </div>
          </div>
          <div v-if="typing" class="ayou-msg assistant typing">
            <i></i><i></i><i></i>
          </div>
        </div>

        <div ref="chipsRef" class="ayou-chips" @wheel.prevent="onChipsWheel">
          <button v-for="id in chipTopics" :key="id" type="button" @click="ask($t(`ayou.faq.${id}.q`))">
            {{ $t(`ayou.faq.${id}.q`) }}
          </button>
        </div>

        <div class="ayou-composer">
          <input
            v-model="draft"
            type="text"
            :placeholder="$t('ayou.placeholder')"
            @keydown.enter="ask()"
          />
          <button class="ayou-send" type="button" :disabled="!draft.trim()" :aria-label="$t('classroom.send')" @click="ask()">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 19V6M6 12l6-6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
        </div>
      </section>
    </Transition>

    <button
      class="ayou-ball"
      :class="{ active: open, dragging, 'hint-right': hintOnRight }"
      :style="ballStyle"
      type="button"
      :title="$t('ayou.open')"
      :aria-label="$t('ayou.open')"
      :aria-expanded="open"
      @pointerdown="startDrag"
      @pointerenter="onHoverStart"
      @click="onBallClick"
      @dragstart.prevent
    >
      <AyouLive2D ref="live2dRef" class="ayou-ball-live" />
      <span class="ayou-hint">{{ $t('ayou.ballHint') }}</span>
    </button>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import AyouLive2D from '@/components/AyouLive2D.vue'
import ayouAvatar from '@/assets/xiaofeng-avatar.jpg'
import { helpChat } from '@/api'

const { t } = useI18n()
const router = useRouter()

const ACTION_ROUTES = { courseware: '/courses', teacher: '/teachers', prep: '/' }
const ACTION_KEYS = {
  courseware: 'ayou.actions.courseware',
  teacher: 'ayou.actions.teacher',
  prep: 'ayou.actions.prep'
}

const FAQ_TOPICS = ['start', 'courseware', 'flow', 'favorite', 'teacher', 'account', 'history', 'format']
const FAQ_VISIBLE_COUNT = 5
// 每次从全部常见问题里随机抽几个展示，避免每次进来都是同样的问题
function pickRandomTopics() {
  const pool = [...FAQ_TOPICS]
  const result = []
  const count = Math.min(FAQ_VISIBLE_COUNT, pool.length)
  for (let i = 0; i < count; i++) {
    const idx = Math.floor(Math.random() * pool.length)
    result.push(pool.splice(idx, 1)[0])
  }
  return result
}
const chipTopics = ref(pickRandomTopics())
const chipsRef = ref(null)

const open = ref(false)
const draft = ref('')
const typing = ref(false)
const listRef = ref(null)
let uid = 0

// ---------- 悬浮球拖拽与面板定位 ----------
const live2dRef = ref(null)
const BALL_SIZE = 108
const EDGE = 12
const PANEL_W = 400
const PANEL_H = 560
const PANEL_GAP = 14
const POS_KEY = 'sto_ayou_pos'

const ballPos = ref({ left: 0, top: 0 })
const panelStyle = ref({})
const dragging = ref(false)
const hintOnRight = computed(() => ballPos.value.left < 170)
const ballStyle = computed(() => ({
  left: `${ballPos.value.left}px`,
  top: `${ballPos.value.top}px`
}))

let dragState = null
let suppressClick = false

const clamp = (value, min, max) => Math.min(Math.max(value, min), Math.max(min, max))

function maxLeft() {
  return window.innerWidth - BALL_SIZE - EDGE
}

function maxTop() {
  return window.innerHeight - BALL_SIZE - EDGE
}

function restorePos() {
  const fallback = {
    left: window.innerWidth - 26 - BALL_SIZE,
    top: window.innerHeight - 26 - BALL_SIZE
  }
  try {
    const saved = JSON.parse(localStorage.getItem(POS_KEY) || 'null')
    if (saved && Number.isFinite(saved.left) && Number.isFinite(saved.top)) {
      ballPos.value = {
        left: clamp(saved.left, EDGE, maxLeft()),
        top: clamp(saved.top, EDGE, maxTop())
      }
      return
    }
  } catch (e) {
    // 本地记录损坏时回到默认位置
  }
  ballPos.value = fallback
}

function savePos() {
  localStorage.setItem(POS_KEY, JSON.stringify(ballPos.value))
}

function startDrag(event) {
  if (event.button !== undefined && event.button !== 0) return
  dragState = {
    startX: event.clientX,
    startY: event.clientY,
    left: ballPos.value.left,
    top: ballPos.value.top,
    moved: false
  }
  window.addEventListener('pointermove', onDragMove)
  window.addEventListener('pointerup', endDrag)
  window.addEventListener('pointercancel', endDrag)
}

function onDragMove(event) {
  if (!dragState) return
  const dx = event.clientX - dragState.startX
  const dy = event.clientY - dragState.startY
  // 小于 4px 视为点击，避免轻微抖动打断展开
  if (!dragState.moved && Math.hypot(dx, dy) < 4) return
  dragState.moved = true
  dragging.value = true
  ballPos.value = {
    left: clamp(dragState.left + dx, EDGE, maxLeft()),
    top: clamp(dragState.top + dy, EDGE, maxTop())
  }
}

function endDrag() {
  window.removeEventListener('pointermove', onDragMove)
  window.removeEventListener('pointerup', endDrag)
  window.removeEventListener('pointercancel', endDrag)
  if (dragState && dragState.moved) {
    suppressClick = true
    savePos()
    setTimeout(() => {
      suppressClick = false
    }, 0)
    if (open.value) placePanel()
  }
  dragging.value = false
  dragState = null
}

function onBallClick() {
  if (suppressClick) return
  togglePanel()
}

// 悬停时让阿优挥手打招呼
function onHoverStart() {
  live2dRef.value?.wave()
}

// 面板贴着悬浮球展开：优先在上方，空间不足时放下方或居中收进视口
function placePanel() {
  const width = Math.min(PANEL_W, window.innerWidth - EDGE * 2)
  const height = Math.min(PANEL_H, window.innerHeight - EDGE * 2)
  const left = clamp(ballPos.value.left + BALL_SIZE - width, EDGE, window.innerWidth - width - EDGE)
  let top = ballPos.value.top - height - PANEL_GAP
  if (top < EDGE) {
    const below = ballPos.value.top + BALL_SIZE + PANEL_GAP
    top = below + height <= window.innerHeight - EDGE
      ? below
      : clamp(ballPos.value.top + BALL_SIZE / 2 - height / 2, EDGE, window.innerHeight - height - EDGE)
  }
  panelStyle.value = {
    left: `${left}px`,
    top: `${top}px`,
    width: `${width}px`,
    height: `${height}px`
  }
}

function onResize() {
  ballPos.value = {
    left: clamp(ballPos.value.left, EDGE, maxLeft()),
    top: clamp(ballPos.value.top, EDGE, maxTop())
  }
  if (open.value) placePanel()
}

onMounted(() => {
  restorePos()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  window.removeEventListener('pointermove', onDragMove)
  window.removeEventListener('pointerup', endDrag)
  window.removeEventListener('pointercancel', endDrag)
})

function togglePanel() {
  if (!open.value) {
    placePanel()
    chipTopics.value = pickRandomTopics()
    live2dRef.value?.wave()
  }
  open.value = !open.value
}

// 悬停常见问题时，滚轮左右切换问题
function onChipsWheel(event) {
  const el = chipsRef.value
  if (!el) return
  el.scrollLeft += event.deltaY + event.deltaX
}

const messages = ref([{ id: ++uid, role: 'assistant', text: t('ayou.welcome') }])

async function scrollToBottom() {
  await nextTick()
  if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
}

// 按关键词匹配内置 FAQ，返回命中的主题 id
function matchTopicId(text) {
  const value = text.toLowerCase()
  let best = ''
  let bestScore = 0
  for (const id of FAQ_TOPICS) {
    const keywords = t(`ayou.faq.${id}.k`).split(',')
    const score = keywords.filter((word) => {
      const key = word.trim().toLowerCase()
      return key && value.includes(key)
    }).length
    if (score > bestScore) {
      best = id
      bestScore = score
    }
  }
  return best
}

// 接口不可用时的本地兜底：按关键词匹配内置 FAQ
function localAnswer(text) {
  const id = matchTopicId(text)
  return id ? t(`ayou.faq.${id}.a`) : t('ayou.fallback')
}

async function ask(text) {
  const content = String(text ?? draft.value).trim()
  if (!content || typing.value) return
  draft.value = ''
  open.value = true
  messages.value.push({ id: ++uid, role: 'user', text: content })
  scrollToBottom()
  typing.value = true
  try {
    const res = await helpChat({ question: content })
    const data = res.data || {}
    const answer = String(data.answer || '').trim() || localAnswer(content)
    const actions = Array.isArray(data.actions)
      ? data.actions.filter((id) => ACTION_ROUTES[id])
      : []
    messages.value.push({ id: ++uid, role: 'assistant', text: answer, actions })
  } catch (e) {
    messages.value.push({ id: ++uid, role: 'assistant', text: localAnswer(content) })
  } finally {
    typing.value = false
    scrollToBottom()
  }
}

function goto(id) {
  const path = ACTION_ROUTES[id]
  if (!path) return
  open.value = false
  router.push(path)
}
</script>

<style scoped>
.ayou-root {
  position: fixed;
  right: 0;
  bottom: 0;
  z-index: 2100;
  font-family: var(--sto-font);
}

.ayou-ball {
  position: fixed;
  left: 0;
  top: 0;
  width: 108px;
  height: 108px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  cursor: grab;
  touch-action: none;
  user-select: none;
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1);
  animation: ayou-ball-in 0.55s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.ayou-ball-live {
  display: block;
  width: 100%;
  height: 100%;
  pointer-events: none;
  filter: drop-shadow(0 6px 12px rgba(90, 70, 160, 0.22));
}

.ayou-ball:hover {
  transform: translateY(-2px) scale(1.05);
}

.ayou-ball.active {
  transform: scale(0.96);
}

.ayou-ball.dragging {
  cursor: grabbing;
  transform: scale(1.06);
}

@keyframes ayou-ball-in {
  from { opacity: 0; transform: scale(0.6) translateY(14px); }
  to { opacity: 1; transform: scale(1) translateY(0); }
}

.ayou-hint {
  position: absolute;
  right: calc(100% + 10px);
  top: 50%;
  transform: translateY(-50%);
  padding: 5px 10px;
  border-radius: 8px;
  background: rgba(28, 36, 56, 0.88);
  color: #fff;
  font-size: 11.5px;
  white-space: nowrap;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.18s ease;
}

.ayou-ball:hover .ayou-hint {
  opacity: 1;
}

/* 悬浮球被拖到左侧时，提示语改到右边，避免超出屏幕 */
.ayou-ball.hint-right .ayou-hint {
  right: auto;
  left: calc(100% + 10px);
}

.ayou-panel {
  position: fixed;
  display: flex;
  flex-direction: column;
  border-radius: 20px;
  overflow: hidden;
  background: #ffffff;
  border: 1px solid rgba(124, 92, 255, 0.2);
  box-shadow: 0 22px 55px rgba(22, 35, 59, 0.2), 0 6px 16px rgba(124, 92, 255, 0.14);
}

.ayou-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 18px;
  background: linear-gradient(135deg, #7c5cff 0%, #9b7dff 55%, #b8a4ff 100%);
  box-shadow: 0 3px 10px rgba(124, 92, 255, 0.28);
}

.ayou-avatar {
  flex: none;
  width: 38px;
  height: 38px;
  display: inline-flex;
  overflow: hidden;
  border-radius: 50%;
  box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.9), 0 3px 9px rgba(0, 0, 0, 0.2);
}

.ayou-avatar img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
}

.ayou-ident {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ayou-ident strong {
  font-size: 15px;
  color: #fff;
  letter-spacing: 0.3px;
}

.ayou-ident span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.85);
}

.ayou-close {
  flex: none;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.18);
  color: rgba(255, 255, 255, 0.9);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.ayou-close:hover {
  background: rgba(255, 255, 255, 0.32);
  color: #fff;
  transform: rotate(90deg);
}

.ayou-close svg {
  width: 14px;
  height: 14px;
}

.ayou-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 18px 16px 8px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  overscroll-behavior: contain;
}

.ayou-list::-webkit-scrollbar {
  width: 4px;
}

.ayou-list::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}

.ayou-msg {
  max-width: 88%;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.ayou-msg.user {
  align-self: flex-end;
  align-items: flex-end;
}

.ayou-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.ayou-links button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 7px 12px;
  border: 1px solid rgba(109, 74, 255, 0.28);
  border-radius: 999px;
  background: #fff;
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.ayou-links button:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
  transform: translateY(-1px);
}

.ayou-links svg {
  width: 13px;
  height: 13px;
}

.ayou-msg p {
  margin: 0;
  padding: 11px 14px;
  border-radius: 14px;
  font-size: 13.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.ayou-msg.assistant p {
  border-radius: 12px 12px 12px 4px;
  background: linear-gradient(135deg, #f5f2ff 0%, #ece6ff 100%);
  color: #2b3550;
  box-shadow: 0 2px 7px rgba(124, 92, 255, 0.1);
}

.ayou-msg.user p {
  border-radius: 12px 12px 4px 12px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.24);
}

.ayou-msg.typing {
  gap: 4px;
  padding: 10px 12px;
  width: fit-content;
  border-radius: 12px 12px 12px 4px;
  background: #f4f1ff;
}

.ayou-msg.typing i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #a997f2;
  animation: ayou-typing 1s ease-in-out infinite;
}

.ayou-msg.typing i:nth-child(2) {
  animation-delay: 0.16s;
}

.ayou-msg.typing i:nth-child(3) {
  animation-delay: 0.32s;
}

.ayou-chips {
  flex: none;
  display: flex;
  flex-wrap: nowrap;
  gap: 8px;
  padding: 10px 0 6px 16px;
  overflow-x: auto;
  scrollbar-width: none;
}

.ayou-chips::-webkit-scrollbar {
  display: none;
}

/* 末尾留白：滚动到最右边时，最后一个按钮不贴死边缘 */
.ayou-chips::after {
  content: '';
  flex: none;
  width: 18px;
}

.ayou-chips button {
  flex: none;
  padding: 6px 13px;
  border: 1px solid rgba(109, 74, 255, 0.2);
  border-radius: 999px;
  background: #f7f5ff;
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 12.5px;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, border-color 0.18s ease;
}

.ayou-chips button:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
}

.ayou-composer {
  flex: none;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 18px 16px;
}

.ayou-composer input {
  flex: 1;
  min-width: 0;
  height: 44px;
  padding: 0 14px;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 12px;
  background: #f5f6fb;
  font-family: var(--sto-font);
  font-size: 13.5px;
  color: var(--sto-text-dark);
  outline: none;
  transition: border-color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;
}

.ayou-composer input:focus {
  border-color: rgba(109, 74, 255, 0.5);
  background: #fff;
  box-shadow: 0 0 0 3px rgba(124, 92, 255, 0.12);
}

.ayou-send {
  flex: none;
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #8a6bff 0%, #6d4aff 100%);
  color: #fff;
  cursor: pointer;
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.ayou-send:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.ayou-send svg {
  width: 17px;
  height: 17px;
}

.ayou-panel-enter-active,
.ayou-panel-leave-active {
  transition: opacity 0.2s ease, transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1);
  transform-origin: bottom right;
}

.ayou-panel-enter-from,
.ayou-panel-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.96);
}

@keyframes ayou-typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.5;
  }
  30% {
    transform: translateY(-3px);
    opacity: 1;
  }
}

/* 深色主题 */
html[data-theme='dark'] .ayou-panel {
  background: linear-gradient(180deg, #182342 0%, #131c31 100%);
  border-color: rgba(124, 92, 255, 0.24);
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.6);
}

html[data-theme='dark'] .ayou-head {
  background: linear-gradient(135deg, #5b3fd6 0%, #7c5cff 60%, #9b7dff 100%);
}

html[data-theme='dark'] .ayou-msg.assistant p,
html[data-theme='dark'] .ayou-msg.typing {
  background: rgba(255, 255, 255, 0.07);
  color: #dbe4f5;
}

html[data-theme='dark'] .ayou-links button {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.4);
  color: var(--sto-primary-light);
}

html[data-theme='dark'] .ayou-links button:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
}

html[data-theme='dark'] .ayou-chips button {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.3);
  color: var(--sto-primary-light);
}

html[data-theme='dark'] .ayou-composer input {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.12);
  color: #e7edf9;
}

html[data-theme='dark'] .ayou-composer input:focus {
  background: rgba(255, 255, 255, 0.1);
}

@media (prefers-reduced-motion: reduce) {
  .ayou-msg.typing i {
    animation: none;
  }
}
</style>
