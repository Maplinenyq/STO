<template>
  <div class="classroom">
    <AmbientBackground :variants="['aurora', 'mesh']" :interval="16000" />

    <!-- ===== 顶栏 ===== -->
    <header class="topbar">
      <div class="tb-left">
        <button class="icon-btn" type="button" :title="$t('classroom.back')" @click="leave">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M15 5 8 12l7 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </button>
        <div class="tb-meta">
          <h1 class="tb-title">{{ title }}</h1>
          <p class="tb-sub">{{ $t('classroom.pageIndicator', { page: pageNo, total: total || '–' }) }}</p>
        </div>
      </div>

      <div class="tb-right">
        <span class="live-pill"><i class="live-dot"></i>{{ $t('classroom.online') }}</span>
        <span class="tb-chip">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M4 5h7v14H4zM13 5h7v14h-7z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
          </svg>
          {{ $t('classroom.slideSync') }}
        </span>
        <!-- 编辑 / 上课 模式切换 -->
        <div class="mode-switch" role="tablist" :aria-label="$t('classroom.modeAria')">
          <button
            type="button"
            role="tab"
            :aria-selected="mode === 'edit'"
            :class="{ on: mode === 'edit' }"
            @click="mode = 'edit'"
          >
            {{ $t('classroom.editMode') }}
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="mode === 'class'"
            :class="{ on: mode === 'class' }"
            @click="mode = 'class'"
          >
            {{ $t('classroom.classMode') }}
          </button>
        </div>
        <button class="ghost-btn" type="button" @click="leave">{{ $t('classroom.exitClass') }}</button>
      </div>
    </header>

    <!-- ===== 主体 ===== -->
    <main class="stage">
      <!-- 左：编辑模式为对话，上课模式为数字教师形象 -->
      <section v-if="mode === 'edit'" class="chat-panel">
        <header class="chat-head">
          <div class="teacher-orb small" :class="{ speaking: speaking }">
            <img v-if="teacherAvatar" :src="teacherAvatar" alt="" class="orb-img" />
            <span v-else class="orb-core">AI</span>
            <span class="orb-ring"></span>
          </div>
          <div class="chat-ident">
            <strong>{{ $t('classroom.aiTeacher', { name: teacherName }) }}</strong>
            <span>{{ speaking ? $t('classroom.speaking') : $t('classroom.askHint') }}</span>
          </div>
        </header>

        <div ref="listRef" class="chat-list">
          <div v-for="m in messages" :key="m.id" class="msg" :class="m.role">
            <template v-if="m.role === 'user'">
              <div class="bubble user-bubble">{{ m.text }}</div>
            </template>

            <template v-else>
              <div class="ai-block">
                <div class="ai-meta">
                  <span class="ai-dot"></span>
                  {{ $t('classroom.thought', { page: m.page || pageNo }) }}
                </div>
                <div class="ai-card">
                  <p class="ai-text">
                    {{ m.text }}<span v-if="m.streaming" class="caret"></span>
                  </p>
                  <div v-if="m.options && m.options.length && !m.streaming" class="ai-options">
                    <button
                      v-for="opt in m.options"
                      :key="opt"
                      class="opt-chip"
                      type="button"
                      @click="quickAsk(opt)"
                    >
                      {{ opt }}
                    </button>
                  </div>
                </div>
              </div>
            </template>
          </div>

          <div v-if="thinking" class="msg assistant">
            <div class="think-row">
              <span class="think-dot"></span>
              <span class="think-text">{{ $t('classroom.thinking') }}</span>
              <span class="think-dots"><i></i><i></i><i></i></span>
            </div>
          </div>
        </div>

        <div class="composer">
          <textarea
            v-model="draft"
            rows="1"
            :placeholder="$t('classroom.composerPlaceholder')"
            @keydown.enter.exact.prevent="send()"
          ></textarea>
          <div class="composer-bar">
            <div class="composer-tools">
              <button class="tool-btn" type="button" :title="$t('pager.prev')" @click="prevPage">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M14 6l-6 6 6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
              <button class="tool-btn" type="button" :title="$t('pager.next')" @click="nextPage">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M10 6l6 6-6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
              <span class="tool-hint">{{ $t('classroom.toolHint') }}</span>
            </div>
            <button class="send-btn" type="button" :disabled="!draft.trim() || thinking" @click="send()">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M12 19V6M6 12l6-6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>
        </div>
      </section>

      <!-- 上课模式：左侧虚拟教师形象 -->
      <section v-else class="teacher-stage">
        <div class="ts-glow glow-a"></div>
        <div class="ts-glow glow-b"></div>

        <header class="ts-head">
          <strong class="ts-teacher-name">{{ teacherName }}</strong>
          <span class="live-pill"><i class="live-dot"></i>{{ speaking ? $t('classroom.speakingStatus') : $t('classroom.onlineStatus') }}</span>
        </header>

        <div class="ts-figure" :class="{ speaking }">
          <Live2DTeacher
            v-if="isLive2D"
            :key="modelUrl"
            :model-url="modelUrl"
            :speaking="speaking"
          />
          <div v-else class="ts-portrait">
            <img v-if="teacherAvatar" :src="teacherAvatar" :alt="teacherName" />
            <div v-else class="portrait-fallback">{{ teacherName.slice(0, 1) }}</div>
          </div>
        </div>

        <div class="ts-caption">
          <span class="cap-bar"></span>
          <p>{{ latestTeacherText }}</p>
        </div>

        <div class="ts-tags">
          <span>{{ $t('classroom.tagVoice') }}</span>
          <span>{{ $t('classroom.tagQA') }}</span>
          <span>{{ $t('classroom.tagQuiz') }}</span>
        </div>
        <p class="ts-credit">{{ isLive2D ? $t('classroom.creditLive2d') : $t('classroom.creditAi') }}</p>
      </section>

      <!-- 右：课件 + 讲稿/课堂互动 -->
      <section class="board">
        <div class="slide-panel">
          <div class="slide-stage" :class="{ loading: imgLoading }">
            <Transition name="slide-fade" mode="out-in">
              <div v-if="currentUrl" :key="pageNo" class="slide-frame">
                <img class="slide-img" :src="currentUrl" :alt="$t('classroom.slideAlt', { n: pageNo })" />
              </div>
              <div v-else class="slide-holder">
                <div v-if="imgLoading" class="slide-skeleton"></div>
                <p v-else>{{ $t('classroom.slidePreparing') }}</p>
              </div>
            </Transition>

            <!-- 左右翻页按钮，占用两侧留白，不遮挡课件 -->
            <button class="slide-arrow prev" type="button" :disabled="pageNo <= 1" :title="$t('pager.prev')" @click="prevPage">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M14 6l-6 6 6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button class="slide-arrow next" type="button" :disabled="pageNo >= (total || 1)" :title="$t('pager.next')" @click="nextPage">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M10 6l6 6-6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>

            <div class="progress-line">
              <span :style="{ width: progress + '%' }"></span>
            </div>
          </div>
        </div>

        <div v-if="mode === 'edit'" class="script-panel">
          <header class="script-head">
            <strong>{{ $t('classroom.scriptTitle') }}</strong>
            <span>{{ $t('classroom.scriptSub') }}</span>
          </header>
          <div class="script-track">
            <button
              v-for="card in scriptCards"
              :key="card.page"
              class="script-card"
              :class="{ active: card.page === pageNo }"
              type="button"
              @click="goPage(card.page)"
            >
              <span class="script-idx">{{ String(card.page).padStart(2, '0') }}</span>
              <span class="script-title">{{ card.title }}</span>
              <span class="script-text">{{ card.text }}</span>
            </button>
          </div>
        </div>

        <!-- 上课模式：教师与学生互动聊天 -->
        <div v-else class="class-chat">
          <header class="cc-head">
            <strong>{{ $t('classroom.interactionTitle') }}</strong>
            <span>{{ $t('classroom.interactionSub') }}</span>
          </header>

          <div ref="classListRef" class="cc-list">
            <div v-for="m in messages" :key="m.id" class="cc-msg" :class="m.role">
              <template v-if="m.role === 'assistant'">
                <div class="cc-avatar">
                  <img v-if="teacherAvatar" :src="teacherAvatar" :alt="teacherName" class="cc-avatar-img" />
                  <span v-else>AI</span>
                </div>
                <div class="cc-body">
                  <div class="cc-name">{{ teacherName }}</div>
                  <div class="cc-bubble">
                    <p>
                      {{ m.text }}<span v-if="m.streaming" class="caret"></span>
                    </p>
                    <button class="cc-play" type="button" :title="$t('classroom.playVoice')">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M8 5.5v13l11-6.5-11-6.5Z" fill="currentColor" />
                      </svg>
                    </button>
                  </div>
                  <div v-if="m.options && m.options.length && !m.streaming" class="ai-options">
                    <button
                      v-for="opt in m.options"
                      :key="opt"
                      class="opt-chip"
                      type="button"
                      @click="quickAsk(opt)"
                    >
                      {{ opt }}
                    </button>
                  </div>
                </div>
              </template>

              <template v-else>
                <div class="cc-bubble me">{{ m.text }}</div>
              </template>
            </div>

            <div v-if="thinking" class="cc-thinking">
              <span class="think-dot"></span>
              {{ $t('classroom.thinkingName', { name: teacherName }) }}<span class="think-dots"><i></i><i></i><i></i></span>
            </div>
          </div>

          <div class="cc-input">
            <input
              v-model="draft"
              type="text"
              :placeholder="$t('classroom.askPlaceholder', { name: teacherName })"
              @keydown.enter.prevent="send()"
            />
            <button type="button" :disabled="!draft.trim() || thinking" @click="send()">{{ $t('classroom.send') }}</button>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import AmbientBackground from '@/components/AmbientBackground.vue'
