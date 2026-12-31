<template>
  <header class="topbar">
    <div class="container topbar-inner">
      <a class="brand" href="/" :aria-label="$t('home.footerPlatform')">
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
            <span>{{ $t('settings.title') }}</span>
          </button>

          <Transition name="menu">
            <div v-if="openMenu === 'settings'" class="menu-panel settings-panel">
              <p class="menu-title">{{ $t('settings.title') }}</p>

              <div class="pref-block">
                <div class="pref-row">
                  <span class="pref-label">{{ $t('settings.theme') }}</span>
                  <div class="pref-seg theme-seg">
                    <button
                      type="button"
                      :class="{ active: theme === 'light' }"
                      :title="$t('settings.light')"
                      :aria-label="$t('settings.light')"
                      @click="setTheme('light')"
                    >
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <circle cx="12" cy="12" r="4" fill="none" stroke="currentColor" stroke-width="1.6" />
                        <path d="M12 2v2.5M12 19.5V22M2 12h2.5M19.5 12H22M4.9 4.9l1.8 1.8M17.3 17.3l1.8 1.8M19.1 4.9l-1.8 1.8M6.7 17.3l-1.8 1.8" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                      </svg>
                    </button>
                    <button
                      type="button"
                      :class="{ active: theme === 'dark' }"
                      :title="$t('settings.dark')"
                      :aria-label="$t('settings.dark')"
                      @click="setTheme('dark')"
                    >
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                      </svg>
                    </button>
                    <button
                      type="button"
                      :class="{ active: theme === 'system' }"
                      :title="$t('settings.followSystem')"
                      :aria-label="$t('settings.followSystem')"
                      @click="setTheme('system')"
                    >
                      <svg viewBox="0 0 24 24" aria-hidden="true">
                        <rect x="3" y="4" width="18" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                        <path d="M9 20h6M12 16v4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                      </svg>
                    </button>
                  </div>
                </div>
                <div class="pref-row">
                  <span class="pref-label">{{ $t('settings.language') }}</span>
                  <div class="pref-seg lang-seg">
                    <button type="button" :class="{ active: locale === 'zh-CN' }" @click="setLocale('zh-CN')">
                      {{ $t('settings.chinese') }}
                    </button>
                    <button type="button" :class="{ active: locale === 'en-US' }" @click="setLocale('en-US')">
                      {{ $t('settings.english') }}
                    </button>
                    <button type="button" :class="{ active: locale === 'ja-JP' }" @click="setLocale('ja-JP')">
                      {{ $t('settings.japanese') }}
                    </button>
                  </div>
                </div>
                <div class="pref-row">
                  <span class="pref-label">{{ $t('settings.ayou') }}</span>
                  <div class="pref-seg ayou-seg">
                    <button type="button" :class="{ active: ayouEnabled }" @click="ayouEnabled = true">
                      {{ $t('settings.on') }}
                    </button>
                    <button type="button" :class="{ active: !ayouEnabled }" @click="ayouEnabled = false">
                      {{ $t('settings.off') }}
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </Transition>
        </div>

        <button
          v-if="!userStore.isLoggedIn"
          class="pill login-pill"
          type="button"
          @click="$router.push('/login')"
        >
          {{ $t('common.login') }}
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
                <button
                  class="user-meta-avatar"
                  type="button"
                  :title="$t('account.title')"
                  :aria-label="$t('account.title')"
                  @click.stop="openProfile"
                >
                  <QAvatar :size="38" />
                  <span class="avatar-edit">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <path d="M4 20h4L18.5 9.5a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                    </svg>
                  </span>
                </button>
                <div class="user-meta-text">
                  <strong>{{ userStore.displayName }}</strong>
                  <em>{{ userStore.isAdmin ? $t('common.admin') : $t('common.student') }}</em>
                </div>
              </div>
              <button class="menu-item" type="button" @click="goCourseware">
                <span class="menu-dot"></span>
                <span>{{ userStore.isAdmin ? $t('settings.courseware') : $t('settings.myCourseware') }}</span>
              </button>
              <button class="menu-item" type="button" @click="goTeachers">
                <span class="menu-dot"></span>
                <span>{{ userStore.isAdmin ? $t('settings.teacher') : $t('settings.chooseTeacher') }}</span>
              </button>
              <div ref="historyRef" class="history-wrap" @mouseenter="openHistory" @mouseleave="onHistoryLeave">
                <button class="menu-item" type="button" @click.stop="toggleHistoryPin">
                  <span class="menu-dot"></span>
                  <span>{{ $t('settings.history') }}</span>
                  <span class="menu-arrow">‹</span>
                </button>
                <Transition name="menu">
                  <div v-if="historyOpen" class="history-flyout">
                    <p class="menu-title">{{ $t('settings.history') }}</p>
                    <p v-if="historyLoading" class="history-empty">{{ $t('settings.historyLoading') }}</p>
                    <p v-else-if="!historyGroups.length" class="history-empty">{{ $t('settings.historyEmpty') }}</p>
                    <div v-else class="history-scroll">
                      <div v-for="group in historyGroups" :key="group.label" class="history-group">
                        <p class="history-date">{{ group.label }}</p>
                        <div v-for="conv in group.items" :key="conv.conversationId" class="history-row">
                          <button class="history-link" type="button" :title="conv.title" @click="openConversation(conv)">
                            {{ conv.title }}
                          </button>
                          <span class="history-tools">
                            <button type="button" :title="$t('settings.historyRename')" @click.stop="renameConversation(conv)">
                              <svg viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M4 20h4l10.5-10.5a2.1 2.1 0 0 0-3-3L5 17v3Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                              </svg>
                            </button>
                            <button type="button" :title="$t('course.delete')" @click.stop="removeConversation(conv)">
                              <svg viewBox="0 0 24 24" aria-hidden="true">
                                <path d="M5 7h14M10 7V5h4v2M7 7l1 12h8l1-12" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
                              </svg>
                            </button>
                          </span>
                        </div>
                      </div>
                    </div>
                  </div>
                </Transition>
              </div>
              <button class="menu-item danger" type="button" @click="onLogout">
                <span class="menu-dot"></span>
                <span>{{ $t('common.logout') }}</span>
              </button>
            </div>
          </Transition>
        </div>
      </div>
    </div>
  </header>

  <HomeHistoryDialog
    v-model="historyDialogVisible"
    v-model:title="historyTitleInput"
    :mode="historyDialogMode"
    :conversation="historyDialogConv"
    @confirm="confirmHistoryDialog"
  />

  <HomeProfileDialog v-model="profileVisible" />
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import logoUrl from '@/assets/logo.png'
import QAvatar from '@/components/QAvatar.vue'
import HomeHistoryDialog from '@/components/home/HomeHistoryDialog.vue'
import HomeProfileDialog from '@/components/home/HomeProfileDialog.vue'
import { useUserStore } from '@/stores/user'
import { setLocale } from '@/i18n'
import { useTheme } from '@/composables/useTheme'
import { useAyou } from '@/composables/useAyou'
import { deletePrepConversation, listPrepConversations, renamePrepConversation } from '@/api'

