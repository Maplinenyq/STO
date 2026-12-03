<template>
  <div ref="homeRef" class="home">
    <!-- 背景光：极光光斑 + 椭圆轨道 + 浮空图标 -->
    <AmbientBackground />

    <!-- 顶栏 -->
    <header class="topbar">
      <div class="container topbar-inner">
        <a class="brand" href="/" aria-label="STO 首页">
          <img class="brand-logo" :src="logoUrl" alt="STO logo" />
          <span class="brand-text">
            <span class="brand-name">STO</span>
            <span class="brand-sub">Smart Teacher Online</span>
          </span>
        </a>

        <div class="topbar-actions">
          <!-- 设置：按登录角色展示不同菜单 -->
          <div ref="settingsRef" class="menu-anchor">
            <button class="pill ghost-pill" type="button" @click="toggleMenu('settings')">
              <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
                <path d="M24 11c-5 0-9 4-9 9v6.5l-3 5V37h24v-5.5l-3-5V20c0-5-4-9-9-9Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
                <path d="M24 8v3" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
                <circle cx="24" cy="8" r="2" stroke="currentColor" stroke-width="4" />
              </svg>
              <span>设置</span>
            </button>

            <Transition name="menu">
              <div v-if="openMenu === 'settings'" class="menu-panel">
                <p class="menu-title">{{ userStore.isLoggedIn ? '功能导航' : '设置' }}</p>
                <template v-if="userStore.isLoggedIn">
                  <button
                    v-for="item in settingsItems"
                    :key="item.key"
                    class="menu-item"
                    type="button"
                    @click="onMenuItem(item)"
                  >
                    <span class="menu-dot"></span>
                    <span>{{ item.label }}</span>
                    <span class="menu-arrow">→</span>
                  </button>
                </template>
                <p v-else class="menu-empty">登录后可查看{{ '' }}对应角色的功能</p>
              </div>
            </Transition>
          </div>

          <button
            v-if="!userStore.isLoggedIn"
            class="pill login-pill"
            type="button"
            @click="$router.push('/login')"
          >
            登录
          </button>

          <div v-else ref="userRef" class="menu-anchor">
            <button class="pill user-pill" type="button" @click="toggleMenu('user')">
              <QAvatar :size="26" />
              <span class="user-name">{{ userStore.displayName }}</span>
              <svg class="caret" viewBox="0 0 12 12" aria-hidden="true">
                <path d="m3 4.5 3 3 3-3" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>

            <Transition name="menu">
              <div v-if="openMenu === 'user'" class="menu-panel user-panel">
                <div class="user-meta">
                  <QAvatar :size="38" />
                  <div class="user-meta-text">
                    <strong>{{ userStore.displayName }}</strong>
                    <em>{{ userStore.isAdmin ? '管理员' : '学生' }}</em>
                  </div>
                </div>
                <button class="menu-item" type="button" @click="goCourseware">
                  <span class="menu-dot"></span>
                  <span>{{ userStore.isAdmin ? '课件管理' : '我的课件' }}</span>
                </button>
                <button class="menu-item danger" type="button" @click="onLogout">
                  <span class="menu-dot"></span>
                  <span>退出登录</span>
                </button>
              </div>
            </Transition>
          </div>
        </div>
      </div>
    </header>

    <!-- Hero -->
    <main class="container hero">
      <a class="announce" href="javascript:;">
        <svg class="icon spark" viewBox="0 0 48 48" aria-hidden="true">
          <path d="M27.8 5.2c.06-.07.18-.03.18.09L28 21l10.8-.03c.09 0 .13.1.08.17L20.2 42.8c-.06.07-.18.03-.18-.09L20 27l-10.8.03c-.09 0-.13-.1-.08-.17L27.8 5.2Z" fill="none" stroke="currentColor" stroke-width="4" />
        </svg>
        STO 1.0 上线 · 虚拟教师实时讲解、追问答疑与随堂测评，新增课件一键导入 →
      </a>

      <h1 class="hero-title">与虚拟教师，随时开课</h1>
      <p class="hero-subtitle">AI 数字虚拟教师在线教学平台 · 备课 · 授课 · 学情分析</p>

      <!-- 输入卡片 -->
      <div class="composer">
        <input
          class="composer-input"
          v-model="prompt"
          type="text"
          placeholder="想让虚拟教师讲点什么？输入主题，开始备课…"
          @keyup.enter="onSubmit"
        />
        <div class="composer-toolbar">
          <div class="mode-chips">
            <button
              class="chip"
              :class="{ active: mode === 'lecture' }"
              type="button"
              @click="mode = 'lecture'"
            >
              <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
                <path d="M5 18a3 3 0 0 1 3-3h7v18H8a3 3 0 0 1-3-3V18Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
                <path d="M15 15h16a4 4 0 0 1 4 4v13a4 4 0 0 1-4 4H15" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
                <path d="M35 22h3a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3h-3" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
              </svg>
              虚拟教师讲解
            </button>
            <button
              class="chip"
              :class="{ active: mode === 'prep' }"
              type="button"
              @click="mode = 'prep'"
            >
              <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
                <path d="M27.8 5.2c.06-.07.18-.03.18.09L28 21l10.8-.03c.09 0 .13.1.08.17L20.2 42.8c-.06.07-.18.03-.18-.09L20 27l-10.8.03c-.09 0-.13-.1-.08-.17L27.8 5.2Z" fill="none" stroke="currentColor" stroke-width="4" />
              </svg>
              智能备课
            </button>
          </div>
          <button class="send-btn" type="button" aria-label="发送" @click="onSubmit">
            <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
              <path d="M24 6v36" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
              <path d="M12 18 24 6l12 12" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
        </div>
      </div>

      <!-- 支持入口 -->
      <div class="support-pills">
        <button class="pill ghost-pill" type="button" @click="$router.push('/classroom/demo')">
          <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
            <path d="M15 20h18M15 29h12M7 41h17.6C34.7 41 41 34.7 41 24.6V24C41 14.6 33.4 7 24 7 14.6 7 7 14.6 7 24v17Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
          </svg>
          和 STO 对话
        </button>
        <button class="pill ghost-pill" type="button">
          <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
            <path d="M6 9h11a6 6 0 0 1 6 6v24a5 5 0 0 0-5-5H6V9Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
            <path d="M42 9H31a6 6 0 0 0-6 6v24a5 5 0 0 1 5-5h12V9Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
          </svg>
          教学指南
        </button>
        <button class="pill ghost-pill" type="button">
          <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
            <path d="M24 41c-8.8 0-16-5.4-16-12s7.2-12 16-12 16 5.4 16 12-7.2 12-16 12Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
            <path d="M21 29.5c.8.9 1.9 1.5 3 1.5s2.2-.6 3-1.5M24 34v3" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
          </svg>
          关于 STO
        </button>
      </div>
    </main>

    <!-- 为你推荐 -->
    <section class="container recommend">
      <div class="recommend-head">
        <h2 class="recommend-title">为你推荐</h2>
        <button class="refresh" type="button" @click="shuffle">换一批</button>
      </div>

      <div class="cards">
        <!-- 60″微课 -->
        <article v-for="card in cards" :key="card.id" class="card">
          <template v-if="card.type === 'video'">
            <span class="card-tag">{{ card.tag }}</span>
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
            <div class="player">
              <button class="play-btn" type="button" aria-label="播放">
                <svg class="icon" viewBox="0 0 32 32" aria-hidden="true">
                  <path d="M24.6 16.9 12.1 26.8c-.38.3-.94.25-1.25-.14a.89.89 0 0 1-.2-.55V5.9c0-.5.4-.9.9-.9.2 0 .4.07.56.2l12.5 10c.38.3.44.86.14 1.25-.04.05-.09.1-.14.13Z" fill="currentColor" />
                </svg>
              </button>
              <div class="player-meta">
                <span class="player-title">{{ card.video.title }}</span>
                <span class="player-time">{{ card.video.duration }}</span>
              </div>
            </div>
          </template>

          <template v-else-if="card.type === 'knowledge'">
            <span class="card-tag">{{ card.tag }}</span>
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
            <div class="knowledge">
              <div class="tabs">
                <button
                  v-for="(tab, i) in card.tabs"
                  :key="tab"
                  class="tab"
                  :class="{ active: card.activeTab === i }"
                  type="button"
                  @click="card.activeTab = i"
                >
                  {{ tab }}
                </button>
              </div>
              <span class="knowledge-note">{{ card.note }}</span>
            </div>
          </template>

          <template v-else-if="card.type === 'quiz'">
            <span class="card-tag">{{ card.tag }}</span>
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
            <div class="quiz">
              <div class="quiz-progress-head">
                <div class="quiz-track">
                  <div class="quiz-fill" :style="{ width: card.progress + '%' }"></div>
                </div>
                <span class="quiz-percent">{{ card.progress }}%</span>
              </div>
              <div class="quiz-options">
                <span v-for="opt in card.options" :key="opt" class="quiz-option">{{ opt }}</span>
              </div>
              <button class="quiz-cta" type="button">开始答题 →</button>
            </div>
          </template>
        </article>
      </div>
    </section>

    <!-- 页脚 -->
    <footer class="footer">
      <div class="container footer-inner">
        <span>STO · AI 数字虚拟教师在线教学平台</span>
        <span>© 2026 STO · 20230144022宁永前 · 毕业设计</span>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import gsap from 'gsap'