import Live2DTeacher from '@/components/Live2DTeacher.vue'
import { getCourseware, getTeacherPreference } from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const userStore = useUserStore()

// 当前学生选择的教师；未选择时回退到默认数字教师
const teacher = ref(null)
const teacherName = computed(() => teacher.value?.name || '陈数')
const teacherAvatar = computed(() => teacher.value?.avatarUrl || '')
const isLive2D = computed(() => (teacher.value?.modelType || 'live2d') === 'live2d')
const modelUrl = computed(() => teacher.value?.live2dModel || '/live2d/shizuku/shizuku.model.json')
const teacherGreeting = computed(
  () => teacher.value?.greeting || t('classroom.greetingDefault', { name: teacherName.value })
)

async function loadTeacherPreference() {
  try {
    const res = await getTeacherPreference()
    teacher.value = res.data || null
  } catch (e) {
    teacher.value = null
  }
}

const cw = ref(null)
const total = ref(0)
const pageNo = ref(1)
// edit：编辑模式；class：上课模式
const mode = ref('edit')
const title = computed(() => {
  const name = cw.value?.fileName || String(route.query.title || t('classroom.defaultTitle'))
  return name.replace(/\.[^.]+$/, '')
})

/* ---------- 页图 ---------- */
const slideUrls = reactive({})
const imgLoading = ref(false)
const pending = new Set()