const router = useRouter()
const userStore = useUserStore()
const { t, locale } = useI18n()
const { theme, setTheme } = useTheme()
const { enabled: ayouEnabled } = useAyou()

// ---------- 顶栏菜单 ----------
const openMenu = ref('')
const settingsRef = ref(null)
const userRef = ref(null)

function toggleMenu(name) {
  openMenu.value = openMenu.value === name ? '' : name
}

// 课件入口：管理员看全部课件，学生先复用同一页面
function goCourseware() {
  openMenu.value = ''
  router.push('/courses')
}

// 教师入口：管理员维护教师，学生选择喜欢的教师
function goTeachers() {
  openMenu.value = ''
  router.push('/teachers')
}

// ---------- 账号信息编辑 ----------
const profileVisible = ref(false)

function openProfile() {
  openMenu.value = ''
  profileVisible.value = true
}

// ---------- 历史对话（备课记忆存 Redis） ----------
const historyOpen = ref(false)
const historyLoading = ref(false)
const historyList = ref([])
// 点击「历史对话」后固定展开，鼠标移开也不收起
const historyPinned = ref(false)
const historyRef = ref(null)
const historyDialogVisible = ref(false)
const historyDialogMode = ref('rename')
const historyDialogConv = ref(null)
const historyTitleInput = ref('')

