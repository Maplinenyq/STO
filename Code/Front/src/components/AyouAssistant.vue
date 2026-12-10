<template>
  <div class="ayou-root">
    <Transition name="ayou-panel">
      <section v-if="open" class="ayou-panel" role="dialog" :aria-label="$t('ayou.title')">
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
      :class="{ active: open }"
      type="button"
      :title="$t('ayou.open')"
      :aria-label="$t('ayou.open')"
      :aria-expanded="open"
      @click="togglePanel"
    >
      <img :src="ayouAvatar" alt="" class="ayou-ball-img" />
      <span class="ayou-hint">{{ $t('ayou.ballHint') }}</span>
    </button>
  </div>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import ayouAvatar from '@/assets/ayou-avatar.jpg'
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
// 展示用的常见问题顺序每次打开面板都随机打乱
const chipTopics = ref([...FAQ_TOPICS])
const chipsRef = ref(null)

const open = ref(false)
const draft = ref('')
const typing = ref(false)
const listRef = ref(null)
let uid = 0

function togglePanel() {
  if (!open.value) {
    chipTopics.value = [...FAQ_TOPICS].sort(() => Math.random() - 0.5)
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
  right: 26px;
  bottom: 26px;
  z-index: 2100;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 14px;
  font-family: var(--sto-font);
}

.ayou-ball {
  position: relative;
  width: 58px;
  height: 58px;
  padding: 3px;
  border: none;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 24%, #efe9ff, #cbbcff 55%, #8f74ff 100%);
  box-shadow: 0 12px 30px rgba(109, 74, 255, 0.38);
  cursor: pointer;
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1), box-shadow 0.22s ease;
}

.ayou-ball::after {
  content: '';
  position: absolute;
  inset: -7px;
  border-radius: 50%;
  border: 1.5px solid rgba(124, 92, 255, 0.3);
  animation: ayou-pulse 2.6s ease-out infinite;
  pointer-events: none;
}

.ayou-ball:hover {
  transform: translateY(-2px) scale(1.04);
  box-shadow: 0 16px 36px rgba(109, 74, 255, 0.46);
}

.ayou-ball.active {
  transform: scale(0.96);
}

.ayou-ball-img {
  width: 100%;
  height: 100%;
  display: block;
  border-radius: 50%;
  object-fit: cover;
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

.ayou-panel {
  width: 400px;
  height: 560px;
  display: flex;
  flex-direction: column;
  border-radius: 20px;
  overflow: hidden;
  background: linear-gradient(180deg, #ffffff 0%, #fbfaff 100%);
  border: 1px solid rgba(124, 92, 255, 0.16);
  box-shadow: 0 28px 70px rgba(22, 35, 59, 0.26);
}

.ayou-head {
  flex: none;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 18px 15px;
  background: linear-gradient(135deg, rgba(124, 92, 255, 0.14), rgba(167, 139, 250, 0.08));
}

.ayou-avatar {
  flex: none;
  width: 40px;
  height: 40px;
  display: inline-flex;
  overflow: hidden;
  border-radius: 50%;
  box-shadow: 0 0 0 1.5px rgba(109, 74, 255, 0.24);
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
  font-size: 14.5px;
  color: var(--sto-text-dark);
}

.ayou-ident span {
  font-size: 12px;
  color: var(--sto-text-secondary);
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
  background: transparent;
  color: #9aa4b8;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}

.ayou-close:hover {
  background: rgba(22, 35, 59, 0.06);
  color: var(--sto-text-dark);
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
  background: #f4f1ff;
  color: #2b3550;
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
  gap: 8px;
  padding: 10px 16px 0;
  overflow-x: auto;
  scrollbar-width: none;
}

.ayou-chips::-webkit-scrollbar {
  display: none;
}

.ayou-chips button {
  flex: none;
  padding: 7px 13px;
  border: 1px solid rgba(109, 74, 255, 0.18);
  border-radius: 999px;
  background: #f7f5ff;
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 12.5px;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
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
  padding: 10px 16px 16px;
}

.ayou-composer input {
  flex: 1;
  min-width: 0;
  height: 44px;
  padding: 0 14px;
  border: 1px solid rgba(22, 35, 59, 0.1);
  border-radius: 12px;
  background: #f7f8fc;
  font-family: var(--sto-font);
  font-size: 13.5px;
  color: var(--sto-text-dark);
  outline: none;
  transition: border-color 0.18s ease, background 0.18s ease;
}

.ayou-composer input:focus {
  border-color: rgba(109, 74, 255, 0.45);
  background: #fff;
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

@keyframes ayou-pulse {
  0% {
    transform: scale(0.9);
    opacity: 0.7;
  }
  70% {
    transform: scale(1.18);
    opacity: 0;
  }
  100% {
    transform: scale(1.18);
    opacity: 0;
  }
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
  background: linear-gradient(135deg, rgba(124, 92, 255, 0.24), rgba(167, 139, 250, 0.08));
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

@media (max-width: 640px) {
  .ayou-root {
    right: 16px;
    bottom: 16px;
  }
  .ayou-panel {
    width: calc(100vw - 32px);
    height: min(78vh, 560px);
  }
}

@media (prefers-reduced-motion: reduce) {
  .ayou-ball::after,
  .ayou-msg.typing i {
    animation: none;
  }
}
</style>