const currentUrl = computed(() => slideUrls[pageNo.value] || '')
const progress = computed(() => {
  if (!total.value) return 0
  return Math.round((pageNo.value / total.value) * 100)
})

async function fetchBlob(page) {
  const headers = {}
  if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
  const resp = await fetch(`/api/coursewares/${cw.value.id}/slides/${page}`, { headers })
  if (!resp.ok) throw new Error('HTTP ' + resp.status)
  return resp.blob()
}

async function ensureSlide(page) {
  if (!cw.value?.id || page < 1 || page > (total.value || 1)) return
  if (slideUrls[page] || pending.has(page)) return
  pending.add(page)
  try {
    const blob = await fetchBlob(page)
    slideUrls[page] = URL.createObjectURL(blob)
  } finally {
    pending.delete(page)
  }
}

async function showPage(page) {
  if (!cw.value?.id) return
  imgLoading.value = !slideUrls[page]
  try {
    await ensureSlide(page)
  } catch (e) {
    ElMessage.error(t('classroom.loadFailed'))
  } finally {
    if (pageNo.value === page) imgLoading.value = false
  }
  // 预取相邻页
  ensureSlide(page + 1).catch(() => {})
  ensureSlide(page - 1).catch(() => {})
}

function goPage(page) {
  const next = Math.min(Math.max(1, page), total.value || 1)
  if (next !== pageNo.value) pageNo.value = next
}

function prevPage() {
  goPage(pageNo.value - 1)
}

function nextPage() {
  goPage(pageNo.value + 1)
}

watch(pageNo, (page) => showPage(page))
// 切换模式后，让新出现的对话列表也滚动到最新
watch(mode, () => scrollToBottom())

/* ---------- 对话 ---------- */
let uid = 0
const messages = ref([])
const draft = ref('')
const thinking = ref(false)
const listRef = ref(null)
const classListRef = ref(null)
let streamTimer = null
const streamingCount = ref(0)

const speaking = computed(() => thinking.value || streamingCount.value > 0)

// 左侧数字教师下方展示最新一句讲解
const latestTeacherText = computed(() => {
  const last = [...messages.value].reverse().find((m) => m.role === 'assistant' && m.text)
  if (last) return last.text
  return t('classroom.startLine')
})

const PAGE_NOTES = computed(() => [
  { title: t('classroom.note1Title'), line: t('classroom.note1Line') },
  { title: t('classroom.note2Title'), line: t('classroom.note2Line') },
  { title: t('classroom.note3Title'), line: t('classroom.note3Line') },
  { title: t('classroom.note4Title'), line: t('classroom.note4Line') }
])

const scriptCards = computed(() => {
  const count = Math.min(total.value || 1, 8)
  const notes = PAGE_NOTES.value
  return Array.from({ length: count }, (_, i) => ({
    page: i + 1,
    title: notes[i % notes.length].title,
    text: notes[i % notes.length].line
  }))
})