const historyGroups = computed(() => {
  const groups = new Map()
  for (const conv of historyList.value) {
    const date = new Date(conv.updatedAt || Date.now())
    const label = `${date.getFullYear()}年${date.getMonth() + 1}月${date.getDate()}日`
    if (!groups.has(label)) groups.set(label, [])
    groups.get(label).push(conv)
  }
  return Array.from(groups, ([label, items]) => ({ label, items }))
})

async function loadHistory() {
  if (!userStore.token) return
  historyLoading.value = true
  try {
    const res = await listPrepConversations()
    historyList.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    historyList.value = []
  } finally {
    historyLoading.value = false
  }
}

function openHistory() {
  openMenu.value = 'user'
  historyOpen.value = true
  if (!historyLoading.value) loadHistory()
}

// 鼠标移出时，只有未固定才收起
function onHistoryLeave() {
  if (!historyPinned.value) historyOpen.value = false
}

function toggleHistoryPin() {
  historyPinned.value = !historyPinned.value
  if (historyPinned.value) {
    openHistory()
  } else {
    historyOpen.value = false
  }
}

function closeHistory() {
  historyPinned.value = false
  historyOpen.value = false
}

function renameConversation(conv) {
  historyDialogConv.value = conv
  historyDialogMode.value = 'rename'
  historyTitleInput.value = conv.title || ''
  historyDialogVisible.value = true
}

function removeConversation(conv) {
  historyDialogConv.value = conv
  historyDialogMode.value = 'delete'
  historyDialogVisible.value = true
}

async function confirmHistoryDialog() {
  const conv = historyDialogConv.value
  if (!conv) return
  if (historyDialogMode.value === 'rename') {
    const title = historyTitleInput.value.trim()
    if (!title) return
    try {
      await renamePrepConversation(conv.conversationId, title)
      conv.title = title
      ElMessage.success(t('settings.historyRenamed'))
      historyDialogVisible.value = false
    } catch (e) {
      // 请求失败时保持弹窗，由拦截器提示
    }
    return
  }
  try {
    await deletePrepConversation(conv.conversationId)
    historyList.value = historyList.value.filter((item) => item.conversationId !== conv.conversationId)
    ElMessage.success(t('settings.historyDeleted'))
    historyDialogVisible.value = false
  } catch (e) {
    ElMessage.warning(t('settings.historyEmpty'))
  }
}

function openConversation(conv) {
  openMenu.value = ''
  closeHistory()
  router.push({
    name: 'classroom',
    params: { id: 'new' },
    query: { mode: 'prep', title: conv.title, conversationId: conv.conversationId }
  })
}

function onLogout() {
  openMenu.value = ''
  userStore.logout()
  ElMessage.success(t('settings.loggedOut'))
  router.replace('/')
}

function onDocumentClick(event) {
  if (!openMenu.value) return
  const anchor = openMenu.value === 'settings' ? settingsRef.value : userRef.value
  if (anchor && !anchor.contains(event.target)) {
    openMenu.value = ''
    closeHistory()
  }
}

onMounted(() => {
  document.addEventListener('click', onDocumentClick)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
})
</script>

<style scoped>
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

.settings-panel {
  min-width: 196px;
  padding: 8px;
  max-width: calc(100vw - 32px);
}

.menu-title {
  margin: 4px 8px 6px;
  font-size: 11px;
  letter-spacing: 0.12em;
  color: var(--sto-text-faint);
  text-transform: uppercase;
}

/* 主题 / 语言偏好 */
.pref-block {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 2px 6px 5px;
}

/* 标签固定列宽 + 固定间距：三行开关左边缘对齐，标签不会被两端对齐拉远 */
.pref-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pref-label {
  flex: none;
  width: 56px;
  font-size: 12px;
  white-space: nowrap;
  color: var(--sto-text-muted);
}

.pref-seg {
  display: grid;
  width: 96px;
  flex: none;
  padding: 2px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.06);
}

.theme-seg {
  grid-template-columns: repeat(3, 1fr);
}

/* 三语按钮用 CN/EN/JA 短标签，挤在 .pref-seg 固定的 96px 内；字号沿用默认 12px */
.lang-seg {
  grid-template-columns: repeat(3, 1fr);
}
.lang-seg button {
  min-width: 0;
}

/* 阿优开关只有两个选项：条宽与上面两行一致，但均分两列 */
.ayou-seg {
  grid-template-columns: repeat(2, 1fr);
}

