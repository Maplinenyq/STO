<template>
  <div class="classroom">
    <AmbientBackground :variants="['aurora', 'mesh']" :interval="16000" />

    <!-- ===== 主体 ===== -->
    <main class="stage">
      <!-- 左：编辑模式为对话，上课模式为数字教师形象 -->
      <section v-if="mode === 'edit'" class="chat-panel">
        <header class="chat-head">
          <div class="teacher-orb small" :class="{ speaking: speaking }">
            <img :src="chatAvatar" alt="" class="orb-img" />
            <span class="orb-ring"></span>
          </div>
          <div class="chat-ident">
            <strong>{{ chatHeadLabel }} · {{ title }}</strong>
            <span>{{ headerHint }}</span>
          </div>
          <div class="chat-actions">
            <div class="mode-switch" role="tablist" :aria-label="$t('classroom.modeAria')">
              <span class="mode-thumb" :class="{ right: mode === 'class' }"></span>
              <button
                type="button"
                role="tab"
                :aria-selected="mode === 'edit'"
                :class="{ on: mode === 'edit' }"
                :title="$t('classroom.editMode')"
                :aria-label="$t('classroom.editMode')"
                @click="mode = 'edit'"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 20h4L18.5 9.5a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                </svg>
              </button>
              <button
                type="button"
                role="tab"
                :aria-selected="mode === 'class'"
                :class="{ on: mode === 'class' }"
                :title="$t('classroom.classMode')"
                :aria-label="$t('classroom.classMode')"
                @click="mode = 'class'"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="3" y="4" width="18" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                  <path d="M10.2 7.6v4.8l4-2.4-4-2.4Z" fill="currentColor" />
                  <path d="M12 16v4M8.5 20h7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                </svg>
              </button>
            </div>
            <button class="icon-btn" type="button" :title="$t('classroom.exitClass')" :aria-label="$t('classroom.exitClass')" @click="leave">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M15 5 8 12l7 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>
        </header>

        <div ref="listRef" class="chat-list">
          <div v-for="m in messages" :key="m.id" class="msg" :class="m.role">
            <template v-if="m.role === 'user'">
              <div class="user-block">
                <div class="bubble user-bubble">{{ m.text }}</div>
                <div class="user-actions">
                  <button class="msg-act" type="button" :title="$t('classroom.edit')" :aria-label="$t('classroom.edit')" @click="editUserMessage(m)">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M4 20h4l10-10a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                    </svg>
                  </button>
                  <button class="msg-act" type="button" :title="$t('classroom.withdraw')" :aria-label="$t('classroom.withdraw')" @click="withdrawUserMessage(m)">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M5 7h14M10 7V5.5A1.5 1.5 0 0 1 11.5 4h1A1.5 1.5 0 0 1 14 5.5V7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                      <path d="M7 7l.8 12a1.5 1.5 0 0 0 1.5 1.4h5.4a1.5 1.5 0 0 0 1.5-1.4L17 7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                    </svg>
                  </button>
                </div>
              </div>
              <div class="user-avatar"><QAvatar :size="30" /></div>
            </template>

            <template v-else>
              <div class="ai-block">
                <div class="ai-meta">
                  <span class="ai-dot"></span>
                  {{ isPrepMode ? $t('classroom.callStats', { skills: skillCalls, knowledge: kbCalls }) : $t('classroom.thought', { page: m.page || pageNo }) }}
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
                  <div v-if="!m.streaming" class="msg-actions">
                    <button class="msg-act" type="button" :title="$t('classroom.copy')" :aria-label="$t('classroom.copy')" @click="copyMessage(m)">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="9" y="9" width="11" height="11" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                        <path d="M15 5.5H6.5A1.5 1.5 0 0 0 5 7v8.5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                      </svg>
                    </button>
                    <button class="msg-act" type="button" :title="$t('classroom.regenerate')" :aria-label="$t('classroom.regenerate')" @click="regenerateMessage(m)">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M20 11a8 8 0 1 0-2.3 6.3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                        <path d="M20 5v6h-6" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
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
          <div v-if="attachments.length" class="composer-files">
            <span v-for="(file, i) in attachments" :key="file.name + i" class="file-chip">
              <svg class="file-icon" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8l-5-5Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                <path d="M14 3v5h5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
              </svg>
              <span class="file-name">{{ file.name }}</span>
              <button class="file-remove" type="button" :aria-label="$t('common.remove')" @click="removeAttachment(i)">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" /></svg>
              </button>
            </span>
          </div>
          <textarea
            v-model="draft"
            rows="1"
            :placeholder="$t('classroom.composerPlaceholder')"
            @keydown.enter.exact.prevent="send()"
          ></textarea>
          <div class="composer-bar">
            <div class="composer-tools">
              <button class="tool-attach" type="button" :title="$t('classroom.attach')" :aria-label="$t('classroom.attach')" @click="fileInput?.click()">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M21 11.5 12.5 20a5 5 0 0 1-7-7l8.5-8.5a3.5 3.5 0 0 1 5 5L10.5 18a2 2 0 0 1-2.8-2.8l7.8-7.8" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
              <input
                ref="fileInput"
                class="file-input"
                type="file"
                multiple
                accept=".pdf,.ppt,.pptx,.doc,.docx,.txt,.md"
                @change="onPickFiles"
              />
            </div>
            <div class="composer-actions">
              <button class="voice-btn" type="button" :title="$t('classroom.voice')" @click="voicePlaceholder">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="9" y="3" width="6" height="11" rx="3" fill="none" stroke="currentColor" stroke-width="1.8" />
                  <path d="M5 11a7 7 0 0 0 14 0M12 18v3" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
                </svg>
              </button>
              <button class="send-btn" type="button" :disabled="!draft.trim() || thinking" @click="send()">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M12 19V6M6 12l6-6 6 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </button>
            </div>
          </div>
        </div>
      </section>

      <!-- 上课模式：左侧虚拟教师形象 -->
      <section v-else class="teacher-stage">
        <div class="ts-glow glow-a"></div>
        <div class="ts-glow glow-b"></div>

        <header class="ts-head">
          <div class="teacher-orb small" :class="{ speaking: speaking }">
            <img v-if="teacherAvatar" :src="teacherAvatar" alt="" class="orb-img" />
            <QAvatar v-else :size="36" variant="teacher" />
            <span class="orb-ring"></span>
          </div>
          <div class="chat-ident">
            <strong>{{ $t('classroom.classMode') }} · {{ title }}</strong>
            <span class="ident-status">
              <i class="live-dot"></i>{{ speaking ? $t('classroom.speakingStatus', { name: teacherName }) : $t('classroom.lecturing', { name: teacherName }) }}
            </span>
          </div>
          <div class="chat-actions">
            <div class="mode-switch" role="tablist" :aria-label="$t('classroom.modeAria')">
              <span class="mode-thumb" :class="{ right: mode === 'class' }"></span>
              <button
                type="button"
                role="tab"
                :aria-selected="mode === 'edit'"
                :class="{ on: mode === 'edit' }"
                :title="$t('classroom.editMode')"
                :aria-label="$t('classroom.editMode')"
                @click="mode = 'edit'"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 20h4L18.5 9.5a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                </svg>
              </button>
              <button
                type="button"
                role="tab"
                :aria-selected="mode === 'class'"
                :class="{ on: mode === 'class' }"
                :title="$t('classroom.classMode')"
                :aria-label="$t('classroom.classMode')"
                @click="mode = 'class'"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="3" y="4" width="18" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                  <path d="M10.2 7.6v4.8l4-2.4-4-2.4Z" fill="currentColor" />
                  <path d="M12 16v4M8.5 20h7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                </svg>
              </button>
            </div>
            <button class="icon-btn" type="button" :title="$t('classroom.exitClass')" :aria-label="$t('classroom.exitClass')" @click="leave">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M15 5 8 12l7 7" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>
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
          <div class="slide-stage" :class="{ loading: imgLoading, empty: !currentUrl }">
            <Transition name="slide-fade" mode="out-in">
              <div v-if="currentUrl" :key="pageNo" class="slide-frame">
                <img class="slide-img" :src="currentUrl" :alt="$t('classroom.slideAlt', { n: pageNo })" />
              </div>
              <div v-else class="slide-holder">
                <div v-if="imgLoading" class="slide-skeleton"></div>
                <div v-else class="slide-empty">
                  <span class="empty-icon">
                    <svg viewBox="0 0 48 48" aria-hidden="true">
                      <rect x="7" y="10" width="34" height="23" rx="4" fill="none" stroke="currentColor" stroke-width="2.2" />
                      <path d="M24 33v6M18 39h12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" />
                      <path d="M20.5 17.5v7.5l6.5-3.75-6.5-3.75Z" fill="currentColor" />
                    </svg>
                  </span>
                  <p class="empty-title">{{ $t('classroom.slidePreparing') }}</p>
                  <p class="empty-hint">{{ $t('classroom.slidePreparingHint') }}</p>
                </div>
              </div>
            </Transition>

            <!-- 左右翻页按钮，占用两侧留白，不遮挡课件 -->
            <button v-if="total" class="slide-arrow prev" type="button" :disabled="pageNo <= 1" :title="$t('pager.prev')" @click="prevPage">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M14 6l-6 6 6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
            <button v-if="total" class="slide-arrow next" type="button" :disabled="pageNo >= (total || 1)" :title="$t('pager.next')" @click="nextPage">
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
                  <div v-if="!m.streaming" class="msg-actions">
                    <button class="msg-act" type="button" :title="$t('classroom.copy')" :aria-label="$t('classroom.copy')" @click="copyMessage(m)">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="9" y="9" width="11" height="11" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                        <path d="M15 5.5H6.5A1.5 1.5 0 0 0 5 7v8.5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                      </svg>
                    </button>
                    <button class="msg-act" type="button" :title="$t('classroom.regenerate')" :aria-label="$t('classroom.regenerate')" @click="regenerateMessage(m)">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M20 11a8 8 0 1 0-2.3 6.3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                        <path d="M20 5v6h-6" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
                    </button>
                  </div>
                </div>
              </template>

              <template v-else>
                <div class="cc-user">
                  <div class="cc-bubble me">{{ m.text }}</div>
                  <div class="cc-user-actions">
                    <button class="msg-act" type="button" :title="$t('classroom.edit')" :aria-label="$t('classroom.edit')" @click="editUserMessage(m)">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M4 20h4l10-10a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                      </svg>
                    </button>
                    <button class="msg-act" type="button" :title="$t('classroom.withdraw')" :aria-label="$t('classroom.withdraw')" @click="withdrawUserMessage(m)">
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M5 7h14M10 7V5.5A1.5 1.5 0 0 1 11.5 4h1A1.5 1.5 0 0 1 14 5.5V7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                        <path d="M7 7l.8 12a1.5 1.5 0 0 0 1.5 1.4h5.4a1.5 1.5 0 0 0 1.5-1.4L17 7" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                      </svg>
                    </button>
                  </div>
                </div>
                <div class="cc-avatar"><QAvatar :size="26" /></div>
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
import QAvatar from '@/components/QAvatar.vue'
import teacherQ from '@/assets/teacher-q.jpg'
import { getCourseware, getPrepConversation, getTeacherPreference, prepTitle, rollbackPrepConversation } from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const userStore = useUserStore()