function seedMessages() {
  messages.value = [
    {
      id: ++uid,
      role: 'assistant',
      page: 1,
      text: teacherGreeting.value,
      options: [t('classroom.optionHighlights'), t('classroom.optionOutline'), t('classroom.optionQuiz')],
      streaming: false
    }
  ]
}

async function scrollToBottom() {
  await nextTick()
  ;[listRef.value, classListRef.value].forEach((el) => {
    if (el) el.scrollTop = el.scrollHeight
  })
}

function buildReply(question) {
  const page = pageNo.value
  const notes = PAGE_NOTES.value
  const note = notes[(page - 1) % notes.length]
  if (/下一页|翻页|下一张/.test(question)) {
    const target = Math.min(page + 1, total.value || page + 1)
    if (target !== page) {
      goPage(target)
      return {
        text: t('classroom.replyNext', { page: target, line: notes[(target - 1) % notes.length].line }),
        options: [t('classroom.optionExplainCode'), t('classroom.optionExample'), t('classroom.optionQuiz')]
      }
    }
    return { text: t('classroom.replyLast'), options: [t('classroom.optionFirstPage'), t('classroom.optionQuiz')] }
  }
  if (/练习|题目|测验/.test(question)) {
    return {
      text: t('classroom.replyQuiz', { page }),
      options: [t('classroom.optionRight'), t('classroom.optionUnsure'), t('classroom.optionHarder')]
    }
  }
  if (/结构|梳理|目录|大纲/.test(question)) {
    return {
      text: t('classroom.replyOutline', { page, title: note.title, line: note.line }),
      options: [t('classroom.optionFromStart'), t('classroom.optionKeyPoints'), t('classroom.optionQuiz')]
    }
  }
  return {
    text: t('classroom.replyDefault', { page, title: note.title, line: note.line }),
    options: [t('classroom.optionSmaller'), t('classroom.optionNewExample'), t('classroom.optionQuiz')]
  }
}

function streamReply(msg, full) {
  let i = 0
  streamingCount.value++
  clearInterval(streamTimer)
  streamTimer = setInterval(() => {
    i += 2
    msg.text = full.slice(0, i)
    scrollToBottom()
    if (i >= full.length) {
      clearInterval(streamTimer)
      msg.text = full
      msg.streaming = false
      streamingCount.value = Math.max(0, streamingCount.value - 1)
      scrollToBottom()
    }
  }, 24)
}

function send(text) {
  const content = (text ?? draft.value).trim()
  if (!content || thinking.value) return
  draft.value = ''
  messages.value.push({ id: ++uid, role: 'user', text: content })
  scrollToBottom()

  thinking.value = true
  setTimeout(() => {
    thinking.value = false
    const reply = buildReply(content)
    const msg = {
      id: ++uid,
      role: 'assistant',
      page: pageNo.value,
      text: '',
      options: reply.options,
      streaming: true
    }
    messages.value.push(msg)
    scrollToBottom()
    streamReply(msg, reply.text)
  }, 900)
}

function quickAsk(option) {
  send(option)
}

/* ---------- 生命周期 ---------- */
function onKeydown(event) {
  const tag = (event.target?.tagName || '').toLowerCase()
  if (tag === 'textarea' || tag === 'input') return
  if (event.key === 'ArrowLeft') prevPage()
  if (event.key === 'ArrowRight') nextPage()
}

function leave() {
  // 返回来时的页面；直接打开课堂时兜底回首页
  if (window.history.state?.back) {
    router.back()
  } else {
    router.push('/')
  }
}

onMounted(async () => {
  await loadTeacherPreference()
  seedMessages()
  await scrollToBottom()
  window.addEventListener('keydown', onKeydown)

  try {
    const res = await getCourseware(route.params.id)
    cw.value = res.data
    total.value = res.data?.slideCount || 0
    if (!total.value) ElMessage.warning(t('classroom.parsing'))
  } catch (e) {
    // 详情失败时仍保留聊天界面
  }
  showPage(1)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  clearInterval(streamTimer)
  Object.values(slideUrls).forEach((url) => URL.revokeObjectURL(url))
})
</script>

<style scoped>
.classroom {
  position: relative;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #f3f5fb;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
}

