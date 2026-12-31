<template>
  <div class="classroom">
    <!-- 单页编辑 -->
    <BaseDialog v-model="slideEditOpen" :title="$t('classroom.editPage')" :description="$t('classroom.editPageTip')" width="480px">
      <textarea v-model="slideEditText" class="slide-edit-input" rows="4" :placeholder="$t('classroom.editPagePlaceholder')"></textarea>
      <template #footer>
        <button class="dialog-btn" type="button" @click="slideEditOpen = false">{{ $t('classroom.editCancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" @click="confirmSlideEdit">{{ $t('classroom.editConfirm') }}</button>
      </template>
    </BaseDialog>

    <!-- 在当前页之后新增相关的一页：与单页编辑同款弹窗 -->
    <BaseDialog v-model="slideInsertOpen" :title="$t('classroom.addPage')" :description="$t('classroom.addPageTip')" width="480px">
      <textarea v-model="slideInsertText" class="slide-edit-input" rows="4" :placeholder="$t('classroom.addPagePlaceholder')"></textarea>
      <template #footer>
        <button class="dialog-btn" type="button" @click="slideInsertOpen = false">{{ $t('classroom.editCancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" @click="confirmSlideInsert">{{ $t('classroom.addConfirm') }}</button>
      </template>
    </BaseDialog>

    <!-- 删除某一页 -->
    <BaseDialog v-model="slideDeleteOpen" :title="$t('classroom.deletePage')" :description="$t('classroom.deletePageConfirm', { n: slideDeleteTarget })" width="420px">
      <template #footer>
        <button class="dialog-btn" type="button" @click="slideDeleteOpen = false">{{ $t('classroom.editCancel') }}</button>
        <button class="dialog-btn dialog-btn--danger" type="button" @click="confirmSlideDelete">{{ $t('classroom.deleteConfirm') }}</button>
      </template>
    </BaseDialog>

    <!-- 撤回提问 -->
    <BaseDialog v-model="withdrawOpen" :title="$t('classroom.withdraw')" :description="$t('classroom.withdrawConfirm')" width="420px">
      <template #footer>
        <button class="dialog-btn" type="button" @click="withdrawOpen = false">{{ $t('classroom.editCancel') }}</button>
        <button class="dialog-btn dialog-btn--danger" type="button" @click="confirmWithdraw">{{ $t('classroom.deleteConfirm') }}</button>
      </template>
    </BaseDialog>

    <!-- ===== 主体 ===== -->
    <main class="stage">
      <!-- 左：编辑模式为对话，上课模式为数字教师形象；两个视图对向水平滑动切换 -->
      <Transition :name="'view-' + viewDir">
      <section v-if="mode === 'edit'" key="edit-left" class="chat-panel view-left">
        <header class="chat-head">
          <div class="teacher-orb small" :class="{ speaking: speaking }">
            <img :src="chatAvatar" alt="" class="orb-img ayou-orb" />
            <span class="orb-ring"></span>
          </div>
          <div class="chat-ident">
            <strong>{{ chatHeadLabel }} · {{ title }}</strong>
            <span>{{ headerHint }}</span>
          </div>
          <div class="chat-actions">
            <ModeSwitch v-model="mode" compact />
            <button class="icon-btn" type="button" :title="$t('classroom.exitClass')" :aria-label="$t('classroom.exitClass')" @click="leave">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M15 5 8 12l7 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>
        </header>

        <div ref="listRef" class="chat-list">
          <ChatMessage
            v-for="m in messages"
            :key="m.id"
            :m="m"
            :meta="metaText(m)"
            :elapsed="elapsed"
            :covers="recommendCovers"
            :selected-teacher-id="teacher?.id ?? null"
            @edit-user="editUserMessage(m)"
            @withdraw-user="withdrawUserMessage(m)"
            @copy="copyMessage(m)"
            @regenerate="regenerateMessage(m)"
            @quick-ask="quickAsk"
            @pick-course="pickRecommendCourseware"
            @pick-teacher="pickRecommendTeacher"
            @switch-class="goLearningPage"
          />

          <div v-if="thinking" class="msg assistant thinking-msg">
            <div class="think-row">
              <span class="think-dot"></span>
              <span class="think-text">{{ $t('classroom.thinking') }}</span>
              <span class="think-dots"><i></i><i></i><i></i></span>
            </div>
          </div>
        </div>

        <ChatComposer v-model="draft" :thinking="thinking" @send="send()" @draft-input="onDraftInput" />
      </section>

      <!-- 上课模式：左侧虚拟教师形象 -->
      <TeacherStage
        v-else
        key="class-left"
        class="view-left"
        :mode="mode"
        :teacher-avatar="teacherAvatar"
        :teacher-name="teacherName"
        :speaking="speaking"
        :title="title"
        :is-live2d="isLive2D"
        :model-url="modelUrl"
        :latest-text="latestTeacherText"
        @update:mode="mode = $event"
        @exit="leave"
      />
      </Transition>

      <!-- 右：课件 + 讲稿/课堂互动 -->
      <section class="board">
        <DeckPreview
          :url="currentUrl"
          :total="total"
          :page-no="pageNo"
          :preparing="deckPreparing"
          :editing-page="editingPage"
          :deleting-page="deletingPage"
          :inserting-page="insertingPage"
          :elapsed="elapsed"
          :loading="imgLoading"
          :is-search-mode="isSearchMode"
          @prev="prevPage"
          @next="nextPage"
        />

        <div class="board-bottom">
          <Transition :name="'view-' + viewDir">
            <ScriptPanel
              v-if="mode === 'edit'"
              key="edit-right"
              v-model="scriptMode"
              :cards="scriptCards"
              :page-no="pageNo"
              :preparing="deckPreparing"
              :beats="lectureBeats"
              :active-beat-id="activeBeatId"
              :lecture-loading="lectureLoading"
              :opening-text="teacherGreeting"
              @go-page="goPage"
              @edit-page="editSlidePage"
              @add-page="insertSlidePage"
              @delete-page="deleteSlidePage"
              @select-beat="selectLectureBeat"
            />

            <!-- 上课模式：PPT 下方展示讲课流程，点击节点跳转对应页 -->
            <LectureFlow
              v-else
              key="class-right"
              :beats="lectureBeats"
              :active-beat-id="activeBeatId"
              :loading="lectureLoading"
              :opening-text="teacherGreeting"
              @select-beat="selectLectureBeat"
            />
          </Transition>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import BaseDialog from '@/components/BaseDialog.vue'
import { ElMessage } from 'element-plus'
import ayouAvatar from '@/assets/ayou-avatar.jpg'
import { bindPrepContext, generateCourseware, getCourseware, getLectureFlow, prepareLectureFlow, getPrepConversation, getTeacher, getTeacherList, getTeacherPreference, prepTitle, recommendCoursewares, rollbackPrepConversation, searchCoursewares, setTeacherPreference } from '@/api'
import { useUserStore } from '@/stores/user'
import { useTheme } from '@/composables/useTheme'
import ModeSwitch from '@/components/classroom/ModeSwitch.vue'
import ChatMessage from '@/components/classroom/ChatMessage.vue'
import ChatComposer from '@/components/classroom/ChatComposer.vue'
import DeckPreview from '@/components/classroom/DeckPreview.vue'
import LectureFlow from '@/components/classroom/LectureFlow.vue'
import ScriptPanel from '@/components/classroom/ScriptPanel.vue'
import TeacherStage from '@/components/classroom/TeacherStage.vue'
import { coursewareTitle } from '@/utils/courseware'
import { localizeTeacherGreeting, localizeTeacherName, localizeTeacherTags } from '@/utils/teacherText'

const route = useRoute()
const router = useRouter()
const { t, locale } = useI18n()
const userStore = useUserStore()
const { isDark } = useTheme()

// 当前学生选择的教师；未选择时回退到默认数字教师
const teacher = ref(null)
const teacherName = computed(() => localizeTeacherName(teacher.value?.name || '小枫', locale.value))
const teacherAvatar = computed(() => teacher.value?.avatarUrl || '')
// 编辑模式头部是备课助教阿优，与上课时的数字教师不是同一位
const chatAvatar = ayouAvatar
const isLive2D = computed(() => (teacher.value?.modelType || 'live2d') === 'live2d')
const modelUrl = computed(() => teacher.value?.live2dModel || '/live2d/shizuku/shizuku.model.json')
const teacherGreeting = computed(
  () => localizeTeacherGreeting(teacher.value?.greeting, locale.value)
    || t('classroom.greetingDefault', { name: teacherName.value })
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

/* ---------- 新建课程：对话式引导 ---------- */
const isNewCourse = route.params.id === 'new'
// 从首页历史对话进入时沿用原有会话，否则生成新的会话标识
const existingConversationId = String(route.query.conversationId || '').trim()
const prepConversationId =
  existingConversationId || `prep-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
// 首页选择：prep=智能备课，chat=智能搜索
const homeMode = computed(() => (route.query.mode === 'chat' ? 'chat' : 'prep'))
const isPrepMode = computed(() => homeMode.value === 'prep')
// 历史对话记录的是搜索场景时，强制走智能搜索界面
const forceSearchMode = ref(false)
const isSearchMode = computed(
  () => forceSearchMode.value || (isNewCourse && homeMode.value === 'chat')
)
// 备课 / 智能搜索都走后端流式对话
const streamsPrep = computed(() => isPrepMode.value || isSearchMode.value)
// 从课件进入的备课：先对话确认是否解析课件，再生成上课内容
const isCoursewarePrep = computed(() => isPrepMode.value && route.params.id !== 'new')
const coursewareName = computed(() => cw.value?.fileName || String(route.query.title || ''))

// 底部统计：技能 / 知识库调用次数
const skillCalls = ref(0)
const kbCalls = ref(0)
// AI 概括出的对话标题；生成完成前先用首页输入的主题
const aiTitle = ref('')
// edit：编辑模式；class：上课模式
const mode = ref('edit')
// 模式切换方向：next=去上课（滑块往右），prev=回编辑（滑块往左）
// 两个视图据此一左一右对向滑动
const viewDir = ref('next')
watch(mode, (v) => { viewDir.value = v === 'class' ? 'next' : 'prev' })
const title = computed(() => {
  if (aiTitle.value) return aiTitle.value
  // 智能搜索时标题保持用户搜索的内容，选中课件后也不被课件名覆盖
  if (isSearchMode.value) {
    return String(route.query.title || t('classroom.defaultTitle')).replace(/\.[^.]+$/, '')
  }
  const cwTitle = cw.value ? coursewareTitle(cw.value) : ''
  if (cwTitle) return cwTitle
  return String(route.query.title || t('classroom.defaultTitle')).replace(/\.[^.]+$/, '')
})
// 用户输入的原始主题（不经过 AI 概括）：生成课件时用它，避免短标题把主题泛化
const rawTopic = computed(() => {
  const raw = String(route.query.title || cw.value?.fileName || '').trim()
  const cleaned = raw.replace(/\.[^.]+$/, '')
  return cleaned || t('classroom.defaultTitle')
})

/* ---------- 页图 ---------- */
const slideUrls = reactive({})
// 搜索结果卡片使用的课件封面（第 1 页）
const recommendCovers = reactive({})
// 当前推荐的老师：姓名 + 性格标签会一起传给后端，供 AI 按性格推荐
const recommendedTeachers = ref([])
// 全部启用老师：等学生说完偏好后，再按性格标签挑 2 位展示
const allTeachers = ref([])
const imgLoading = ref(false)
const pending = new Set()

const currentUrl = computed(() => slideUrls[pageNo.value] || '')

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
  // 生成骨架期间不向后端取图：新页页图尚未生成，避免 404 与「加载失败」提示
  if (editingPage.value === page || deletingPage.value === page || insertingPage.value === page) return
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
let streamTimer = null
const streamingCount = ref(0)

const speaking = computed(() => thinking.value || streamingCount.value > 0)
const headerHint = computed(() => {
  if (speaking.value) return t('classroom.speaking')
  if (isSearchMode.value) return t('classroom.searchHint')
  return isPrepMode.value ? t('classroom.prepHint') : t('classroom.askHint')
})

// 顶部标题按首页选择的模式区分
const chatHeadLabel = computed(() => {
  if (isSearchMode.value) return t('home.chatWithSto')
  if (isPrepMode.value) return t('home.prep')
  if (isNewCourse) return t('home.chatWithSto')
  return t('classroom.topicLabel')
})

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

const slideTitles = ref([])
// 课堂流程：按页 note 生成的讲解段，页面切换时自动高亮对应组
const lecture = ref({ beats: [] })
const lectureLoading = ref(false)
// 是否已经回复阿优确认开始解析（或从已解析的历史会话恢复），未解析前不展示流程
const lectureStarted = ref(false)
let lectureRequestSeq = 0
const lectureBeats = computed(() => Array.isArray(lecture.value?.beats) ? lecture.value.beats : [])
const activeBeatId = computed(() => {
  const beat = lectureBeats.value.find((item) => Number(item.page) === pageNo.value)
  return beat?.id || ''
})
// 右侧下方卡片：编辑课件 / 课件讲稿 两种模式
const scriptMode = ref('edit')

async function loadLecture(coursewareId) {
  if (!coursewareId) {
    lectureRequestSeq += 1
    lecture.value = { beats: [] }
    lectureLoading.value = false
    return
  }
  const seq = ++lectureRequestSeq
  lectureLoading.value = true
  try {
    const res = await getLectureFlow(coursewareId)
    if (seq !== lectureRequestSeq) return
    const data = res?.data || { beats: [] }
    lecture.value = data
    lectureStarted.value = Array.isArray(data?.beats) && data.beats.length > 0
  } catch (e) {
    if (seq === lectureRequestSeq) {
      lecture.value = { beats: [] }
      lectureStarted.value = false
    }
  } finally {
    if (seq === lectureRequestSeq) lectureLoading.value = false
  }
}

/**
 * 开始解析课件：调用后端按当前 deck 构建课堂流程。
 * 用户确认解析时提示失败；历史恢复、课件编辑后的后台刷新则静默处理。
 */
async function prepareLecture(coursewareId, { silent = false } = {}) {
  if (!coursewareId) return null
  const seq = ++lectureRequestSeq
  lectureLoading.value = true
  try {
    const res = await prepareLectureFlow(coursewareId)
    if (seq !== lectureRequestSeq) return null
    const data = res?.data || { beats: [] }
    lecture.value = data
    lectureStarted.value = true
    return data
  } catch (e) {
    if (seq === lectureRequestSeq) {
      if (!silent) ElMessage.error(t('classroom.lecturePrepareFailed'))
    }
    return null
  } finally {
    if (seq === lectureRequestSeq) lectureLoading.value = false
  }
}

function selectLectureBeat(beat) {
  const page = Number(beat?.page)
  if (Number.isFinite(page) && page > 0) goPage(page)
}
// 正在生成课件：右侧上下两块都铺过场动画，不再显示静态占位
const deckPreparing = ref(false)
// 正在被 AI 改写的那一页；生成期间该页显示骨架动画，其余页保持原样
const editingPage = ref(0)
// 删除已改为乐观更新，不再需要过场动画；保留状态供异常回退时复用
const deletingPage = ref(0)
// 正在新增的那一页（当前页之后插入，因此是 page + 1）
const insertingPage = ref(0)
// 撤回提问确认
const withdrawOpen = ref(false)
const withdrawTarget = ref(null)
// 正在「重新编辑」的用户消息 id，回车发送时替换掉原来那一轮
const editingUserId = ref(null)
// 单页编辑 / 删除弹窗
const slideEditOpen = ref(false)
const slideEditTarget = ref(0)
const slideEditText = ref('')
const slideDeleteOpen = ref(false)
const slideDeleteTarget = ref(0)
// 在当前页之后新增一页：与编辑弹窗同款，补充方向可留空
const slideInsertOpen = ref(false)
const slideInsertTarget = ref(0)
const slideInsertText = ref('')

// 生成中计时：等待时给出「已用时 N 秒」，比一直转圈更有反馈
const elapsed = ref(0)
let elapsedTimer = null
watch([thinking, deckPreparing, editingPage, deletingPage, insertingPage], (states) => {
  const busy = Boolean(states[0] || states[1] || states[2] || states[3] || states[4])
  if (busy && !elapsedTimer) {
    elapsed.value = 0
    elapsedTimer = setInterval(() => {
      elapsed.value += 1
    }, 1000)
  } else if (!busy && elapsedTimer) {
    clearInterval(elapsedTimer)
    elapsedTimer = null
  }
})
onBeforeUnmount(() => {
  if (elapsedTimer) {
    clearInterval(elapsedTimer)
    elapsedTimer = null
  }
})

const scriptCards = computed(() => {
  // 只显示课件真实的每页标题；还没生成课件时留空，由空状态占位
  return slideTitles.value.map((item, i) => ({
    page: Number(item.page) || i + 1,
    title: item.title || t('classroom.slideUntitled', { n: i + 1 }),
    text: ''
  }))
})

function seedMessages() {
  if (streamsPrep.value) {
    messages.value = []
    return
  }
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
  if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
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

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'

function createAssistantMessage() {
  const msg = {
    id: ++uid,
    role: 'assistant',
    page: pageNo.value,
    text: '',
    options: [],
    streaming: true,
    // 这一轮自己的技能 / 知识库调用次数，历史回放时由后端返回
    skills: 0,
    kbCalls: 0,
    steps: []
  }
  messages.value.push(msg)
  scrollToBottom()
  // 必须返回数组里的响应式代理，直接改原始对象不会触发渲染
  return messages.value[messages.value.length - 1]
}

// 每条气泡显示本轮自己的调用次数，避免所有历史气泡跟着全局计数一起变
function msgSkills(m) {
  return typeof m.skills === 'number' ? m.skills : skillCalls.value
}

function msgKnowledge(m) {
  return typeof m.kbCalls === 'number' ? m.kbCalls : kbCalls.value
}

// 有耗时的轮次显示「技能调用 X 次 · 工具调用 Y 次 · 耗时 Z 秒」
// 技能调用取后端 stats 事件回传的真实 skills 次数；工具调用保持原来的技能 + 知识库总数
function metaLabel(m) {
  const skills = msgSkills(m)
  const tools = skills + msgKnowledge(m)
  const seconds = m.duration || 0
  return seconds > 0
    ? t('classroom.callStatsWithTime', { skills, tools, seconds })
    : t('classroom.callStats', { skills, tools })
}

// 气泡顶部的状态说明：搜索场景 / 备课场景 / 本地课件
function metaText(m) {
  if (isSearchMode.value) return t('classroom.searchMeta')
  if (streamsPrep.value) return metaLabel(m)
  return t('classroom.thought', { page: m.page || pageNo.value })
}

// 当前会话关联的课件：已加载取详情 id，否则用路由里的课件 id
function activeCoursewareId() {
  const rid = route.params.id
  if (rid && rid !== 'new') return Number(rid)
  return cw.value?.id || null
}

async function streamPrep(question, msg) {
  const headers = { 'Content-Type': 'application/json', 'Accept-Language': locale.value }
  if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
  const resp = await fetch(`${API_BASE}/chat/prep/stream`, {
    method: 'POST',
    headers,
    body: JSON.stringify({
      conversationId: prepConversationId,
      topic: rawTopic.value,
      question,
      title: aiTitle.value || title.value,
      coursewareName: isCoursewarePrep.value ? coursewareName.value : null,
      courseId: isCoursewarePrep.value ? (cw.value?.courseId || null) : null,
      pageNo: pageNo.value,
      totalPages: total.value || null,
      coursewareId: activeCoursewareId(),
      scene: isSearchMode.value ? 'search' : null,
      teacherOptions: isSearchMode.value ? buildTeacherOptions() : null
    })
  })
  if (!resp.ok || !resp.body) throw new Error('HTTP ' + resp.status)

  const reader = resp.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let started = false
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    let idx
    while ((idx = buffer.indexOf('\n\n')) >= 0) {
      const raw = buffer.slice(0, idx)
      buffer = buffer.slice(idx + 2)
      let event = 'message'
      let data = ''
      raw.split(/\r?\n/).forEach((line) => {
        if (line.startsWith('event:')) event = line.slice(6).trim()
        else if (line.startsWith('data:')) data += line.slice(5).trim()
      })
      if (!data) continue
      let payload
      try {
        payload = JSON.parse(data)
      } catch {
        continue
      }
      if (event === 'delta') {
        if (!started) {
          started = true
          thinking.value = false
        }
        msg.text += payload.content || ''
        scrollToBottom()
        // 网络可能一次送来多段，逐段让出渲染帧，避免文字整段瞬间跳出
        await new Promise((resolve) => setTimeout(resolve, 12))
      } else if (event === 'suggestions') {
        msg.options = payload.items || []
      } else if (event === 'page') {
        const target = Number(payload.page || 0)
        if (target > 0) goPage(target)
      } else if (event === 'stats') {
        const s = Number(payload.skills || 0)
        const k = Number(payload.knowledge || 0)
        skillCalls.value += s
        kbCalls.value += k
        msg.skills = (msg.skills || 0) + s
        msg.kbCalls = (msg.kbCalls || 0) + k
      } else if (event === 'step') {
        if (!Array.isArray(msg.steps)) msg.steps = []
        const index = msg.steps.findIndex((item) => item && item.id === payload.id)
        if (index >= 0) {
          msg.steps.splice(index, 1, { ...msg.steps[index], ...payload })
        } else {
          msg.steps.push(payload)
        }
      } else if (event === 'steps') {
        if (Array.isArray(payload.items)) msg.steps = payload.items
      } else if (event === 'generate') {
        // 学生已确认生成：等这句话说完后再触发，避免文字和进度气泡抢屏
        msg.needsGenerate = true
        msg.generateTopic = payload.topic || rawTopic.value
      } else if (event === 'parse') {
        // 课件入口：学生回复阿优「开始解析课件」后，由后端通知开始解析课堂流程
        msg.needsParse = true
        msg.parseCoursewareId = Number(payload.coursewareId) || null
      } else if (event === 'error' && !msg.text) {
        msg.text = t('prepGuide.fallbackQuestion')
      }
    }
  }
  msg.streaming = false
  if (!msg.text) msg.text = t('prepGuide.fallbackQuestion')
  scrollToBottom()
}

async function loadPrepTitle() {
  const topic = String(route.query.title || '').trim()
  if (!topic) return
  try {
    const res = await prepTitle({ topic })
    if (res.data?.title) aiTitle.value = res.data.title
  } catch (e) {
    // 标题概括失败时保留首页输入的主题
  }
}

async function startPrepGuide() {
  thinking.value = true
  const msg = createAssistantMessage()
  // 课件入口先由阿优助教确认是否开始解析课件
  const question = isCoursewarePrep.value
    ? t('prepGuide.coursewareStartPrompt')
    : t('prepGuide.startPrompt')
  try {
    // 技能 / 知识库调用次数由后端工具调用后通过 stats 事件回传
    await streamPrep(question, msg)
  } catch (e) {
    msg.streaming = false
    if (!msg.text) msg.text = t('prepGuide.fallbackQuestion')
    ElMessage.error(t('prepGuide.aiUnavailable'))
  } finally {
    thinking.value = false
    scrollToBottom()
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

async function send(text) {
  const content = (text ?? draft.value).trim()
  if (!content || thinking.value) return
  // 从「重新编辑」进入时先撤回原来那一轮，避免重复提问
  if (editingUserId.value) {
    const target = messages.value.find((item) => item.id === editingUserId.value)
    editingUserId.value = null
    if (target) await removeUserRound(target)
  }
  draft.value = ''
  messages.value.push({ id: ++uid, role: 'user', text: content })
  scrollToBottom()
  await answerQuestion(content)
}

async function answerQuestion(content) {
  if (streamsPrep.value) {
    thinking.value = true
    // 学生说完老师偏好后，先定好老师；等回复文字结束再弹出卡片
    const teacherCards = isSearchMode.value ? resolveTeacherCards(content) : null
    const msg = createAssistantMessage()
    try {
      // 技能 / 知识库调用次数由后端工具调用后通过 stats 事件回传
      await streamPrep(content, msg)
    } catch (e) {
      msg.streaming = false
      if (!msg.text) msg.text = t('prepGuide.fallbackQuestion')
      ElMessage.error(t('prepGuide.aiUnavailable'))
    } finally {
      thinking.value = false
    }
    if (teacherCards && teacherCards.length) {
      msg.teachers = teacherCards
    }
    scrollToBottom()
    if (msg.needsGenerate) {
      await startGenerate(msg)
    } else if (msg.needsParse) {
      await startParseCourseware(msg)
    }
    return
  }

  thinking.value = true
  setTimeout(() => {
    thinking.value = false
    const reply = buildReply(content)
    const msg = createAssistantMessage()
    msg.options = reply.options
    streamReply(msg, reply.text)
  }, 900)
}

// 学生确认生成后：复用同一条助手气泡（不新开一条），先切成带动画的「生成中」，
// 出片后在同一气泡里引导「继续调整 / 开始解析课件」，
// 页图由解析管线异步渲染，就绪后再把气泡更新为就绪态
async function startGenerate(trigger) {
  const msg = trigger || createAssistantMessage()
  msg.streaming = false
  msg.generating = true
  msg.options = []
  msg.text = t('classroom.generating')
  // 标记这一轮生成过课件，重新回复时要连带清掉
  msg.generated = true
  deckPreparing.value = true
  // 生成课件本身算一次工具调用，点击即计入，生成过程中就能看到
  skillCalls.value += 1
  msg.skills = (msg.skills || 0) + 1
  scrollToBottom()
  try {
    const res = await generateCourseware({
      conversationId: prepConversationId,
      topic: trigger?.generateTopic || rawTopic.value,
      title: aiTitle.value || title.value,
      preferDark: isDark.value
    })
    const id = res?.data?.id
    if (!id) throw new Error('no courseware id')
    // 课件文件已被新内容覆盖，清掉旧页图缓存，等渲染完成后重新拉
    Object.values(slideUrls).forEach((url) => URL.revokeObjectURL(url))
    Object.keys(slideUrls).forEach((key) => delete slideUrls[key])
    pending.clear()
    // 记录并回写这一轮的调用次数与耗时
    msg.duration = elapsed.value
    reportStats(1, elapsed.value)
    msg.generating = false
    msg.text = t('classroom.generated')
    msg.options = [t('classroom.optContinueEdit'), t('classroom.optParseCourseware')]
    scrollToBottom()
    pollGeneratedCourseware(id, msg)
  } catch (e) {
    msg.generating = false
    msg.text = t('classroom.generateFailed')
    deckPreparing.value = false
    // 生成失败回退这次工具调用计数
    skillCalls.value = Math.max(0, skillCalls.value - 1)
    msg.skills = Math.max(0, (msg.skills || 0) - 1)
    scrollToBottom()
  }
}

// 后台轮询页图渲染进度：就绪后自动展示，完成后更新气泡
async function pollGeneratedCourseware(id, msg) {
  for (let i = 0; i < 60; i++) {
    await new Promise((resolve) => setTimeout(resolve, 1200))
    try {
      const detail = (await getCourseware(id))?.data
      if (!detail) continue
      if (detail.status === 'READY' && detail.slideCount) {
        applyCourseware(detail)
        await bindPrepContext(prepConversationId, {
          coursewareId: id,
          title: aiTitle.value || title.value,
          topic: rawTopic.value
        })
        // 本次确认生成后，课件解析产物（讲课流程）随之就绪
        await prepareLecture(id, { silent: true })
        if (msg.text === t('classroom.generated')) {
          msg.text = t('classroom.generatedReady', { n: detail.slideCount })
          scrollToBottom()
        }
        return
      }
      if (detail.status === 'FAILED') {
        if (!msg.streaming) msg.text = t('classroom.generateFailed')
        deckPreparing.value = false
        return
      }
    } catch (e) {
      // 轮询单次失败忽略，继续下一轮
    }
  }
  deckPreparing.value = false
}

// 课件入口：学生在对话里回复「开始解析课件」后，开始解析并生成课堂流程
async function startParseCourseware(trigger) {
  const msg = trigger || createAssistantMessage()
  const id = Number(msg.parseCoursewareId) || activeCoursewareId() || cw.value?.id
  if (!id) {
    msg.text = t('classroom.lecturePrepareFailed')
    return
  }
  const flow = await prepareLecture(id, { silent: true })
  if (flow) {
    msg.text = t('classroom.lecturePrepared')
    msg.options = []
  } else {
    msg.text = t('classroom.lecturePrepareFailed')
    ElMessage.error(t('classroom.lecturePrepareFailed'))
  }
  scrollToBottom()
}

function quickAsk(option) {
  send(option)
}

/* ---------- AI 回复操作：复制 / 重新回复 ---------- */
async function copyMessage(m) {
  try {
    await navigator.clipboard.writeText(m.text || '')
    ElMessage.success(t('classroom.copied'))
  } catch (e) {
    ElMessage.warning(t('classroom.copied'))
  }
}

async function regenerateMessage(m) {
  if (m.streaming || thinking.value) return
  const index = messages.value.findIndex((item) => item.id === m.id)
  const prev = index > 0 ? messages.value[index - 1] : null
  if (!prev || prev.role !== 'user') return
  const question = prev.text
  messages.value.splice(index, 1)
  scrollToBottom()
  // 移除后端的上一轮问答，再重新生成，避免记忆里出现重复提问
  if (streamsPrep.value) {
    try {
      await rollbackPrepConversation(prepConversationId, 2)
    } catch (e) {
      // 后端撤回失败时仍允许前端重新生成
    }
  }
  await answerQuestion(question)
}

/* ---------- 学生消息：悬停显示编辑 / 撤回 ---------- */
async function removeUserRound(m) {
  const index = messages.value.findIndex((item) => item.id === m.id)
  if (index < 0) return
  const next = messages.value[index + 1]
  const count = next && next.role === 'assistant' ? 2 : 1
  messages.value.splice(index, count)
  scrollToBottom()
  if (streamsPrep.value) {
    try {
      await rollbackPrepConversation(prepConversationId, count)
    } catch (e) {
      // 后端撤回失败不影响当前界面
    }
  }
}

async function withdrawUserMessage(m) {
  if (!m) return
  withdrawTarget.value = m
  withdrawOpen.value = true
}

async function confirmWithdraw() {
  const m = withdrawTarget.value
  withdrawOpen.value = false
  withdrawTarget.value = null
  if (m) await removeUserRound(m)
}

// 重新编辑：只把原问题回填输入框，用户按回车才重新发送
async function editUserMessage(m) {
  if (!m) return
  draft.value = m.text
  editingUserId.value = m.id
}

// 清空输入框视为放弃重新编辑，避免下一次发送误删原对话
function onDraftInput() {
  if (!draft.value.trim()) editingUserId.value = null
}

/* ---------- 智能搜索：开场白 + 推荐卡片 ---------- */
// 把老师名单的姓名和性格标签整理成提示词上下文
function buildTeacherOptions() {
  const pool = recommendedTeachers.value.length ? recommendedTeachers.value : allTeachers.value
  return pool
    .filter((item) => item?.name)
    .map((item) => {
      const tags = localizeTeacherTags(item.tags, locale.value).join('、').trim()
      return `- ${localizeTeacherName(item.name, locale.value)}：${tags || '风格温和'}`
    })
    .join('\n')
}

// 把课件展示到右侧大屏并翻到第一页
function applyCourseware(data) {
  if (!data?.id) return
  // 切换课件时清掉上一份课件的页图缓存，否则右侧会一直显示旧课件
  if (cw.value?.id !== data.id) {
    Object.values(slideUrls).forEach((url) => URL.revokeObjectURL(url))
    Object.keys(slideUrls).forEach((key) => delete slideUrls[key])
    pending.clear()
    imgLoading.value = false
  }
  cw.value = data
  total.value = data.slideCount || 0
  pageNo.value = 1
  showPage(1)
  deckPreparing.value = false
  slideTitles.value = []
  loadOutline(data.id)
  loadLecture(data.id)
}

// 拉取每页标题，供右侧讲稿栏显示真实页标题
async function loadOutline(coursewareId) {
  try {
    const headers = {}
    if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
    const resp = await fetch(`/api/coursewares/${coursewareId}/outline`, { headers })
    if (!resp.ok) return
    const body = await resp.json()
    if (cw.value?.id === coursewareId) {
      slideTitles.value = Array.isArray(body?.data) ? body.data : []
    }
  } catch (e) {
    // 没有清单时保持通用讲稿
  }
}

// 单页编辑 / 删除：重写整份 pptx 后等页图重新渲染再刷新
async function slideApi(url, options = {}) {
  const headers = { 'Accept-Language': locale.value, ...(options.headers || {}) }
  if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
  const resp = await fetch(url, { ...options, headers })
  if (!resp.ok) {
    const text = await resp.text().catch(() => '')
    throw new Error(text || 'HTTP ' + resp.status)
  }
  return resp.json()
}

// 重新回复生成过课件的那一轮时，先把旧课件删掉并清空右侧预览
async function clearGeneratedCourseware() {
  const id = cw.value?.id
  if (!id) return
  try {
    await slideApi(`/api/coursewares/${id}`, { method: 'DELETE' })
  } catch (e) {
    // 课件可能已被删除，忽略继续
  }
  Object.values(slideUrls).forEach((url) => URL.revokeObjectURL(url))
  Object.keys(slideUrls).forEach((key) => delete slideUrls[key])
  pending.clear()
  cw.value = null
  total.value = 0
  pageNo.value = 1
  slideTitles.value = []
  lectureRequestSeq += 1
  lecture.value = { beats: [] }
  lectureLoading.value = false
  lectureStarted.value = false
}

// 把这一轮的工具调用次数与耗时回写到会话，历史回放时仍能看到
async function reportStats(skills, seconds) {
  if (!prepConversationId) return
  try {
    await slideApi(`/api/chat/prep/conversations/${prepConversationId}/stats`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ skills, seconds })
    })
  } catch (e) {
    // 统计上报失败不影响主流程
  }
}

async function waitCoursewareReady(id, fromPage = 1) {
  for (let i = 0; i < 40; i++) {
    // slideApi 返回时后端通常已写完并置 READY，先立即查一次，白等 1 秒没有必要
    if (i > 0) await new Promise((resolve) => setTimeout(resolve, 1000))
    try {
      const detail = (await getCourseware(id))?.data
      if (detail?.status === 'READY' && detail.slideCount) {
        // 只让受影响的页重新拉图，前面的页保持缓存不闪
        Object.keys(slideUrls).forEach((key) => {
          if (Number(key) >= fromPage) {
            URL.revokeObjectURL(slideUrls[key])
            delete slideUrls[key]
            pending.delete(Number(key))
          }
        })
        imgLoading.value = false
        total.value = detail.slideCount
        if (pageNo.value > detail.slideCount) pageNo.value = detail.slideCount
        cw.value = detail
        showPage(pageNo.value)
        loadOutline(id)
        if (lectureStarted.value) {
          await prepareLecture(id, { silent: true })
        }
        return true
      }
      if (detail?.status === 'FAILED') return false
    } catch (e) {
      // 忽略单次轮询失败
    }
  }
  return false
}

function editSlidePage(page) {
  if (!cw.value?.id) return
  slideEditTarget.value = page
  slideEditText.value = ''
  slideEditOpen.value = true
}

async function confirmSlideEdit() {
  const instruction = slideEditText.value.trim()
  if (!instruction) {
    ElMessage.warning(t('classroom.editPageEmpty'))
    return
  }
  const page = slideEditTarget.value
  const id = cw.value?.id
  slideEditOpen.value = false
  if (!id) return
  // 只让被修改的这一页显示生成动画，其余页维持原样
  editingPage.value = page
  try {
    await slideApi(`/api/coursewares/${id}/slides/${page}/edit`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ instruction })
    })
    await waitCoursewareReady(id, page)
    ElMessage.success(t('classroom.pageUpdated'))
  } catch (e) {
    ElMessage.error(t('classroom.pageEditFailed'))
  } finally {
    editingPage.value = 0
  }
}

function deleteSlidePage(page) {
  if (!cw.value?.id) return
  slideDeleteTarget.value = page
  slideDeleteOpen.value = true
}

async function confirmSlideDelete() {
  const page = slideDeleteTarget.value
  const id = cw.value?.id
  slideDeleteOpen.value = false
  if (!id) return

  // 删除是唯一能乐观更新的操作：结果完全可预测（总数 -1、后续页左移），
  // 且不产生 AI 新内容。先本地把画面改好，不等后端返回。
  const snapshot = {
    total: total.value,
    titles: slideTitles.value.slice(),
    cw: cw.value,
    pageNo: pageNo.value
  }
  // 讲稿卡片移除该页并重新编号，否则原第 4 页会显示成 04
  slideTitles.value = slideTitles.value
    .filter((_, i) => i !== page - 1)
    .map((item, i) => ({ ...item, page: i + 1 }))
  total.value = Math.max(1, total.value - 1)
  // 页图缓存整体左移复用：此时后端磁盘上的 page-N.png 还没重命名，
  // 一旦重新发请求会拿到被删页的旧图，所以只挪 URL、不重新拉
  const shifted = {}
  Object.keys(slideUrls).forEach((key) => {
    const n = Number(key)
    if (n < page) shifted[n] = slideUrls[key]
    else if (n > page) shifted[n - 1] = slideUrls[key]
    else URL.revokeObjectURL(slideUrls[key])
  })
  Object.keys(slideUrls).forEach((key) => delete slideUrls[key])
  Object.assign(slideUrls, shifted)
  pending.clear()
  imgLoading.value = false
  if (pageNo.value > total.value) pageNo.value = total.value

  try {
    await slideApi(`/api/coursewares/${id}/slides/${page}`, { method: 'DELETE' })
    // 后端做完后再按真实页码清缓存重拉，修正乐观期间的任何偏差
    if (!(await waitCoursewareReady(id, page))) throw new Error('render failed')
    ElMessage.success(t('classroom.pageDeleted'))
  } catch (e) {
    // 失败回滚：恢复状态并按后端磁盘现状重新拉图
    slideTitles.value = snapshot.titles
    total.value = snapshot.total
    cw.value = snapshot.cw
    Object.keys(slideUrls).forEach((key) => {
      URL.revokeObjectURL(slideUrls[key])
      delete slideUrls[key]
    })
    pending.clear()
    pageNo.value = snapshot.pageNo
    showPage(snapshot.pageNo)
    ElMessage.error(t('classroom.pageDeleteFailed'))
  }
}

function insertSlidePage(page) {
  if (!cw.value?.id) return
  slideInsertTarget.value = page
  slideInsertText.value = ''
  slideInsertOpen.value = true
}

async function confirmSlideInsert() {
  const hint = slideInsertText.value.trim()
  const page = slideInsertTarget.value
  const id = cw.value?.id
  slideInsertOpen.value = false
  if (!id) return
  const target = page + 1
  // 先把新页「摆出来」并跳过去，让生成动画落在新增页上：
  // 否则用户停在原页，只看到弹窗关掉却不知道发生了什么
  const snapshot = {
    total: total.value,
    titles: slideTitles.value.slice(),
    pageNo: pageNo.value
  }
  slideTitles.value = [
    ...slideTitles.value.slice(0, page),
    { page: target, title: t('classroom.pageInsertingCard') },
    ...slideTitles.value.slice(page).map((item, i) => ({ ...item, page: page + i + 2 }))
  ]
  total.value += 1
  insertingPage.value = target
  goPage(target)
  try {
    await slideApi(`/api/coursewares/${id}/slides/${page}/insert`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ hint })
    })
    if (await waitCoursewareReady(id, target)) {
      // 撤掉骨架后再按真实页码取图，waitCoursewareReady 内的 showPage 在骨架期会被跳过
      insertingPage.value = 0
      showPage(pageNo.value)
      ElMessage.success(t('classroom.pageInserted'))
    } else {
      throw new Error('render failed')
    }
  } catch (e) {
    // 失败回滚：恢复页数、卡片与原页码，并按后端磁盘现状重新拉图
    slideTitles.value = snapshot.titles
    total.value = snapshot.total
    Object.keys(slideUrls).forEach((key) => {
      URL.revokeObjectURL(slideUrls[key])
      delete slideUrls[key]
    })
    pending.clear()
    insertingPage.value = 0
    pageNo.value = snapshot.pageNo
    showPage(snapshot.pageNo)
    ElMessage.error(t('classroom.pageInsertFailed'))
  } finally {
    insertingPage.value = 0
  }
}

// 加载推荐课程的封面（课件第 1 页）
function loadRecommendCovers(list) {
  list.forEach(async (c) => {
    if (!c?.id || recommendCovers[c.id]) return
    try {
      const headers = {}
      if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
      const resp = await fetch(`/api/coursewares/${c.id}/slides/1`, { headers })
      if (!resp.ok) return
      const blob = await resp.blob()
      recommendCovers[c.id] = URL.createObjectURL(blob)
    } catch (e) {
      // 单张封面失败不影响整体
    }
  })
}

// 拉取推荐课程，同时缓存全部老师供后续按性格筛选；返回课程卡片数据
async function loadSearchData(keyword) {
  const q = String(keyword || '').trim()
  try {
    const [cwRes, teacherRes] = await Promise.all([
      q ? searchCoursewares({ q, current: 1, size: 4 }) : recommendCoursewares(4),
      // 老师按性格推荐，不按课程关键词过滤，避免搜不到课程名时老师为空
      getTeacherList()
    ])
    let records = (cwRes.data?.records || []).filter((c) => c.status === 'READY' && c.slideCount > 0)
    if (!records.length && q) {
      try {
        const fallback = await recommendCoursewares(4)
        records = (fallback.data || []).filter((c) => c.status === 'READY' && c.slideCount > 0)
      } catch (e) {
        // 没有检索结果时不再兜底
      }
    }
    allTeachers.value = teacherRes.data || []
    return records.slice(0, 2)
  } catch (e) {
    return []
  }
}

// 学生是否在描述想要什么样的老师
const TEACHER_PREF_PATTERN = /老师|教师|性格|风格|耐心|幽默|严谨|温柔|活泼|细致|亲切|节奏|严厉|随和/

// 标签与描述是否有交集：中文按 2 字片段匹配，如「耐心细致」命中「想找耐心的老师」
function tagMatchesText(text, tag) {
  if (!tag) return false
  if (text.includes(tag)) return true
  const chars = [...tag]
  for (let i = 0; i + 2 <= chars.length; i++) {
    if (text.includes(chars.slice(i, i + 2).join(''))) return true
  }
  return false
}

// 按学生描述的性格挑选老师，最多 2 位
function pickTeachersByPreference(text) {
  const pool = allTeachers.value
  if (!pool.length) return []
  const source = String(text || '')
  const scored = pool.map((item) => {
    const tags = String(item.tags || '')
      .split(/[,，]/)
      .map((tag) => tag.trim())
      .filter(Boolean)
    const score = tags.reduce((sum, tag) => sum + (tagMatchesText(source, tag) ? 1 : 0), 0)
    return { item, score }
  })
  scored.sort((a, b) => b.score - a.score)
  const matched = scored.filter((entry) => entry.score > 0).map((entry) => entry.item)
  return (matched.length ? matched : scored.map((entry) => entry.item)).slice(0, 2)
}

// 只在学生回答完老师偏好后返回待展示的老师卡片
function resolveTeacherCards(text) {
  if (messages.value.some((m) => m.teachers && m.teachers.length)) return null
  if (!TEACHER_PREF_PATTERN.test(String(text || ''))) return null
  const picks = pickTeachersByPreference(text)
  if (!picks.length) return null
  recommendedTeachers.value = picks
  return picks
}

async function startSearchOpening() {
  thinking.value = true
  const msg = createAssistantMessage()
  // 先拿到课程和老师名单，文字流式结束后再展示课程卡片
  const courses = await loadSearchData(title.value)
  try {
    await streamPrep(t('prepGuide.searchStartPrompt'), msg)
  } catch (e) {
    msg.streaming = false
    if (!msg.text) msg.text = t('classroom.searchOpening')
  } finally {
    thinking.value = false
  }
  msg.coursewares = courses
  loadRecommendCovers(courses)
  scrollToBottom()
}

// 点击推荐课程：加载到右侧大屏，并绑定到当前会话
async function pickRecommendCourseware(item) {
  if (!item?.id) return
  try {
    const res = await getCourseware(item.id)
    applyCourseware(res.data || item)
    try {
      await bindPrepContext(prepConversationId, {
        coursewareId: item.id,
        scene: isSearchMode.value ? 'search' : null,
        title: aiTitle.value || title.value,
        topic: rawTopic.value
      })
    } catch (e) {
      // 绑定失败不影响课件展示
    }
    ElMessage.success(t('classroom.coursewareSelected'))
  } catch (e) {
    ElMessage.error(t('classroom.loadFailed'))
  }
}

// 点击推荐老师：设为当前数字教师，并提示可继续对话编辑 / 切换学习页面
async function pickRecommendTeacher(item) {
  if (!item?.id) return
  try {
    await setTeacherPreference(item.id)
    teacher.value = item
    showTeacherReady(item)
    try {
      await bindPrepContext(prepConversationId, { teacherId: item.id })
    } catch (e) {
      // 绑定失败不影响本次选择
    }
  } catch (e) {
    ElMessage.error(t('classroom.teacherSwitchFailed'))
  }
}

// 选完老师后的提醒：可继续通过对话调整内容，并提供切换学习页面的按钮
function showTeacherReady(item) {
  const existing = messages.value.find((m) => m.switchButton)
  if (existing) {
    existing.text = t('classroom.teacherReady', { name: localizeTeacherName(item.name, locale.value) })
  } else {
    messages.value.push({
      id: ++uid,
      role: 'assistant',
      page: pageNo.value,
      text: t('classroom.teacherReady', { name: localizeTeacherName(item.name, locale.value) }),
      options: [],
      streaming: false,
      switchButton: true
    })
  }
  scrollToBottom()
}

function goLearningPage() {
  mode.value = 'class'
  scrollToBottom()
}

/* ---------- 历史对话：按会话标识恢复消息 ---------- */
async function loadPrepConversation() {
  if (!existingConversationId) return
  try {
    const res = await getPrepConversation(existingConversationId)
    const data = res.data || {}
    if (data.title) aiTitle.value = data.title
    if (data.scene === 'search') forceSearchMode.value = true
    // 开场白是系统代学生发出的引导问题，历史回放时不作为学生气泡展示
    const hiddenPrompts = [
      t('prepGuide.startPrompt').trim(),
      t('prepGuide.coursewareStartPrompt').trim(),
      t('prepGuide.searchStartPrompt').trim()
    ]
    const list = (Array.isArray(data.messages) ? data.messages : []).filter(
      (item) => !(item.role === 'user' && hiddenPrompts.includes(String(item.content || '').trim()))
    )
    // 「正在为您生成课件…」是模型在出片前的过渡话术，课件已经生成完的话，
    // 回放时直接显示完成态，避免历史对话内容与当时看到的不一致
    const generatingMark = /正在为您生成/
    const parsingMark = /正在解析课件/
    messages.value = list.map((item) => {
      const content = String(item.content || '')
      const generated = item.role !== 'user' && Boolean(data.coursewareId) && generatingMark.test(content)
      const parsePending = item.role !== 'user' && Boolean(data.coursewareId) && parsingMark.test(content)
      return {
        id: ++uid,
        role: item.role === 'user' ? 'user' : 'assistant',
        page: 1,
        text: generated ? t('classroom.generated') : content,
        options: generated
          ? [t('classroom.optContinueEdit'), t('classroom.optParseCourseware')]
          : (parsePending ? [] : (Array.isArray(item.suggestions) ? item.suggestions : [])),
        needsParseRestore: parsePending,
        steps: Array.isArray(item.steps) ? item.steps : [],
        streaming: false,
        skills: Number(item.skills || 0),
        kbCalls: Number(item.knowledge || 0),
        duration: Number(item.durationSeconds || 0)
      }
    })
    // 智能搜索会话：把课程卡片补到开场白下方；没有开场白时补一条
    if (isSearchMode.value) {
      let opening = messages.value[0]
      if (!opening || opening.role !== 'assistant') {
        messages.value.unshift({
          id: ++uid,
          role: 'assistant',
          page: 1,
          text: t('classroom.searchOpening'),
          options: [],
          streaming: false,
          coursewares: [],
          teachers: []
        })
        opening = messages.value[0]
      }
      const courses = await loadSearchData(data.topic || data.title || title.value)
      opening.coursewares = courses
      loadRecommendCovers(courses)
      // 历史回放时重建老师推荐：找到学生描述偏好的那条消息，把卡片挂到它后面的回复上
      const prefIndex = messages.value.findIndex(
        (m) => m.role === 'user' && TEACHER_PREF_PATTERN.test(String(m.text || ''))
      )
      if (prefIndex >= 0) {
        const replyIndex = messages.value.findIndex((m, i) => i > prefIndex && m.role === 'assistant')
        if (replyIndex >= 0) {
          const picks = pickTeachersByPreference(messages.value[prefIndex].text)
          if (picks.length) {
            messages.value[replyIndex].teachers = picks
            recommendedTeachers.value = picks
          }
        }
      }
      // 会话记录过已选老师时，恢复「可继续对话编辑 + 切换学习页面」提醒
      if (data.teacherId) {
        let found = allTeachers.value.find((item) => item.id === data.teacherId)
        if (!found) {
          try {
            const teacherRes = await getTeacher(data.teacherId)
            found = teacherRes?.data
          } catch (e) {
            // 老师已被删除时忽略
          }
        }
        if (found) {
          teacher.value = found
          showTeacherReady(found)
        }
      }
    }
    // 会话绑定了课件（开始上课 / 搜索选中）时，恢复右侧大屏
    if (data.coursewareId) {
      try {
        const cwRes = await getCourseware(data.coursewareId)
        applyCourseware(cwRes.data)
        // 历史会话此前已确认过解析，进入时恢复其课堂流程
        const flow = await prepareLecture(cwRes.data.id, { silent: true })
        if (flow) {
          messages.value.forEach((message) => {
            if (message.needsParseRestore) {
              message.text = t('classroom.lecturePrepared')
              message.options = []
              delete message.needsParseRestore
            }
          })
        }
      } catch (e) {
        // 课件已删除时明确提示，避免历史会话点进来后右侧无声空白
        ElMessage.warning(t('classroom.coursewareMissing'))
      }
    }
    scrollToBottom()
  } catch (e) {
    ElMessage.warning(t('classroom.loadFailed'))
  }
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
  if (streamsPrep.value) {
    if (existingConversationId) {
      await loadPrepConversation()
    } else if (isSearchMode.value) {
      await startSearchOpening()
    } else {
      await loadPrepTitle()
      startPrepGuide()
    }
  }
  window.addEventListener('keydown', onKeydown)

  // 首页「智能备课」跳转过来的新课程还没有课件，跳过详情请求
  if (route.params.id !== 'new') {
    try {
      const res = await getCourseware(route.params.id)
      cw.value = res.data
      total.value = res.data?.slideCount || 0
      loadOutline(route.params.id)
      if (!total.value) ElMessage.warning(t('classroom.parsing'))
    } catch (e) {
      // 详情失败时仍保留聊天界面
    }
  }
  showPage(1)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  clearInterval(streamTimer)
  Object.values(slideUrls).forEach((url) => URL.revokeObjectURL(url))
  Object.values(recommendCovers).forEach((url) => URL.revokeObjectURL(url))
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

.icon-btn {
  width: 34px;
  height: 34px;
  flex: none;
  display: grid;
  place-items: center;
  border: 1px solid var(--sto-primary);
  border-radius: 50%;
  background: var(--sto-primary);
  color: #fff;
  cursor: pointer;
  transition: all 0.2s ease;
}
.icon-btn svg {
  width: 17px;
  height: 17px;
}
.icon-btn:hover {
  color: #fff;
  background: #5a3fd0;
  border-color: #5a3fd0;
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.28);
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
.orb-img {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
  object-position: top center;
}
/* 阿优头像为半身构图，稍微下移取景，露出完整面部 */
.ayou-orb {
  object-position: center 32%;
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

/* ===== 主体 ===== */
.stage {
  position: relative;
  z-index: 2;
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 460px minmax(0, 1fr);
  grid-template-rows: minmax(0, 1fr);
  gap: 16px;
  padding: 6px 16px 14px;
}

/* 模式切换时左栏两个视图叠在同一格，才能同时一左一右滑动 */
.view-left {
  grid-column: 1;
  grid-row: 1;
}
.board {
  grid-column: 2;
  grid-row: 1;
}
.board-bottom {
  position: relative;
  flex: none;
  height: 220px;
  min-height: 220px;
}
.board-bottom > * {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

/* ===== 模式切换：两个视图一左一右对向滑动，节奏跟随滑块方向 ===== */
.view-next-enter-active,
.view-next-leave-active,
.view-prev-enter-active,
.view-prev-leave-active {
  transition: opacity 0.45s cubic-bezier(0.4, 0, 0.2, 1),
    transform 0.45s cubic-bezier(0.4, 0, 0.2, 1);
}
/* 去上课：新视图从右侧进来（往左移），旧视图往左退出 */
.view-next-enter-from {
  opacity: 0;
  transform: translateX(56px);
}
.view-next-leave-to {
  opacity: 0;
  transform: translateX(-56px);
}
/* 回编辑：新视图从左侧进来（往右移），旧视图往右退出 */
.view-prev-enter-from {
  opacity: 0;
  transform: translateX(-56px);
}
.view-prev-leave-to {
  opacity: 0;
  transform: translateX(56px);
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
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  overflow: hidden;
}
.chat-ident strong {
  font-size: 14px;
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.chat-ident span {
  font-size: 12px;
  color: var(--sto-text-secondary);
}
/* 头部右侧：模式切换 + 返回 */
.chat-actions {
  margin-left: auto;
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
}
.chat-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 16px 14px 34px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  scroll-behavior: smooth;
  background-color: #fbfcff;
  background-image:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'%3E%3Cpath fill='%237c5cff' fill-opacity='0.05' d='M12 3 1 9l11 6 9-4.91V17h2V9L12 3zM5 13.18v4L12 21l7-3.82v-4L12 17l-7-3.82z'/%3E%3C/svg%3E"),
    radial-gradient(circle at 1px 1px, rgba(109, 74, 255, 0.055) 1px, transparent 0),
    radial-gradient(120% 80% at 0% 0%, rgba(124, 92, 255, 0.08), transparent 60%);
  background-size: 160px 160px, 18px 18px, 100% 100%;
  background-position: 50% 40%, 0 0, 0 0;
  background-repeat: no-repeat, repeat, no-repeat;
  background-attachment: scroll, local, scroll;
}
.chat-list::-webkit-scrollbar {
  width: 5px;
}
.chat-list::-webkit-scrollbar-thumb {
  background: rgba(22, 35, 59, 0.14);
  border-radius: 999px;
}
.thinking-msg {
  /* 只作用于 thinking 行，避免 .msg 覆盖 ChatMessage 的左右滑入动画 */
  animation: panel-in 0.28s cubic-bezier(0.4, 0, 0.2, 1) both;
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

/* ===== 右侧 ===== */
.board {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 0;
  min-width: 0;
}

.slide-edit-input {
  width: 100%;
  min-height: 96px;
  padding: 10px 12px;
  box-sizing: border-box;
  border: 1px solid rgba(124, 92, 255, 0.22);
  border-radius: 10px;
  background: rgba(124, 92, 255, 0.04);
  color: var(--sto-text);
  font-family: inherit;
  font-size: 13px;
  line-height: 1.6;
  resize: vertical;
  outline: none;
}
.slide-edit-input:focus {
  border-color: rgba(124, 92, 255, 0.55);
  background: #fff;
}

/* ===== 动效 ===== */
@keyframes panel-in {
  from {
    opacity: 0;
    transform: translateX(-18px);
  }
  to {
    opacity: 1;
    transform: none;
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

@media (max-width: 1180px) {
  .stage {
    grid-template-columns: 360px minmax(0, 1fr);
  }
}
@media (prefers-reduced-motion: reduce) {
  .chat-panel,
  .thinking-msg,
  .orb-ring {
    animation: none;
  }
  .view-next-enter-active,
  .view-next-leave-active,
  .view-prev-enter-active,
  .view-prev-leave-active {
    transition: none;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .classroom {
  background: var(--sto-bg);
}
html[data-theme='dark'] .icon-btn {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
}
html[data-theme='dark'] .icon-btn:hover {
  background: #5a3fd0;
  border-color: #5a3fd0;
  color: #fff;
}

/* 面板与卡片 */
html[data-theme='dark'] .chat-panel {
  background: rgba(20, 29, 48, 0.92);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.42);
}
html[data-theme='dark'] .chat-head {
  border-bottom-color: rgba(255, 255, 255, 0.07);
}
html[data-theme='dark'] .chat-list {
  background-color: rgba(14, 21, 38, 0.55);
  background-image:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'%3E%3Cpath fill='%23ffffff' fill-opacity='0.04' d='M12 3 1 9l11 6 9-4.91V17h2V9L12 3zM5 13.18v4L12 21l7-3.82v-4L12 17l-7-3.82z'/%3E%3C/svg%3E"),
    radial-gradient(circle at 1px 1px, rgba(255, 255, 255, 0.045) 1px, transparent 0),
    radial-gradient(120% 80% at 0% 0%, rgba(124, 92, 255, 0.13), transparent 60%),
    radial-gradient(100% 70% at 100% 100%, rgba(56, 189, 248, 0.09), transparent 62%);
  background-size: 160px 160px, 18px 18px, 100% 100%, 100% 100%;
  background-position: 50% 40%, 0 0, 0 0, 0 0;
  background-repeat: no-repeat, repeat, no-repeat, no-repeat;
  background-attachment: scroll, local, scroll, scroll;
}
html[data-theme='dark'] .think-row {
  background: rgba(255, 255, 255, 0.06);
}
html[data-theme='dark'] .chat-list::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.18);
}
/* 暗色主题下输入框跟随深色底，避免白色块突兀 */
html[data-theme='dark'] .slide-edit-input {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(160, 140, 255, 0.26);
  color: var(--sto-text);
}
html[data-theme='dark'] .slide-edit-input:focus {
  background: rgba(255, 255, 255, 0.09);
  border-color: rgba(160, 140, 255, 0.55);
}
html[data-theme='dark'] .slide-edit-input::placeholder {
  color: var(--sto-text-faint);
}
</style>
