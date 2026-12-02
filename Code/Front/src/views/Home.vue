<template>
  <div class="home">
    <!-- 背景装饰：网格与柔光圆 -->
    <div class="bg-grid" aria-hidden="true"></div>
    <div class="blob blob-1" aria-hidden="true"></div>
    <div class="blob blob-2" aria-hidden="true"></div>
    <div class="blob blob-3" aria-hidden="true"></div>
    <div class="blob blob-4" aria-hidden="true"></div>

    <!-- 顶栏 -->
    <header class="topbar">
      <div class="container topbar-inner">
        <a class="brand" href="/" aria-label="STO 首页">
          <img class="brand-logo" :src="logoUrl" alt="STO logo" />
          <span class="brand-text">
            <span class="brand-name">STO</span>
            <span class="brand-sub">AI CLASSROOM</span>
          </span>
        </a>

        <div class="topbar-actions">
          <button class="pill ghost-pill" type="button">
            <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
              <path d="M24 11c-5 0-9 4-9 9v6.5l-3 5V37h24v-5.5l-3-5V20c0-5-4-9-9-9Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
              <path d="M24 8v3" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
              <circle cx="24" cy="8" r="2" stroke="currentColor" stroke-width="4" />
            </svg>
            <span>设置</span>
          </button>
          <button class="pill login-pill" type="button" @click="$router.push('/login')">登录</button>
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
        <span>© 2026 STO · 毕业设计原型</span>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import logoUrl from '@/assets/logo.png'

const prompt = ref('')
const mode = ref('lecture')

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
</script>

<style scoped>
.home {
  position: relative;
  min-height: 100vh;
  overflow: hidden;
  background: var(--sto-bg);
}

/* 背景网格 */
.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(43, 74, 122, 0.04) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(43, 74, 122, 0.04) 1px, transparent 1px);
  background-size: 160px 160px;
  pointer-events: none;
}

/* 柔光圆 */
.blob {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}
.blob-1 {
  width: 500px;
  height: 500px;
  left: -80px;
  top: -120px;
  background: rgba(255, 255, 255, 0.5);
}
.blob-2 {
  width: 460px;
  height: 460px;
  right: -60px;
  top: -80px;
  background: rgba(198, 217, 240, 0.48);
}
.blob-3 {
  width: 520px;
  height: 520px;
  left: 40px;
  bottom: -220px;
  background: rgba(255, 255, 255, 0.4);
}
.blob-4 {
  width: 400px;
  height: 400px;
  right: 60px;
  bottom: -100px;
  background: rgba(216, 230, 247, 0.48);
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
  width: 40px;
  height: 40px;
  border-radius: 12px;
  object-fit: cover;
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

/* 通用 pill */
.pill {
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
  transition: transform 0.15s ease, box-shadow 0.15s ease, background 0.15s ease;
}
.pill:hover {
  transform: translateY(-1px);
}
.pill .icon {
  width: 15px;
  height: 15px;
}
.ghost-pill {
  background: var(--sto-glass);
  color: var(--sto-text);
  box-shadow: 0 4px 12px rgba(22, 35, 59, 0.05);
}
.login-pill {
  background: var(--sto-primary);
  color: #fff;
  font-weight: 500;
  box-shadow: var(--sto-shadow-pop);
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
.chip {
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
  transition: background 0.15s ease, color 0.15s ease;
}
.chip .icon {
  width: 15px;
  height: 15px;
}
.chip.active {
  background: var(--sto-primary-soft);
  color: var(--sto-primary);
}
.send-btn {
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
  transition: transform 0.15s ease;
}
.send-btn:hover {
  transform: translateY(-1px);
}
.send-btn .icon {
  width: 20px;
  height: 20px;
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
  padding: 24px 24px 20px;
  background: var(--sto-card);
  border-radius: var(--sto-radius-md);
  box-shadow: var(--sto-shadow-card);
  display: flex;
  flex-direction: column;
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
</style>