/* ===== 顶栏 ===== */
.topbar {
  position: relative;
  z-index: 4;
  height: 48px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: nowrap;
  gap: 12px;
  padding: 0 14px;
  background: rgba(255, 255, 255, 0.82);
  border-bottom: 1px solid rgba(22, 35, 59, 0.06);
  backdrop-filter: blur(16px);
}
.tb-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.icon-btn {
  width: 34px;
  height: 34px;
  flex: none;
  display: grid;
  place-items: center;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 50%;
  background: #fff;
  color: var(--sto-text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
}
.icon-btn svg {
  width: 17px;
  height: 17px;
}
.icon-btn:hover {
  color: var(--sto-primary);
  border-color: rgba(109, 74, 255, 0.28);
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.12);
}
.tb-meta {
  min-width: 0;
}
.tb-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.01em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tb-sub {
  margin: 2px 0 0;
  font-size: 11px;
  color: var(--sto-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tb-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}
.live-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 11px;
  border-radius: 999px;
  background: rgba(34, 197, 94, 0.1);
  color: #15803d;
  font-size: 11px;
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.5);
  animation: pulse-dot 2s infinite;
}
.tb-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 999px;
  background: #f2f0ff;
  color: var(--sto-primary);
  font-size: 11px;
}
.tb-chip svg {
  width: 13px;
  height: 13px;
}
.ghost-btn {
  padding: 7px 15px;
  border: 1px solid rgba(22, 35, 59, 0.1);
  border-radius: 999px;
  background: #fff;
  color: var(--sto-text-secondary);
  font-family: var(--sto-font);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.ghost-btn:hover {
  color: var(--sto-primary);
  border-color: rgba(109, 74, 255, 0.3);
}

/* ===== 主体 ===== */
.stage {
  position: relative;
  z-index: 2;
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 460px minmax(0, 1fr);
  gap: 8px;
  padding: 8px 12px 10px;
}

/* ===== 聊天 ===== */
.chat-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(22, 35, 59, 0.06);
  border-radius: 20px;
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
  overflow: hidden;
  animation: panel-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.chat-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 14px 16px;
  border-bottom: 1px solid rgba(22, 35, 59, 0.06);
}
.chat-ident {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.chat-ident strong {
  font-size: 12.5px;
  font-weight: 600;
}
.chat-ident span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.chat-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 14px 10px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  scroll-behavior: smooth;
}
.chat-list::-webkit-scrollbar {
  width: 5px;
}
.chat-list::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}
.msg {
  animation: msg-in 0.32s ease both;
}
.msg.user {
  display: flex;
  justify-content: flex-end;
}
.user-bubble {
  max-width: 82%;
  padding: 10px 14px;
  border-radius: 16px 16px 4px 16px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-size: 12.5px;
  line-height: 1.6;
  box-shadow: 0 8px 20px rgba(109, 74, 255, 0.24);
}
.ai-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0 2px 7px;
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.ai-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
}
.ai-card {
  padding: 12px 14px;
  border: 1px solid rgba(22, 35, 59, 0.07);
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 8px 22px rgba(22, 35, 59, 0.05);
}
.ai-text {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.75;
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
.ai-options {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 11px;
}
.opt-chip {
  padding: 6px 11px;
  border: 1px solid rgba(109, 74, 255, 0.16);
  border-radius: 999px;
  background: #f7f5ff;
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.18s ease;
}
.opt-chip:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
  transform: translateY(-1px);
}
.think-row {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 13px;
  border-radius: 999px;
  background: #f6f7fb;
  color: var(--sto-text-secondary);
  font-size: 11px;
}
.think-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
}
.think-dots {
  display: inline-flex;
  gap: 3px;
}
.think-dots i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #9aa6bb;
  animation: dot-bounce 1.1s infinite;
}
.think-dots i:nth-child(2) {
  animation-delay: 0.15s;
}
.think-dots i:nth-child(3) {
  animation-delay: 0.3s;
}

/* ===== 输入区 ===== */
.composer {
  flex: none;
  margin: 0 12px 12px;
  padding: 10px 12px 8px;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 10px 26px rgba(22, 35, 59, 0.06);
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}
.composer:focus-within {
  border-color: rgba(109, 74, 255, 0.32);
  box-shadow: 0 12px 30px rgba(109, 74, 255, 0.1);
}
.composer textarea {
  width: 100%;
  min-height: 42px;
  max-height: 96px;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  font-size: 12.5px;
  line-height: 1.7;
}
.composer textarea::placeholder {
  color: #9aa6bb;
}
.composer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.composer-tools {
  display: flex;
  align-items: center;
  gap: 4px;
}
.tool-btn {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #8a97ab;
  cursor: pointer;
  transition: all 0.18s ease;
}
.tool-btn svg {
  width: 15px;
  height: 15px;
}
.tool-btn:hover {
  background: #f2f0ff;
  color: var(--sto-primary);
}
.tool-hint {
  margin-left: 4px;
  font-size: 10px;
  color: #9aa6bb;
}
.send-btn {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  cursor: pointer;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.28);
  transition: all 0.2s ease;
}
.send-btn svg {
  width: 16px;
  height: 16px;
}
.send-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(109, 74, 255, 0.36);
}
.send-btn:disabled {
  opacity: 0.4;
  cursor: default;
  box-shadow: none;
}