// 当前学生选择的教师；未选择时回退到默认数字教师
const teacher = ref(null)
const teacherName = computed(() => teacher.value?.name || '陈数')
const teacherAvatar = computed(() => teacher.value?.avatarUrl || '')
// 编辑模式头部是备课助教阿优，与上课时的数字教师不是同一位
const chatAvatar = teacherQ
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

/* ---------- 新建课程：对话式引导 ---------- */
const isNewCourse = route.params.id === 'new'
// 从首页历史对话进入时沿用原有会话，否则生成新的会话标识
const existingConversationId = String(route.query.conversationId || '').trim()
const prepConversationId =
  existingConversationId || `prep-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
// 首页选择：prep=智能备课，chat=和 STO 对话
const homeMode = computed(() => (route.query.mode === 'chat' ? 'chat' : 'prep'))
const isPrepMode = computed(() => isNewCourse && homeMode.value === 'prep')
// 底部统计：技能 / 知识库调用次数
const skillCalls = ref(0)
const kbCalls = ref(0)
// AI 概括出的对话标题；生成完成前先用首页输入的主题
const aiTitle = ref('')
// edit：编辑模式；class：上课模式
const mode = ref('edit')
const title = computed(() => {
  if (aiTitle.value) return aiTitle.value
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

// 引入附件（本地选择，暂不上传）
const fileInput = ref(null)
const attachments = ref([])
const MAX_ATTACHMENTS = 5
const MAX_FILE_SIZE = 20 * 1024 * 1024

function onPickFiles(event) {
  const files = Array.from(event.target.files || [])
  for (const file of files) {
    if (attachments.value.length >= MAX_ATTACHMENTS) {
      ElMessage.warning(t('home.attachmentLimit', { count: MAX_ATTACHMENTS }))
      break
    }
    if (file.size > MAX_FILE_SIZE) {
      ElMessage.warning(t('home.attachmentTooLarge', { size: 20 }))
      continue
    }
    if (attachments.value.some((item) => item.name === file.name && item.size === file.size)) {
      continue
    }
    attachments.value.push({ name: file.name, size: file.size, raw: file })
  }
  event.target.value = ''
}

function removeAttachment(index) {
  attachments.value.splice(index, 1)
}

// 语音输入：先占位，功能后续接入
function voicePlaceholder() {
  ElMessage.info(t('classroom.voiceSoon'))
}

const speaking = computed(() => thinking.value || streamingCount.value > 0)
const headerHint = computed(() => {
  if (speaking.value) return t('classroom.speaking')
  return isPrepMode.value ? t('classroom.prepHint') : t('classroom.askHint')
})

// 顶部标题按首页选择的模式区分
const chatHeadLabel = computed(() => {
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
  if (isPrepMode.value) {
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

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'

function createAssistantMessage() {
  const msg = {
    id: ++uid,
    role: 'assistant',
    page: pageNo.value,
    text: '',
    options: [],
    streaming: true
  }
  messages.value.push(msg)
  scrollToBottom()
  // 必须返回数组里的响应式代理，直接改原始对象不会触发渲染
  return messages.value[messages.value.length - 1]
}

async function streamPrep(question, msg) {
  const headers = { 'Content-Type': 'application/json' }
  if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
  const resp = await fetch(`${API_BASE}/chat/prep/stream`, {
    method: 'POST',
    headers,
    body: JSON.stringify({
      conversationId: prepConversationId,
      topic: title.value,
      question,
      title: aiTitle.value || title.value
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
  try {
    await streamPrep(t('prepGuide.startPrompt'), msg)
    skillCalls.value++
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
  draft.value = ''
  messages.value.push({ id: ++uid, role: 'user', text: content })
  scrollToBottom()
  await answerQuestion(content)
}

async function answerQuestion(content) {
  if (isPrepMode.value) {
    thinking.value = true
    const msg = createAssistantMessage()
    try {
      await streamPrep(content, msg)
      skillCalls.value++
    } catch (e) {
      msg.streaming = false
      if (!msg.text) msg.text = t('prepGuide.fallbackQuestion')
      ElMessage.error(t('prepGuide.aiUnavailable'))
    } finally {
      thinking.value = false
      scrollToBottom()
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
    kbCalls.value++
  }, 900)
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
  if (isPrepMode.value) {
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
  if (isPrepMode.value) {
    try {
      await rollbackPrepConversation(prepConversationId, count)
    } catch (e) {
      // 后端撤回失败不影响当前界面
    }
  }
}

async function withdrawUserMessage(m) {
  if (m) await removeUserRound(m)
}

async function editUserMessage(m) {
  if (!m) return
  const text = m.text
  await removeUserRound(m)
  draft.value = text
}

/* ---------- 历史对话：按会话标识恢复消息 ---------- */
async function loadPrepConversation() {
  if (!existingConversationId) return
  try {
    const res = await getPrepConversation(existingConversationId)
    const data = res.data || {}
    if (data.title) aiTitle.value = data.title
    // 开场白是系统代学生发出的引导问题，历史回放时不作为学生气泡展示
    const startPrompt = t('prepGuide.startPrompt').trim()
    const list = (Array.isArray(data.messages) ? data.messages : []).filter(
      (item) => !(item.role === 'user' && String(item.content || '').trim() === startPrompt)
    )
    messages.value = list.map((item) => ({
      id: ++uid,
      role: item.role === 'user' ? 'user' : 'assistant',
      page: 1,
      text: item.content || '',
      options: Array.isArray(item.suggestions) ? item.suggestions : [],
      streaming: false
    }))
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
  if (isPrepMode.value) {
    if (existingConversationId) {
      await loadPrepConversation()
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
.tb-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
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

/* ===== 主体 ===== */
.stage {
  position: relative;
  z-index: 2;
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 460px minmax(0, 1fr);
  gap: 16px;
  padding: 6px 16px 14px;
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
.ident-status {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
/* 头部右侧：模式切换 + 返回 */
.chat-actions {
  margin-left: auto;
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
}
.chat-actions .mode-switch button {
  width: 100%;
  padding: 5px 0;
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
    radial-gradient(120% 80% at 0% 0%, rgba(124, 92, 255, 0.09), transparent 60%),
    radial-gradient(100% 70% at 100% 100%, rgba(56, 189, 248, 0.07), transparent 62%);
  background-size: 160px 160px, 18px 18px, 100% 100%, 100% 100%;
  background-position: 50% 40%, 0 0, 0 0, 0 0;
  background-repeat: no-repeat, repeat, no-repeat, no-repeat;
  background-attachment: scroll, local, scroll, scroll;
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
  align-items: flex-start;
  justify-content: flex-end;
  gap: 8px;
}
.user-block {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  min-width: 0;
  max-width: 82%;
}
.user-avatar {
  flex: none;
  margin-top: 1px;
  filter: drop-shadow(0 4px 8px rgba(22, 35, 59, 0.12));
}
.user-bubble {
  max-width: 100%;
  padding: 10px 14px;
  border-radius: 16px 4px 16px 16px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  color: #fff;
  font-size: 14px;
  line-height: 1.7;
  box-shadow: 0 8px 20px rgba(109, 74, 255, 0.24);
}
/* 悬停或聚焦时在学生气泡左侧浮出编辑 / 撤回 */
.user-actions {
  position: absolute;
  z-index: 3;
  top: 50%;
  right: 100%;
  margin-right: 7px;
  padding: 3px;
  display: flex;
  gap: 2px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(22, 35, 59, 0.08);
  box-shadow: 0 6px 16px rgba(22, 35, 59, 0.12);
  opacity: 0;
  pointer-events: none;
  transform: translateY(-50%);
  transition: opacity 0.18s ease;
}
/* 透明桥接区：覆盖气泡与按钮之间的空隙，移动鼠标时不会丢失悬停态 */
.user-actions::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 100%;
  width: 8px;
}
.user-actions .msg-act {
  width: 22px;
  height: 22px;
}
.msg.user:hover .user-actions,
.msg.user:focus-within .user-actions {
  opacity: 1;
  pointer-events: auto;
}
.ai-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0 2px 7px;
  font-size: 11.5px;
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
  font-size: 14px;
  line-height: 1.8;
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
  flex-direction: column;
  align-items: flex-start;
  gap: 7px;
  margin-top: 11px;
}
.opt-chip {
  width: fit-content;
  max-width: 100%;
  padding: 8px 12px;
  text-align: left;
  white-space: normal;
  word-break: break-word;
  line-height: 1.5;
  border: 1px solid rgba(109, 74, 255, 0.16);
  border-radius: 999px;
  background: #f7f5ff;
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.18s ease;
}
.opt-chip:hover {
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
  transform: translateY(-1px);
}
/* 单条回复底部：复制 / 编辑 / 撤回 */
.msg-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 8px;
  opacity: 0.55;
  transition: opacity 0.18s ease;
}
.ai-card:hover .msg-actions {
  opacity: 1;
}
.msg-act {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  padding: 0;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #9aa6bb;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}
.msg-act svg {
  width: 14px;
  height: 14px;
}
.msg-act:hover:not(:disabled) {
  background: rgba(109, 74, 255, 0.1);
  color: var(--sto-primary);
}
.msg-act:disabled {
  opacity: 0.35;
  cursor: not-allowed;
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
  border: 1px solid rgba(109, 74, 255, 0.12);
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.55), rgba(238, 234, 255, 0.42));
  backdrop-filter: blur(14px) saturate(1.2);
  box-shadow: 0 10px 26px rgba(22, 35, 59, 0.05), inset 0 1px 0 rgba(255, 255, 255, 0.8);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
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
  font-size: 13.5px;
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
.tool-attach {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  margin-left: 4px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #9aa6bb;
  cursor: pointer;
  transition: all 0.18s ease;
}
.tool-attach svg {
  width: 14px;
  height: 14px;
}
.tool-attach:hover {
  background: #f2f0ff;
  color: var(--sto-primary);
}
.composer-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.voice-btn {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 50%;
  background: #f3f5fb;
  color: #8a97ab;
  cursor: pointer;
  transition: all 0.18s ease;
}
.voice-btn svg {
  width: 16px;
  height: 16px;
}
.voice-btn:hover {
  background: #f2f0ff;
  color: var(--sto-primary);
}
.file-input {
  display: none;
}
.composer-files {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}
.file-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 220px;
  height: 26px;
  padding: 0 6px 0 9px;
  border-radius: 999px;
  background: rgba(124, 92, 255, 0.1);
  color: var(--sto-primary);
  font-size: 11.5px;
}
.file-icon {
  width: 13px;
  height: 13px;
  flex: none;
}
.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.file-remove {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  flex: none;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: currentColor;
  cursor: pointer;
  opacity: 0.7;
  transition: opacity 0.2s ease, background 0.2s ease;
}
.file-remove:hover {
  opacity: 1;
  background: rgba(124, 92, 255, 0.16);
}
.file-remove svg {
  width: 11px;
  height: 11px;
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
  gap: 14px;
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

/* ===== 模式切换（纯图标分段控件） ===== */
.mode-switch {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  width: 78px;
  flex: none;
  padding: 3px;
  border-radius: 999px;
  background: rgba(240, 238, 250, 0.9);
  border: 1px solid rgba(109, 74, 255, 0.12);
  isolation: isolate;
}
.mode-thumb {
  position: absolute;
  z-index: 0;
  top: 3px;
  bottom: 3px;
  left: 3px;
  width: calc(50% - 3px);
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  box-shadow: 0 5px 14px rgba(109, 74, 255, 0.32);
  transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
}
.mode-thumb.right {
  transform: translateX(100%);
}
.mode-switch button {
  position: relative;
  z-index: 1;
  width: 100%;
  display: grid;
  place-items: center;
  padding: 6px 0;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--sto-text-secondary);
  cursor: pointer;
  transition: color 0.22s ease;
}
.mode-switch button svg {
  width: 15px;
  height: 15px;
  display: block;
}
.mode-switch button:hover:not(.on) {
  color: var(--sto-primary);
}
.mode-switch button.on {
  color: #fff;
  font-weight: 600;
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
  flex: none;
  display: flex;
  align-items: center;
  gap: 11px;
  padding-bottom: 13px;
  border-bottom: 1px solid rgba(22, 35, 59, 0.06);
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
  align-items: center;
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
  padding: 4px 2px 28px;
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
.cc-user {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  min-width: 0;
  max-width: 76%;
}
.cc-user-actions {
  position: absolute;
  z-index: 3;
  top: 50%;
  right: 100%;
  margin-right: 6px;
  padding: 2px;
  display: flex;
  gap: 1px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(22, 35, 59, 0.08);
  box-shadow: 0 6px 14px rgba(22, 35, 59, 0.12);
  opacity: 0;
  pointer-events: none;
  transform: translateY(-50%);
  transition: opacity 0.18s ease;
}
/* 透明桥接区：覆盖气泡与按钮之间的空隙，移动鼠标时不会丢失悬停态 */
.cc-user-actions::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 100%;
  width: 7px;
}
.cc-user-actions .msg-act {
  width: 20px;
  height: 20px;
}
.cc-msg.user:hover .cc-user-actions,
.cc-msg.user:focus-within .cc-user-actions {
  opacity: 1;
  pointer-events: auto;
}
.cc-bubble.me {
  max-width: 100%;
  padding: 9px 13px;
  border: none;
  border-radius: 12px 4px 12px 12px;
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
html[data-theme='dark'] .icon-btn {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.12);
  color: var(--sto-text-secondary);
}
html[data-theme='dark'] .icon-btn:hover {
  border-color: rgba(124, 92, 255, 0.45);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .tb-chip {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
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
html[data-theme='dark'] .chat-head,
html[data-theme='dark'] .ts-head {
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
html[data-theme='dark'] .msg-act {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .msg-act:hover:not(:disabled) {
  background: rgba(124, 92, 255, 0.18);
  color: var(--sto-primary-light);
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
html[data-theme='dark'] .tool-attach {
  color: var(--sto-text-faint);
}
html[data-theme='dark'] .tool-attach:hover {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .file-chip {
  background: rgba(124, 92, 255, 0.18);
}
html[data-theme='dark'] .voice-btn {
  background: rgba(255, 255, 255, 0.06);
  color: var(--sto-text-muted);
}
html[data-theme='dark'] .voice-btn:hover {
  background: rgba(124, 92, 255, 0.16);
  color: var(--sto-primary-light);
}

/* 课件区与讲稿 */
html[data-theme='dark'] .slide-stage {
  background: #0b1322;
}
html[data-theme='dark'] .slide-stage.empty {
  background:
    radial-gradient(circle at 50% 42%, rgba(124, 92, 255, 0.16), transparent 58%),
    radial-gradient(circle at 1px 1px, rgba(124, 92, 255, 0.12) 1px, transparent 0) 0 0 / 18px 18px,
    #0b1322;
}
html[data-theme='dark'] .user-actions,
html[data-theme='dark'] .cc-user-actions {
  background: rgba(28, 36, 56, 0.96);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.45);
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
  color: #fff;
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