import logoUrl from '@/assets/logo.png'
import AmbientBackground from '@/components/AmbientBackground.vue'
import QAvatar from '@/components/QAvatar.vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const homeRef = ref(null)
const prompt = ref('')
const mode = ref('lecture')

// ---------- 顶栏菜单 ----------
const openMenu = ref('')
const settingsRef = ref(null)
const userRef = ref(null)

const ADMIN_SETTINGS = [
  { key: 'system', label: '系统设置' },
  { key: 'course', label: '课程管理' },
  { key: 'courseware', label: '课件管理' },
  { key: 'stats', label: '学情统计' },
  { key: 'user', label: '用户管理' }
]

const STUDENT_SETTINGS = [
  { key: 'system', label: '系统设置' },
  { key: 'my-course', label: '我的课程' },
  { key: 'record', label: '学习记录' },
  { key: 'favorite', label: '我的收藏' }
]

const settingsItems = computed(() => {
  if (!userStore.isLoggedIn) return []
  return userStore.isAdmin ? ADMIN_SETTINGS : STUDENT_SETTINGS
})

function toggleMenu(name) {
  openMenu.value = openMenu.value === name ? '' : name
}

function onMenuItem(item) {
  openMenu.value = ''
  ElMessage.info(`${item.label}功能开发中`)
}