.pref-seg button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 26px;
  padding: 0;
  border: none;
  border-radius: var(--sto-radius-pill);
  background: transparent;
  color: var(--sto-text-muted);
  font-family: var(--sto-font);
  font-size: 12px;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.pref-seg button svg {
  width: 15px;
  height: 15px;
}

.pref-seg button.active {
  background: var(--sto-primary);
  color: #fff;
  box-shadow: 0 4px 10px rgba(109, 74, 255, 0.28);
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

/* 历史对话：二级飞出面板 */
.history-wrap {
  position: relative;
}
.history-flyout {
  position: absolute;
  right: calc(100% + 8px);
  top: 0;
  display: flex;
  flex-direction: column;
  width: 248px;
  max-height: 340px;
  padding: 8px 8px 10px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(18px);
  box-shadow: 0 18px 40px rgba(22, 35, 59, 0.16), 0 0 0 1px rgba(255, 255, 255, 0.7) inset;
  z-index: 41;
}
.history-scroll {
  overflow-y: auto;
  max-height: 280px;
}
.history-group + .history-group {
  margin-top: 6px;
}
.history-date {
  margin: 8px 8px 4px;
  font-size: 11px;
  color: var(--sto-text-faint);
  letter-spacing: 0.04em;
}
.history-row {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0 4px;
  border-radius: 9px;
}
.history-row:hover {
  background: rgba(109, 74, 255, 0.08);
}
.history-link {
  flex: 1;
  min-width: 0;
  padding: 7px 6px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--sto-text);
  font-family: var(--sto-font);
  font-size: 12.5px;
  text-align: left;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
}
.history-tools {
  display: flex;
  gap: 2px;
  opacity: 0;
  transition: opacity 0.15s ease;
}
.history-row:hover .history-tools {
  opacity: 1;
}
.history-tools button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  padding: 0;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--sto-text-faint);
  cursor: pointer;
}
.history-tools button:hover {
  background: rgba(109, 74, 255, 0.14);
  color: var(--sto-primary);
}
.history-tools svg {
  width: 13px;
  height: 13px;
}
.history-empty {
  margin: 10px 10px 6px;
  font-size: 12px;
  color: var(--sto-text-faint);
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

/* 头像可点击：悬停显示编辑蒙层 */
.user-meta-avatar {
  position: relative;
  flex: none;
  width: 38px;
  height: 38px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.user-meta-avatar:hover {
  transform: scale(1.05);
}

.avatar-edit {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: rgba(10, 17, 32, 0.45);
  color: #fff;
  opacity: 0;
  transition: opacity 0.18s ease;
}

.avatar-edit svg {
  width: 15px;
  height: 15px;
}

.user-meta-avatar:hover .avatar-edit,
.user-meta-avatar:focus-visible .avatar-edit {
  opacity: 1;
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
@media (prefers-reduced-motion: reduce) {
  .pill, .pill::after, .pill .icon {
    transition: none !important;
    transform: none !important;
    opacity: 1 !important;
  }
}
html[data-theme='dark'] .menu-panel {
  background: rgba(22, 31, 52, 0.96);
  box-shadow: 0 20px 44px rgba(0, 0, 0, 0.5), 0 0 0 1px rgba(255, 255, 255, 0.06) inset;
}

html[data-theme='dark'] .history-flyout {
  background: rgba(22, 31, 52, 0.98);
  box-shadow: 0 20px 44px rgba(0, 0, 0, 0.55), 0 0 0 1px rgba(255, 255, 255, 0.06) inset;
}
html[data-theme='dark'] .history-row:hover {
  background: rgba(124, 92, 255, 0.16);
}

html[data-theme='dark'] .pref-seg {
  background: rgba(255, 255, 255, 0.08);
}

html[data-theme='dark'] .ghost-pill,
html[data-theme='dark'] .user-pill,
html[data-theme='dark'] .pill.user-pill {
  background: rgba(124, 92, 255, 0.16);
  border: 1px solid rgba(124, 92, 255, 0.32);
  color: #e3ddff;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.28);
}

html[data-theme='dark'] .ghost-pill:hover,
html[data-theme='dark'] .pill.user-pill:hover {
  background: rgba(124, 92, 255, 0.26);
  border-color: rgba(124, 92, 255, 0.5);
  color: #fff;
}

html[data-theme='dark'] .menu-item.danger:hover {
  background: rgba(226, 74, 96, 0.18);
  color: #ff8193;
}
</style>