/* ===== 右侧 ===== */
.board {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-height: 0;
  min-width: 0;
}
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
  animation: panel-in 0.66s 0.06s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.slide-stage {
  position: relative;
  flex: 1;
  min-height: 0;
  display: grid;
  place-items: center;
  /* 去掉上下内边距，课件上下填满；左右留出翻页按钮的空间 */
  padding: 0 56px;
  border-radius: 14px;
  background: #fff;
  overflow: hidden;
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
.slide-skeleton {
  width: 78%;
  aspect-ratio: 16 / 9;
  border-radius: 10px;
  background: linear-gradient(100deg, #eef1f8 20%, #f9fafd 40%, #eef1f8 60%);
  background-size: 200% 100%;
  animation: shimmer 1.4s linear infinite;
}
.teacher-orb {
  position: relative;
  width: 44px;
  height: 44px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #c7b8ff, #7c5cff 55%, #4c2fd6 100%);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.32);
}
.teacher-orb.small {
  width: 36px;
  height: 36px;
}
.orb-core {
  position: relative;
  z-index: 1;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.04em;
}
.teacher-orb.small .orb-core {
  font-size: 10.5px;
}
.orb-img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
  object-position: top center;
}
.orb-ring {
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  border: 1px solid rgba(109, 74, 255, 0.35);
  animation: ring-breathe 3.2s ease-in-out infinite;
}
.teacher-orb.speaking .orb-ring {
  border-color: rgba(109, 74, 255, 0.65);
  animation-duration: 1.4s;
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

/* ===== 讲稿 ===== */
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
  animation: panel-in 0.7s 0.12s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.script-head {
  flex: none;
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding-bottom: 10px;
}
.script-head strong {
  font-family: var(--sto-font-display);
  font-size: 13px;
  font-weight: 600;
}
.script-head span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.script-track {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 12px;
  overflow-x: auto;
  padding: 2px 2px 6px;
}
.script-track::-webkit-scrollbar {
  height: 5px;
}
.script-track::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}
.script-card {
  flex: none;
  width: 208px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 12px 14px;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 14px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: all 0.22s ease;
}
.script-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 26px rgba(22, 35, 59, 0.09);
}
.script-card.active {
  border-color: rgba(109, 74, 255, 0.45);
  box-shadow: 0 14px 30px rgba(109, 74, 255, 0.14);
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

/* ===== 模式切换 ===== */
.mode-switch {
  display: inline-flex;
  padding: 3px;
  border-radius: 999px;
  background: #f1f3fa;
  border: 1px solid rgba(22, 35, 59, 0.06);
}
.mode-switch button {
  width: 72px;
  padding: 5px 0;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--sto-text-secondary);
  font-family: var(--sto-font);
  font-size: 11px;
  text-align: center;
  cursor: pointer;
  transition: all 0.22s ease;
}
.mode-switch button.on {
  background: #fff;
  color: var(--sto-primary);
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(22, 35, 59, 0.1);
}