// 课件入口：管理员看全部课件，学生先复用同一页面，后续接入收藏后再区分
function goCourseware() {
  openMenu.value = ''
  router.push('/courses')
}

function onLogout() {
  openMenu.value = ''
  userStore.logout()
  ElMessage.success('已退出登录')
  router.replace('/')
}

function onDocumentClick(event) {
  if (!openMenu.value) return
  const anchor = openMenu.value === 'settings' ? settingsRef.value : userRef.value
  if (anchor && !anchor.contains(event.target)) {
    openMenu.value = ''
  }
}

const cardPool = [
  {
    id: 'micro',
    type: 'video',
    tag: '60″微课',
    title: '光合作用为什么需要光？',
    desc: '王老师用一杯水、一片叶子，讲清光反应与暗反应',
    video: { title: '光反应与暗反应', duration: '01:24' }
  },
  {
    id: 'card',
    type: 'knowledge',
    tag: '知识卡片',
    title: '遇见细胞：生命的积木',
    desc: '从细胞膜到线粒体，一张图看懂细胞结构',
    tabs: ['细胞膜', '细胞核', '线粒体'],
    activeTab: 0,
    note: 'AI 生成 · 细胞结构图'
  },
  {
    id: 'quiz',
    type: 'quiz',
    tag: '随堂测',
    title: '你是“函数高手”吗？',
    desc: '10 道题 · 约 5 分钟 · 即时讲解',
    progress: 40,
    options: ['A. 函数是一段可复用的代码', 'B. 函数只能返回一个值']
  }
]

const cards = ref([...cardPool])

function shuffle() {
  for (let i = cards.value.length - 1; i > 0; i -= 1) {
    const j = Math.floor(Math.random() * (i + 1))
    ;[cards.value[i], cards.value[j]] = [cards.value[j], cards.value[i]]
  }
}

function onSubmit() {
  const text = prompt.value.trim()
  if (!text) {
    ElMessage.info('先输入一个主题，再开始备课吧')
    return
  }
  // TODO：对接后端「智能备课 / 虚拟教师讲解」主链路，先跳转课堂占位页
  ElMessage.success(`已接收主题：${text}`)
  prompt.value = ''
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
      .from('.recommend-head', { y: 14, opacity: 0, duration: 0.5 }, '-=0.3')
      .from('.cards .card', { y: 28, opacity: 0, duration: 0.65, stagger: 0.1 }, '-=0.3')
      .from('.footer-inner', { opacity: 0, duration: 0.5 }, '-=0.25')
  }, homeRef.value)
})

onMounted(() => {
  document.addEventListener('click', onDocumentClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
  introCtx?.revert()
})
</script>

<style scoped>
.home {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  background: var(--sto-bg);
}

/* 背景光层由 AmbientBackground 组件负责，内容整体压在光层之上 */
.topbar,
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

/* 顶栏 */
.topbar {
  position: relative;
  z-index: 2;
  padding: 20px 0;
}
.topbar-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: inherit;
}
.brand-logo {
  width: 44px;
  height: 40px;
  object-fit: contain;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1;
}
.brand-name {
  font-family: var(--sto-font-display);
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 3px;
  color: var(--sto-text-dark);
}
.brand-sub {
  margin-top: 4px;
  font-size: 8.5px;
  letter-spacing: 1.8px;
  color: var(--sto-text-muted);
}
.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* ---------- 顶栏下拉菜单 ---------- */
.menu-anchor {
  position: relative;
}

.menu-panel {
  position: absolute;
  top: calc(100% + 10px);
  right: 0;
  min-width: 196px;
  padding: 10px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(18px);
  box-shadow: 0 20px 44px rgba(22, 35, 59, 0.16), 0 0 0 1px rgba(255, 255, 255, 0.7) inset;
  z-index: 40;
}

.menu-title {
  margin: 4px 8px 8px;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: var(--sto-text-faint);
  text-transform: uppercase;
}

.menu-empty {
  margin: 6px 8px 8px;
  font-size: 12.5px;
  color: var(--sto-text-muted);
  line-height: 1.6;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  padding: 10px 10px;
  border: none;
  border-radius: 11px;
  background: transparent;
  color: var(--sto-text);
  font-size: 13.5px;
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
}

.menu-item:hover {
  background: rgba(109, 74, 255, 0.09);
  color: var(--sto-primary);
  transform: translateX(2px);
}

.menu-item.danger:hover {
  background: rgba(226, 74, 96, 0.1);
  color: #d33a50;
}

.menu-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  opacity: 0.45;
  flex: none;
}

.menu-arrow {
  margin-left: auto;
  font-size: 12px;
  opacity: 0.4;
}

.user-pill,
.pill.user-pill {
  gap: 8px;
  padding-left: 6px;
  padding-right: 13px;
  background: var(--sto-glass);
  color: var(--sto-text);
  box-shadow: 0 4px 12px rgba(22, 35, 59, 0.05);
}

.pill.user-pill:hover {
  color: var(--sto-primary);
  box-shadow: 0 10px 24px rgba(22, 35, 59, 0.1), 0 0 0 1px rgba(109, 74, 255, 0.08);
}

.user-name {
  max-width: 92px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.caret {
  width: 12px;
  height: 12px;
  opacity: 0.55;
}

.user-panel {
  min-width: 208px;
}

.user-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 8px 12px;
  margin-bottom: 4px;
  border-bottom: 1px solid rgba(43, 74, 122, 0.08);
}

.user-meta-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.user-meta-text strong {
  font-size: 13.5px;
  color: var(--sto-text-dark);
}

.user-meta-text em {
  font-style: normal;
  font-size: 11.5px;
  color: var(--sto-primary);
}

.menu-enter-active,
.menu-leave-active {
  transition: opacity 0.2s ease, transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1);
  transform-origin: top right;
}
.menu-enter-from,
.menu-leave-to {
  opacity: 0;
  transform: translateY(-6px) scale(0.97);
}

@media (max-width: 640px) {
  .user-name {
    display: none;
  }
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

.login-pill {
  background: var(--sto-primary);
  color: #fff;
  font-weight: 500;
  box-shadow: var(--sto-shadow-pop);
}
.login-pill:hover {
  box-shadow: 0 14px 32px rgba(109, 74, 255, 0.35),
              0 0 0 1px rgba(255, 255, 255, 0.1) inset;
  background: var(--sto-primary-dark);
}
.login-pill::after {
  /* 主按钮光晕比 ghost 更亮更大 */
  bottom: -10px;
  height: 14px;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.7) 0%,
    rgba(109, 74, 255, 0.28) 45%,
    rgba(109, 74, 255, 0) 75%
  );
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
.hero-subtitle {
  margin: 12px 0 0;
  font-size: 13.5px;
  color: var(--sto-text-muted);
}