/* ===== 上课模式：数字教师舞台 ===== */
.teacher-stage {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 20px 18px;
  border-radius: 20px;
  background: linear-gradient(165deg, #fbfaff 0%, #f3f0ff 48%, #eef3ff 100%);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
  overflow: hidden;
  animation: panel-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.ts-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(46px);
  opacity: 0.55;
  pointer-events: none;
}
.glow-a {
  width: 260px;
  height: 260px;
  top: -70px;
  right: -80px;
  background: #cbbcff;
}
.glow-b {
  width: 240px;
  height: 240px;
  bottom: -80px;
  left: -70px;
  background: #bcd2ff;
}
.ts-head {
  position: relative;
  z-index: 1;
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.ts-teacher-name {
  font-family: var(--sto-font-display);
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--sto-text-dark);
}
.ts-figure {
  position: relative;
  z-index: 1;
  margin-top: 6px;
  width: 100%;
  flex: 1;
  min-height: 0;
}
.ts-portrait {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
.ts-portrait img {
  height: 100%;
  width: auto;
  max-width: 100%;
  object-fit: contain;
  object-position: bottom center;
  border-radius: 18px;
  box-shadow: 0 18px 42px rgba(22, 35, 59, 0.16);
}
.portrait-fallback {
  width: 120px;
  height: 120px;
  display: grid;
  place-items: center;
  margin-bottom: 40px;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #d6caff, #7c5cff 58%, #4b2cc9 100%);
  box-shadow: 0 20px 44px rgba(109, 74, 255, 0.34);
  color: #fff;
  font-family: var(--sto-font-display);
  font-size: 40px;
}
.ts-caption {
  position: relative;
  z-index: 1;
  width: 100%;
  margin-top: 12px;
  padding: 12px 14px;
  display: flex;
  gap: 9px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(109, 74, 255, 0.14);
  backdrop-filter: blur(8px);
}
.cap-bar {
  flex: none;
  width: 3px;
  border-radius: 999px;
  background: linear-gradient(180deg, #7c5cff, #a78bfa);
}
.ts-caption p {
  margin: 0;
  font-size: 11px;
  line-height: 1.7;
  color: #3c4a66;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.ts-tags {
  position: relative;
  z-index: 1;
  margin-top: auto;
  padding-top: 18px;
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  justify-content: center;
}
.ts-tags span {
  padding: 5px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(22, 35, 59, 0.06);
  font-size: 10px;
  color: var(--sto-text-secondary);
}
.ts-credit {
  position: relative;
  z-index: 1;
  margin: 8px 0 0;
  font-size: 9px;
  letter-spacing: 0.04em;
  color: #a6b0c3;
}

/* ===== 上课模式：课堂互动 ===== */
.class-chat {
  flex: none;
  /* 与编辑模式的讲稿面板同高，切换模式时课件区域不跳动 */
  height: 208px;
  display: flex;
  flex-direction: column;
  padding: 12px 16px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(22, 35, 59, 0.06);
  box-shadow: 0 18px 48px rgba(22, 35, 59, 0.07);
  animation: panel-in 0.7s 0.1s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.cc-head {
  flex: none;
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding-bottom: 8px;
}
.cc-head strong {
  font-family: var(--sto-font-display);
  font-size: 13px;
  font-weight: 600;
}
.cc-head span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.cc-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 2px 6px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  scroll-behavior: smooth;
}
.cc-list::-webkit-scrollbar {
  width: 5px;
}
.cc-list::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}
.cc-msg {
  display: flex;
  gap: 9px;
  animation: msg-in 0.3s ease both;
}
.cc-msg.user {
  justify-content: flex-end;
}
.cc-avatar {
  width: 28px;
  height: 28px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #cbbcff, #7c5cff 60%, #4b2cc9 100%);
  box-shadow: 0 6px 14px rgba(109, 74, 255, 0.3);
  color: #fff;
  font-size: 9.5px;
  font-weight: 700;
  overflow: hidden;
}
.cc-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: top center;
}
.cc-body {
  max-width: 76%;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.cc-name {
  font-size: 10px;
  color: var(--sto-text-secondary);
}
.cc-bubble {
  position: relative;
  padding: 9px 12px;
  border-radius: 12px 12px 12px 4px;
  background: #f7f8fc;
  border: 1px solid rgba(22, 35, 59, 0.06);
}
.cc-bubble p {
  margin: 0;
  padding-right: 20px;
  font-size: 11.5px;
  line-height: 1.7;
  color: #24324a;
  white-space: pre-wrap;
}
.cc-bubble.me {
  max-width: 76%;
  padding: 9px 13px;
  border: none;
  border-radius: 12px 12px 4px 12px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-size: 11.5px;
  line-height: 1.6;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.2);
}
.cc-play {
  position: absolute;
  right: 7px;
  bottom: 5px;
  width: 18px;
  height: 18px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: #fff;
  color: var(--sto-primary);
  box-shadow: 0 3px 8px rgba(22, 35, 59, 0.14);
  cursor: pointer;
}
.cc-play svg {
  width: 10px;
  height: 10px;
}
.cc-thinking {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 4px;
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
.cc-input {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  padding: 5px 5px 5px 14px;
  border: 1px solid rgba(22, 35, 59, 0.08);
  border-radius: 999px;
  background: #fff;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}
.cc-input:focus-within {
  border-color: rgba(109, 74, 255, 0.32);
  box-shadow: 0 8px 20px rgba(109, 74, 255, 0.08);
}
.cc-input input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-family: var(--sto-font);
  font-size: 11.5px;
  color: var(--sto-text-dark);
}
.cc-input input::placeholder {
  color: #9aa6bb;
}
.cc-input button {
  flex: none;
  padding: 6px 14px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-family: var(--sto-font);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.cc-input button:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 6px 14px rgba(109, 74, 255, 0.28);
}
.cc-input button:disabled {
  opacity: 0.4;
  cursor: default;
}

/* ===== 动效 ===== */
.slide-fade-enter-active {
  transition: opacity 0.28s ease, transform 0.28s ease;
}
.slide-fade-leave-active {
  transition: opacity 0.18s ease;
}
.slide-fade-enter-from {
  opacity: 0;
  transform: scale(0.985);
}
.slide-fade-leave-to {
  opacity: 0;
}
@keyframes panel-in {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}
@keyframes msg-in {
  from {
    opacity: 0;
    transform: translateY(8px);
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
@keyframes pulse-dot {
  0% {
    box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.45);
  }
  70% {
    box-shadow: 0 0 0 6px rgba(34, 197, 94, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(34, 197, 94, 0);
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
@keyframes ring-breathe {
  0%,
  100% {
    transform: scale(1);
    opacity: 0.5;
  }
  50% {
    transform: scale(1.08);
    opacity: 0.9;
  }
}
@keyframes breathe {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.04);
  }
}
@keyframes wave {
  0%,
  100% {
    height: 4px;
  }
  50% {
    height: 11px;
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
  .stage {
    grid-template-columns: 360px minmax(0, 1fr);
  }
  .tb-chip {
    display: none;
  }
  .mode-switch button {
    padding: 5px 9px;
  }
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
@media (max-width: 900px) {
  .live-pill {
    display: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .chat-panel,
  .slide-panel,
  .script-panel,
  .teacher-stage,
  .class-chat,
  .msg,
  .live-dot,
  .orb-ring,
  .figure-ring,
  .figure-orb,
  .wave i,
  .figure-wave i,
  .slide-skeleton {
    animation: none;
  }
  .slide-fade-enter-active,
  .slide-fade-leave-active {
    transition: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .classroom {
  background: var(--sto-bg);
}

html[data-theme='dark'] .topbar {
  background: rgba(13, 20, 36, 0.86);
  border-bottom-color: rgba(255, 255, 255, 0.07);
}
html[data-theme='dark'] .icon-btn,
html[data-theme='dark'] .ghost-btn {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.12);
  color: var(--sto-text-secondary);
}
html[data-theme='dark'] .icon-btn:hover,
html[data-theme='dark'] .ghost-btn:hover {
  border-color: rgba(124, 92, 255, 0.45);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .tb-chip {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .live-pill {
  background: rgba(34, 197, 94, 0.16);
  color: #6ee7a8;
}

/* 面板与卡片 */
html[data-theme='dark'] .chat-panel,
html[data-theme='dark'] .slide-panel,
html[data-theme='dark'] .script-panel,
html[data-theme='dark'] .class-chat {
  background: rgba(20, 29, 48, 0.92);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .chat-head {
  border-bottom-color: rgba(255, 255, 255, 0.07);
}
html[data-theme='dark'] .ai-card,
html[data-theme='dark'] .script-card,
html[data-theme='dark'] .composer,
html[data-theme='dark'] .cc-input {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.09);
}
html[data-theme='dark'] .ai-card {
  box-shadow: none;
}
html[data-theme='dark'] .ai-text,
html[data-theme='dark'] .cc-bubble p {
  color: var(--sto-text);
}
html[data-theme='dark'] .opt-chip {
  background: rgba(124, 92, 255, 0.14);
}
html[data-theme='dark'] .think-row {
  background: rgba(255, 255, 255, 0.06);
}
html[data-theme='dark'] .composer:focus-within,
html[data-theme='dark'] .cc-input:focus-within {
  border-color: rgba(124, 92, 255, 0.5);
}
html[data-theme='dark'] .composer textarea::placeholder,
html[data-theme='dark'] .cc-input input::placeholder {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .tool-btn {
  color: var(--sto-text-muted);
}
html[data-theme='dark'] .tool-btn:hover {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .tool-hint {
  color: var(--sto-text-faint);
}

/* 课件区与讲稿 */
html[data-theme='dark'] .slide-stage {
  background: #0b1322;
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
html[data-theme='dark'] .script-card {
  background: rgba(255, 255, 255, 0.04);
}
html[data-theme='dark'] .script-card.active {
  background: linear-gradient(180deg, rgba(124, 92, 255, 0.2), rgba(255, 255, 255, 0.04));
}
html[data-theme='dark'] .script-idx {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .script-track::-webkit-scrollbar-thumb,
html[data-theme='dark'] .chat-list::-webkit-scrollbar-thumb,
html[data-theme='dark'] .cc-list::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.18);
}

/* 模式切换 */
html[data-theme='dark'] .mode-switch {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .mode-switch button.on {
  background: rgba(255, 255, 255, 0.14);
  color: var(--sto-primary-light);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}

/* 数字教师舞台 */
html[data-theme='dark'] .teacher-stage {
  background: linear-gradient(165deg, #141d32 0%, #171e35 48%, #121a2c 100%);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .glow-a {
  background: #6d4aff;
  opacity: 0.3;
}
html[data-theme='dark'] .glow-b {
  background: #3b6bd6;
  opacity: 0.24;
}
html[data-theme='dark'] .ts-caption {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.24);
}
html[data-theme='dark'] .ts-caption p {
  color: var(--sto-text);
}
html[data-theme='dark'] .ts-tags span {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .ts-credit {
  color: var(--sto-text-faint);
}

/* 课堂互动 */
html[data-theme='dark'] .cc-bubble {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
}
html[data-theme='dark'] .cc-bubble.me {
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  border-color: transparent;
  color: #fff;
}
html[data-theme='dark'] .cc-play {
  background: rgba(255, 255, 255, 0.14);
  color: var(--sto-primary-light);
}
</style>