/* 输入卡片 */
.composer {
  width: 100%;
  margin-top: 40px;
  padding: 36px 48px 20px;
  background: var(--sto-glass);
  border-radius: var(--sto-radius-lg);
  box-shadow: var(--sto-shadow-card-lg);
  text-align: left;
}
.composer-input {
  width: 100%;
  border: none;
  outline: none;
  background: transparent;
  font-family: var(--sto-font);
  font-size: 16px;
  color: var(--sto-text-dark);
}
.composer-input::placeholder {
  color: var(--sto-text-faint);
}
.composer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 28px;
}
.mode-chips {
  display: flex;
  align-items: center;
  gap: 12px;
}
/* chip（模式切换）：hover 放大 + 底部光效 */
.chip {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 18px;
  border: none;
  border-radius: var(--sto-radius-pill);
  background: rgba(255, 255, 255, 0.7);
  color: var(--sto-text);
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              background 0.22s ease,
              color 0.22s ease,
              box-shadow 0.22s ease;
}
.chip::after {
  content: '';
  position: absolute;
  left: 15%;
  right: 15%;
  bottom: -6px;
  height: 8px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.35) 0%,
    rgba(109, 74, 255, 0) 70%
  );
  opacity: 0;
  filter: blur(2px);
  transform: scaleX(0.6);
  transition: opacity 0.22s ease, transform 0.22s ease;
  z-index: -1;
  pointer-events: none;
}
.chip:hover {
  transform: translateY(-2px) scale(1.05);
  background: rgba(255, 255, 255, 0.85);
  box-shadow: 0 8px 18px rgba(22, 35, 59, 0.08);
}
.chip:hover::after {
  opacity: 1;
  transform: scaleX(1);
}
.chip:active {
  transform: translateY(0) scale(0.97);
}
.chip .icon {
  width: 15px;
  height: 15px;
  transition: transform 0.2s ease;
}
.chip:hover .icon {
  transform: rotate(-8deg) scale(1.05);
}
.chip.active {
  background: var(--sto-primary-soft);
  color: var(--sto-primary);
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.15);
}
.chip.active:hover {
  box-shadow: 0 12px 26px rgba(109, 74, 255, 0.25);
}
.chip.active::after {
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.55) 0%,
    rgba(109, 74, 255, 0) 70%
  );
}

/* send-btn（圆形发送）：hover 放大 + 脉冲光环 + 底部光效 */
.send-btn {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border: none;
  border-radius: 50%;
  background: var(--sto-primary);
  color: #fff;
  cursor: pointer;
  box-shadow: var(--sto-shadow-pop);
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease;
}
/* 脉冲环：默认隐藏，hover 时扩散 */
.send-btn::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 50%;
  border: 2px solid var(--sto-primary);
  opacity: 0;
  transform: scale(0.6);
  transition: opacity 0.3s ease, transform 0.3s ease;
}
/* 底部光效 */
.send-btn::after {
  content: '';
  position: absolute;
  left: -2px;
  right: -2px;
  bottom: -12px;
  height: 16px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.55) 0%,
    rgba(109, 74, 255, 0.2) 40%,
    rgba(109, 74, 255, 0) 75%
  );
  opacity: 0;
  filter: blur(2px);
  transition: opacity 0.22s ease, transform 0.22s ease;
  z-index: -1;
  pointer-events: none;
}
.send-btn:hover {
  transform: translateY(-3px) scale(1.1);
  box-shadow: 0 18px 36px rgba(109, 74, 255, 0.45);
}
.send-btn:hover::before {
  opacity: 0.45;
  transform: scale(1.5);
}
.send-btn:hover::after {
  opacity: 1;
  transform: scale(1.1);
}
.send-btn:active {
  transform: translateY(0) scale(0.92);
}
.send-btn:active::before {
  opacity: 0;
}
.send-btn .icon {
  width: 20px;
  height: 20px;
  transition: transform 0.2s ease;
}
.send-btn:hover .icon {
  transform: translateY(-2px);
}

/* 支持入口 */
.support-pills {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 24px;
}

/* 推荐 */
.recommend {
  margin-top: 72px;
  padding-bottom: 32px;
}
.recommend-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
}
.recommend-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--sto-text-dark);
}
.refresh {
  border: none;
  background: transparent;
  color: var(--sto-primary);
  font-size: 12.5px;
  font-family: var(--sto-font);
  cursor: pointer;
}

/* 卡片 */
.cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.card {
  position: relative;
  isolation: isolate;
  padding: 24px 24px 20px;
  background: var(--sto-card);
  border-radius: var(--sto-radius-md);
  box-shadow: var(--sto-shadow-card);
  display: flex;
  flex-direction: column;
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.3s ease,
              background 0.3s ease;
}
/* 卡片 hover：整体抬升 + 边框泛紫 + 底部光晕 */
.card::after {
  content: '';
  position: absolute;
  left: 14%;
  right: 14%;
  bottom: -10px;
  height: 18px;
  border-radius: 50%;
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.3) 0%,
    rgba(109, 74, 255, 0.1) 45%,
    rgba(109, 74, 255, 0) 75%
  );
  opacity: 0;
  filter: blur(3px);
  transition: opacity 0.3s ease;
  z-index: -1;
  pointer-events: none;
}
.card:hover {
  transform: translateY(-8px) scale(1.015);
  background: rgba(255, 255, 255, 0.8);
  box-shadow: 0 20px 44px rgba(22, 35, 59, 0.13),
              0 0 0 1px rgba(109, 74, 255, 0.16);
}
.card:hover::after {
  opacity: 1;
}
.card:hover .card-title {
  color: var(--sto-primary);
  transition: color 0.25s ease;
}
.card:hover .card-tag {
  background: rgba(109, 74, 255, 0.18);
}
.card-tag {
  align-self: flex-start;
  padding: 4px 12px;
  border-radius: var(--sto-radius-pill);
  background: var(--sto-primary-soft);
  color: var(--sto-primary);
  font-size: 9.5px;
  font-weight: 500;
  line-height: 1.3;
}
.card-title {
  margin: 20px 0 0;
  font-size: 16px;
  font-weight: 600;
  line-height: 22px;
  color: var(--sto-text-dark);
}
.card-desc {
  margin: 6px 0 0;
  font-size: 11.5px;
  line-height: 17px;
  color: var(--sto-text-muted);
  min-height: 34px;
}

/* 微课播放器 */
.player {
  position: relative;
  margin-top: 16px;
  height: 92px;
  border-radius: var(--sto-radius-sm);
  background: var(--sto-dark-surface);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #fff;
}
.play-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
  cursor: pointer;
}
.play-btn .icon {
  width: 12px;
  height: 12px;
}
.player-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  text-align: left;
}
.player-title {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.85);
}
.player-time {
  font-size: 9.5px;
  color: rgba(255, 255, 255, 0.6);
}

/* 知识卡片 */
.knowledge {
  margin-top: 16px;
  height: 92px;
  border-radius: var(--sto-radius-sm);
  background: var(--sto-primary-soft);
  padding: 12px;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  gap: 10px;
}
.tabs {
  display: flex;
  gap: 6px;
}
.tab {
  height: 26px;
  padding: 0 12px;
  border: none;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.7);
  color: var(--sto-text);
  font-size: 9px;
  font-family: var(--sto-font);
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}
.tab.active {
  background: var(--sto-white);
  color: var(--sto-primary);
}
.knowledge-note {
  font-size: 8.5px;
  color: var(--sto-text-faint);
}

/* 随堂测 */
.quiz {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.quiz-progress-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.quiz-track {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  background: #dce5f2;
  overflow: hidden;
}
.quiz-fill {
  height: 100%;
  border-radius: 3px;
  background: var(--sto-primary);
}
.quiz-percent {
  font-size: 9.5px;
  color: var(--sto-primary);
}
.quiz-options {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.quiz-option {
  height: 36px;
  padding: 0 14px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.65);
  font-size: 11px;
  line-height: 36px;
  color: var(--sto-text);
}
.quiz-cta {
  align-self: flex-start;
  border: none;
  background: transparent;
  color: var(--sto-primary);
  font-size: 12.5px;
  font-weight: 500;
  font-family: var(--sto-font);
  cursor: pointer;
}

/* 页脚 */
.footer {
  position: relative;
  z-index: 2;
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
  .cards {
    grid-template-columns: 1fr;
  }
  .support-pills {
    flex-wrap: wrap;
    justify-content: center;
  }
}

/* 无障碍：用户开启了「减少动效」时降级为静态 */
@media (prefers-reduced-motion: reduce) {
  .pill, .pill::after, .chip, .chip::after,
  .send-btn, .send-btn::before, .send-btn::after,
  .card, .card::after,
  .pill .icon, .chip .icon, .send-btn .icon {
    transition: none !important;
    transform: none !important;
    opacity: 1 !important;
  }
}
</style>
