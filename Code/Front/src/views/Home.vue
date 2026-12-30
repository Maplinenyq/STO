<template>
  <div ref="homeRef" class="home">
    <!-- 背景：网格 + 椭圆轨道 + 文具/电脑/AI 元素 -->
    <CanvasBackground anchor=".composer" />
    <!-- 鼠标跟随聚光（GPU 合成，不触发重绘） -->
    <MouseSpotlight />

    <!-- 顶栏 -->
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
        <input
          class="composer-input"
          v-model="prompt"
          type="text"
          :placeholder="$t('home.placeholder')"
          @keyup.enter="onSubmit"
        />
        <div class="composer-toolbar">
          <div class="mode-chips">
            <button
              class="chip"
              :class="{ active: mode === 'prep' }"
              type="button"
              @click="mode = 'prep'"
            >
              <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
                <path d="M27.8 5.2c.06-.07.18-.03.18.09L28 21l10.8-.03c.09 0 .13.1.08.17L20.2 42.8c-.06.07-.18.03-.18-.09L20 27l-10.8.03c-.09 0-.13-.1-.08-.17L27.8 5.2Z" fill="none" stroke="currentColor" stroke-width="4" />
              </svg>
              {{ $t('home.prep') }}
            </button>
            <button
              class="chip"
              :class="{ active: mode === 'chat' }"
              type="button"
              @click="mode = 'chat'"
            >
              <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M21 12c0 4.4-4 8-9 8-1.1 0-2.2-.2-3.2-.5L4 21l1.4-3.7C4.5 16 4 14.1 4 12c0-4.4 4-8 9-8s8 3.6 8 8Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
              </svg>
              {{ $t('home.chatWithSto') }}
            </button>
            <span class="chip-divider" aria-hidden="true"></span>
            <button
              class="attach-btn"
              type="button"
              :title="$t('home.addAttachment')"
              :aria-label="$t('home.addAttachment')"
              @click="fileInput?.click()"
            >
              <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
                <path d="M20 11.5 11.6 20a5 5 0 0 1-7-7l8.7-8.7a3.4 3.4 0 0 1 4.8 4.8l-8.5 8.5a1.8 1.8 0 0 1-2.6-2.6l7.9-7.9" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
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
            <button
              class="voice-btn"
              :class="{ recording: voiceState === 'recording', busy: voiceState === 'recognizing' }"
              type="button"
              :title="voiceTitle"
              :aria-label="voiceTitle"
              :disabled="voiceState === 'recognizing'"
              @click="toggleVoice"
            >
              <span v-if="voiceState === 'recording'" class="voice-waves" aria-hidden="true"><i></i><i></i><i></i></span>
              <svg v-else class="icon" viewBox="0 0 24 24" aria-hidden="true">
                <rect x="9" y="3" width="6" height="11" rx="3" fill="none" stroke="currentColor" stroke-width="1.8" />
                <path d="M5 11a7 7 0 0 0 14 0M12 18v3" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
              </svg>
            </button>
            <button class="send-btn" type="button" :aria-label="$t('home.send')" @click="onSubmit">
              <svg class="icon" viewBox="0 0 48 48" aria-hidden="true">
                <path d="M24 6v36" stroke="currentColor" stroke-width="4" stroke-linecap="round" />
                <path d="M12 18 24 6l12 12" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </button>
          </div>
        </div>
      </div>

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
      <div v-if="hasSearched" class="search-results-view">
        <!-- 检索中：骨架屏 + 旋转搜索图标，避免长时间空白等待 -->
        <div v-if="searching" class="search-skeleton" aria-live="polite">
          <div class="skeleton-head">
            <svg class="search-spinner" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" stroke-dasharray="22 14" stroke-linecap="round" />
              <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            <span>{{ $t('home.searching', { keyword: submittedKeyword }) }}</span>
          </div>
          <div class="skeleton-grid">
            <div v-for="i in 8" :key="i" class="skeleton-card">
              <div class="skeleton-cover"></div>
              <div class="skeleton-line"></div>
            </div>
          </div>
        </div>

        <template v-else>
          <div class="search-result-head">
            <h2 class="section-title">{{ $t('home.searchResultTitle', { keyword: submittedKeyword }) }}</h2>
            <span>{{ $t('home.totalCourses', { n: searchTotal }) }}</span>
          </div>
          <div v-if="searchResults.length" :key="'search-' + searchToken" class="search-result-grid">
            <article
              v-for="c in searchResults"
              :key="c.id"
              class="mini-card search-result-card"
              @click="openCourse(c)"
            >
              <div class="mini-cover">
                <img v-if="covers[c.id]" :src="covers[c.id]" :alt="stripExt(c.fileName)" />
                <span class="view-badge" :title="$t('common.views', { n: c.viewCount || 0 })">
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
                    <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
                  </svg>
                  {{ c.viewCount || 0 }}
                </span>
                <span class="page-chip">{{ $t('common.pages', { n: c.slideCount }) }}</span>
              </div>
              <div class="search-result-footer">
                <h3 class="mini-title">{{ stripExt(c.fileName) }}</h3>
              </div>
            </article>
          </div>
          <el-empty v-else :description="$t('home.noResult')" />
        </template>
      </div>

      <template v-else>
        <div class="recommend-head">
          <h2 class="section-title">{{ $t('home.forYou') }}</h2>
          <button class="refresh" type="button" :disabled="recommendLoading" @click="loadRecommend">{{ $t('home.refresh') }}</button>
        </div>

        <div v-if="recommendList.length" :key="'rec-' + recommendToken" class="discover-grid" v-loading="recommendLoading">
        <!-- 轮播 -->
        <div class="featured" @mouseenter="stopAuto" @mouseleave="startAuto">
          <button class="featured-cover" type="button" @click="openCourse(featured)">
            <img v-if="covers[featured.id]" :src="covers[featured.id]" :alt="stripExt(featured.fileName)" />
            <span class="view-badge" :title="$t('common.views', { n: featured.viewCount || 0 })">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
                <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
              </svg>
              {{ featured.viewCount || 0 }}
            </span>
            <span class="page-chip">{{ $t('common.pages', { n: featured.slideCount }) }}</span>
          </button>
          <div class="featured-footer">
            <h3 class="featured-title">{{ stripExt(featured.fileName) }}</h3>
            <div class="carousel-bar">
              <div class="dots">
                <button
                  v-for="(c, i) in carouselList"
                  :key="c.id"
                  class="dot"
                  :class="{ active: i === activeIndex }"
                  type="button"
                  :aria-label="$t('home.slideTo', { n: i + 1 })"
                  @click="goSlide(i)"
                ></button>
              </div>
              <div class="arrows">
                <button class="arrow-btn" type="button" :aria-label="$t('home.prevCourse')" @click="goSlide(activeIndex - 1)">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m14 6-6 6 6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
                </button>
                <button class="arrow-btn" type="button" :aria-label="$t('home.nextCourse')" @click="goSlide(activeIndex + 1)">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m10 6 6 6-6 6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" /></svg>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 随机小卡片 -->
        <div class="mini-cards">
          <article v-for="c in miniList" :key="c.id" class="mini-card" @click="openCourse(c)">
            <div class="mini-cover">
              <img v-if="covers[c.id]" :src="covers[c.id]" :alt="stripExt(c.fileName)" />
              <span class="view-badge" :title="$t('common.views', { n: c.viewCount || 0 })">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
                  <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
                </svg>
                {{ c.viewCount || 0 }}
              </span>
              <span class="page-chip">{{ $t('common.pages', { n: c.slideCount }) }}</span>
            </div>
            <h3 class="mini-title">{{ stripExt(c.fileName) }}</h3>
          </article>
        </div>
      </div>
      <div v-if="moreList.length" :key="'more-' + recommendToken" class="more-cards" v-loading="recommendLoading">
        <article v-for="c in moreList" :key="c.id" class="mini-card" @click="openCourse(c)">
          <div class="mini-cover">
            <img v-if="covers[c.id]" :src="covers[c.id]" :alt="stripExt(c.fileName)" />
            <span class="view-badge" :title="$t('common.views', { n: c.viewCount || 0 })">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
                <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
              </svg>
              {{ c.viewCount || 0 }}
            </span>
            <span class="page-chip">{{ $t('common.pages', { n: c.slideCount }) }}</span>
          </div>
          <h3 class="mini-title">{{ stripExt(c.fileName) }}</h3>
        </article>
      </div>
        <el-empty v-if="!recommendList.length && !recommendLoading" :description="$t('home.emptyCourseware')" />
      </template>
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

    <!-- 历史对话：重命名 / 删除 -->
    <BaseDialog
      v-model="historyDialogVisible"
      :title="historyDialogMode === 'rename' ? $t('settings.historyRename') : $t('course.delete')"
      width="420px"
      @confirm="confirmHistoryDialog"
    >
      <div v-if="historyDialogMode === 'rename'" class="form">
        <label class="form-item">
          <span class="form-label">{{ $t('settings.historyRename') }}</span>
          <el-input v-model="historyTitleInput" maxlength="30" @keyup.enter="confirmHistoryDialog" />
        </label>
      </div>
      <p v-else class="history-dialog-text">
        {{ $t('settings.historyDeleteConfirm', { name: historyDialogConv?.title || '' }) }}
      </p>
      <template #footer>
        <button class="dialog-btn" type="button" @click="historyDialogVisible = false">
          {{ $t('common.cancel') }}
        </button>
        <button
          class="dialog-btn"
          :class="historyDialogMode === 'delete' ? 'dialog-btn--danger' : 'dialog-btn--primary'"
          type="button"
          @click="confirmHistoryDialog"
        >
          {{ $t('common.confirm') }}
        </button>
      </template>
    </BaseDialog>

    <!-- 账号信息编辑：点击用户菜单里的头像打开 -->
    <BaseDialog
      v-model="profileVisible"
      :title="$t('account.title')"
      width="440px"
    >
      <div class="profile-card">
        <QAvatar :size="76" />
        <p class="profile-line">
          <span>{{ $t('account.username') }}{{ profileMeta.username || '-' }}</span>
          <span>{{ $t('account.phone') }}{{ profileMeta.phone || '-' }}</span>
          <span>{{ $t('account.role') }}{{ profileMeta.role === 'ADMIN' ? $t('common.admin') : $t('common.student') }}</span>
        </p>
      </div>
      <div class="form">
        <label class="form-item">
          <span class="form-label">{{ $t('account.name') }}</span>
          <el-input v-model="profileForm.realName" maxlength="32" :placeholder="$t('account.namePlaceholder')" />
        </label>
        <label class="form-item">
          <span class="form-label">{{ $t('account.email') }}</span>
          <el-input v-model="profileForm.email" maxlength="128" :placeholder="$t('account.emailPlaceholder')" />
        </label>
      </div>
      <template #footer>
        <button class="dialog-btn" type="button" @click="profileVisible = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" :disabled="profileSaving" @click="saveProfile">
          {{ profileSaving ? $t('account.saving') : $t('account.save') }}
        </button>
      </template>
    </BaseDialog>
  </div>
</template>

<script setup>
import { computed, nextTick, ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import gsap from 'gsap'
import logoUrl from '@/assets/logo.png'
import CanvasBackground from '@/components/CanvasBackground.vue'
import MouseSpotlight from '@/components/MouseSpotlight.vue'
import BaseDialog from '@/components/BaseDialog.vue'
import CoursewareViewer from '@/components/CoursewareViewer.vue'
import QAvatar from '@/components/QAvatar.vue'
import { useUserStore } from '@/stores/user'
import { setLocale } from '@/i18n'
import { useTheme } from '@/composables/useTheme'
import { useAyou } from '@/composables/useAyou'
import { useVoiceInput } from '@/composables/useVoiceInput'
import { deletePrepConversation, favoriteCourseware, getUserInfo, listFavoriteCoursewares, listPrepConversations, recommendCoursewares, renamePrepConversation, searchCoursewares, unfavoriteCourseware, updateProfile } from '@/api'

const router = useRouter()
const userStore = useUserStore()
const { t, locale } = useI18n()
const { theme, setTheme } = useTheme()
const { enabled: ayouEnabled } = useAyou()

const homeRef = ref(null)
const prompt = ref('')
const mode = ref('prep')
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

// ---------- 语音输入：与课堂共用同一套录音转写逻辑 ----------
const { state: voiceState, title: voiceTitle, toggle: toggleVoice } = useVoiceInput((text) => {
  prompt.value = prompt.value ? `${prompt.value} ${text}` : text
})

// ---------- 顶栏菜单 ----------
const openMenu = ref('')
const settingsRef = ref(null)
const userRef = ref(null)

function toggleMenu(name) {
  openMenu.value = openMenu.value === name ? '' : name
}

// 课件入口：管理员看全部课件，学生先复用同一页面，后续接入收藏后再区分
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
const profileSaving = ref(false)
const profileMeta = ref({ username: '', phone: '', role: '' })
const profileForm = ref({ realName: '', email: '' })

async function openProfile() {
  openMenu.value = ''
  const cached = userStore.userInfo || {}
  profileMeta.value = {
    username: cached.username || '',
    phone: cached.phone || '',
    role: cached.role || ''
  }
  profileForm.value = { realName: cached.name || '', email: cached.email || '' }
  profileVisible.value = true
  try {
    const res = await getUserInfo()
    const data = res.data || {}
    profileMeta.value = {
      username: data.username || '',
      phone: data.phone || '',
      role: data.role || ''
    }
    profileForm.value = { realName: data.realName || '', email: data.email || '' }
  } catch (e) {
    // 拉取失败时沿用本地缓存资料
  }
}

async function saveProfile() {
  const realName = profileForm.value.realName.trim()
  if (!realName) {
    ElMessage.warning(t('account.nameRequired'))
    return
  }
  profileSaving.value = true
  try {
    const res = await updateProfile({ realName, email: profileForm.value.email.trim() })
    const data = res.data || {}
    userStore.applyProfile({
      username: data.username || profileMeta.value.username,
      name: data.realName || realName,
      role: data.role || profileMeta.value.role,
      phone: data.phone || '',
      email: data.email || ''
    })
    ElMessage.success(t('account.saved'))
    profileVisible.value = false
  } catch (e) {
    // 错误提示由请求拦截器统一处理
  } finally {
    profileSaving.value = false
  }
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
    startAuto()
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
  stopAuto()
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

// ---------- 课程推荐：随机真实课件 + 轮播 ----------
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
const activeIndex = ref(0)
let autoTimer = null

// 轮播与旁边卡片使用互不重叠的数据段，切换左侧时其他卡片保持不变
const carouselList = computed(() => recommendList.value.slice(0, 4))
const featured = computed(() => carouselList.value[activeIndex.value] || null)
const miniList = computed(() => recommendList.value.slice(4, 8))
const moreList = computed(() => recommendList.value.slice(8, 12))
const stripExt = (name) => (name || '').replace(/\.[^.]+$/, '')

function toggleRecommend() {
  showRecommend.value = !showRecommend.value
  if (showRecommend.value) startAuto()
  else stopAuto()
}

async function loadRecommend() {
  recommendLoading.value = true
  stopAuto()
  try {
    const res = await recommendCoursewares(50)
    const seenNames = new Set()
    recommendList.value = (res.data || []).filter((c) => {
      const name = stripExt(c.fileName).trim().toLowerCase()
      if (seenNames.has(name)) return false
      seenNames.add(name)
      return true
    }).slice(0, 12)
    activeIndex.value = 0
    loadCovers()
    if (carouselList.value.length > 1) startAuto()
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

function goSlide(i) {
  const n = carouselList.value.length
  if (!n) return
  activeIndex.value = ((i % n) + n) % n
}

function startAuto() {
  stopAuto()
  if (carouselList.value.length > 1) {
    autoTimer = setInterval(() => goSlide(activeIndex.value + 1), 5000)
  }
}

function stopAuto() {
  if (autoTimer) {
    clearInterval(autoTimer)
    autoTimer = null
  }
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

function onSubmit() {
  const text = prompt.value.trim()
  if (!text) {
    ElMessage.info(t('home.enterTopic'))
    return
  }
  router.push({
    name: 'classroom',
    params: { id: 'new' },
    query: { title: text, mode: mode.value }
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
  document.addEventListener('click', onDocumentClick)
  setupReveal()
  loadRecommend()
  loadFavoriteIds()
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick)
  revealObserver?.disconnect()
  revealObserver = null
  if (revealTimer) clearTimeout(revealTimer)
  revealTimer = null
  stopAuto()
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
.history-dialog-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--sto-text-secondary);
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

/* 账号信息弹窗表单 */
.form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}

.form-label {
  font-size: 12.5px;
  color: var(--sto-text-secondary);
}

.profile-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  margin-bottom: 20px;
  text-align: center;
}

.profile-line {
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 13px;
  color: var(--sto-text-secondary);
}

.form :deep(.el-input__wrapper) {
  min-height: 44px;
  padding: 0 14px;
  border-radius: 11px;
  background: rgba(246, 247, 251, 0.9);
  box-shadow: 0 0 0 1px rgba(22, 35, 59, 0.1) inset;
}

.form :deep(.el-input__inner) {
  font-size: 14px;
}

.form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--sto-primary) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.12) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.1);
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

/* 输入卡片：紫色渐变描边 + 柔和外发光 */
.composer {
  position: relative;
  width: 100%;
  margin-top: 40px;
  padding: 36px 48px 20px;
  background: var(--sto-glass);
  border-radius: var(--sto-radius-lg);
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.22),
    0 0 26px rgba(124, 92, 255, 0.16),
    0 18px 48px rgba(20, 10, 60, 0.14);
  text-align: left;
  transition: box-shadow 0.3s ease;
}
.composer::before {
  content: '';
  position: absolute;
  inset: 0;
  padding: 1px;
  border-radius: inherit;
  background: linear-gradient(
    120deg,
    rgba(168, 142, 255, 0.9),
    rgba(124, 92, 255, 0.35) 36%,
    rgba(124, 92, 255, 0.16) 62%,
    rgba(168, 142, 255, 0.72)
  );
  -webkit-mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
  -webkit-mask-composite: xor;
  mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
  mask-composite: exclude;
  pointer-events: none;
}
.composer:focus-within {
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.5),
    0 0 36px rgba(124, 92, 255, 0.26),
    0 18px 48px rgba(20, 10, 60, 0.18);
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
.composer-files {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}
.file-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 240px;
  height: 30px;
  padding: 0 8px 0 10px;
  border-radius: var(--sto-radius-pill);
  background: rgba(124, 92, 255, 0.1);
  color: var(--sto-primary);
  font-size: 12px;
}
.file-icon {
  width: 14px;
  height: 14px;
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
  width: 18px;
  height: 18px;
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
  width: 12px;
  height: 12px;
}
.file-input {
  display: none;
}
.chip-divider {
  width: 1px;
  height: 18px;
  margin: 0 2px;
  background: rgba(22, 35, 59, 0.12);
}
.attach-btn {
  display: inline-grid;
  place-items: center;
  width: 28px;
  height: 40px;
  padding: 0;
  border: none;
  background: transparent;
  color: #8a97ab;
  cursor: pointer;
  transition: color 0.2s ease;
}
.attach-btn .icon {
  width: 18px;
  height: 18px;
}
.attach-btn:hover {
  color: var(--sto-primary);
}
.composer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 28px;
}
.mode-chips {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px 12px;
  min-width: 0;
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
  border: 1px solid rgba(124, 92, 255, 0.14);
  border-radius: var(--sto-radius-pill);
  background: rgba(255, 255, 255, 0.92);
  color: var(--sto-text-muted);
  font-family: var(--sto-font);
  font-size: 13px;
  font-weight: 500;
  letter-spacing: 0.2px;
  cursor: pointer;
  box-shadow: 0 3px 10px rgba(22, 35, 59, 0.06);
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              background 0.22s ease,
              color 0.22s ease,
              border-color 0.22s ease,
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
  background: #fff;
  border-color: rgba(124, 92, 255, 0.36);
  color: var(--sto-text);
  box-shadow: 0 8px 18px rgba(22, 35, 59, 0.1);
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
  background: linear-gradient(135deg, #f1ecff, #e3dbff);
  border-color: rgba(124, 92, 255, 0.28);
  color: #6d4aff;
  box-shadow: 0 6px 16px rgba(109, 74, 255, 0.16);
}
.chip.active:hover {
  background: linear-gradient(135deg, #e9e2ff, #dcd2ff);
  border-color: rgba(124, 92, 255, 0.38);
  box-shadow: 0 10px 22px rgba(109, 74, 255, 0.24);
}
.chip.active::after {
  background: radial-gradient(
    ellipse at center,
    rgba(109, 74, 255, 0.32) 0%,
    rgba(109, 74, 255, 0) 70%
  );
}

/* send-btn（圆形发送）：hover 放大 + 脉冲光环 + 底部光效 */
.composer-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}
.voice-btn {
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  border: 1px solid rgba(124, 92, 255, 0.18);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: #8a97ab;
  cursor: pointer;
  transition: all 0.2s ease;
}
.voice-btn .icon {
  width: 18px;
  height: 18px;
}
.voice-btn:hover {
  color: var(--sto-primary);
  background: #f2f0ff;
  transform: translateY(-2px);
}
/* 录音中：红色脉冲 + 声波条 */
.voice-btn.recording {
  color: #fff;
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  border-color: transparent;
  box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.16);
  transform: none;
}
.voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
  transform: none;
}
.voice-btn.busy {
  cursor: progress;
  opacity: 0.75;
}
.voice-waves {
  display: inline-flex;
  align-items: center;
  gap: 2.5px;
  height: 16px;
}
.voice-waves i {
  width: 2.5px;
  height: 6px;
  border-radius: 2px;
  background: currentColor;
  animation: voice-wave 0.9s ease-in-out infinite;
}
.voice-waves i:nth-child(2) {
  animation-delay: 0.15s;
}
.voice-waves i:nth-child(3) {
  animation-delay: 0.3s;
}
@keyframes voice-wave {
  0%,
  100% {
    height: 5px;
  }
  50% {
    height: 16px;
  }
}
.send-btn {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  flex: none;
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

/* 推荐：发现 + 换一批 */
.recommend {
  margin-top: 64px;
  padding-bottom: 36px;
}
.recommend-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
}

/* 区块标题：与搜索标题共用同一套优雅字体 */
.section-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: var(--sto-text-secondary);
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
.refresh {
  border: none;
  background: transparent;
  color: var(--sto-primary);
  font-size: 12.5px;
  font-family: var(--sto-font);
  cursor: pointer;
}
.refresh:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 左轮播 + 右 2×2 小卡片 */
.discover-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
  align-items: start;
}
.featured-cover {
  display: block;
  width: 100%;
  padding: 0;
  border: none;
  cursor: pointer;
  position: relative;
  border-radius: 16px;
  overflow: hidden;
  aspect-ratio: 16 / 9;
  background: var(--sto-card);
  box-shadow: var(--sto-shadow-card);
}
.featured-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.5s ease;
}
.featured-cover:hover img {
  transform: scale(1.03);
}
/* 卡片左上角浏览次数 */
.view-badge {
  position: absolute;
  bottom: 8px;
  right: 8px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 6px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.5);
  color: #fff;
  font-size: 10px;
  line-height: 1.4;
  backdrop-filter: blur(4px);
}
.view-badge svg {
  width: 11px;
  height: 11px;
}
.page-chip {
  display: none;
  position: absolute;
  right: 10px;
  bottom: 10px;
  padding: 3px 9px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.55);
  color: #fff;
  font-size: 11px;
  font-family: var(--sto-font);
  backdrop-filter: blur(4px);
}
.featured-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 14px;
  padding: 0 4px;
}
.featured-title {
  flex: 1;
  min-width: 0;
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.carousel-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}
.dots {
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot {
  width: 6px;
  height: 6px;
  padding: 0;
  border: none;
  border-radius: 999px;
  background: rgba(109, 74, 255, 0.2);
  cursor: pointer;
  transition: width 0.25s ease, background 0.25s ease;
}
.dot.active {
  width: 18px;
  background: var(--sto-primary);
}
.arrows {
  display: flex;
  gap: 8px;
}
.arrow-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  padding: 0;
  border: 1px solid rgba(22, 35, 59, 0.12);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.45);
  color: var(--sto-text-muted);
  cursor: pointer;
  transition: color 0.2s ease, border-color 0.2s ease, background 0.2s ease;
}
.arrow-btn svg {
  width: 14px;
  height: 14px;
}
.arrow-btn:hover {
  color: var(--sto-primary);
  border-color: rgba(109, 74, 255, 0.35);
  background: rgba(255, 255, 255, 0.8);
}

.mini-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 22px 28px;
}
.more-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px 28px;
  margin-top: 30px;
}
.mini-card {
  cursor: pointer;
  min-width: 0;
}
.mini-cover {
  position: relative;
  aspect-ratio: 16 / 9;
  border-radius: 12px;
  overflow: hidden;
  background: var(--sto-card);
  box-shadow: var(--sto-shadow-card);
}
.mini-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.4s ease;
}
.mini-card:hover .mini-cover img {
  transform: scale(1.05);
}
.mini-title {
  margin: 10px 2px 0;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.5;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 推荐 / 搜索结果入场：未进入视口前完全不可见，进入后卡片按从左到右的顺序依次向上浮现 */
.recommend:not(.is-revealed) .recommend-head,
.recommend:not(.is-revealed) .discover-grid,
.recommend:not(.is-revealed) .more-cards,
.recommend:not(.is-revealed) .search-result-head,
.recommend:not(.is-revealed) .search-result-grid {
  opacity: 0;
}
@keyframes rise-in {
  from {
    opacity: 0;
    transform: translateY(26px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.recommend.is-revealed .recommend-head,
.recommend.is-revealed .search-result-head {
  animation: rise-in 0.5s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.recommend.is-revealed .discover-grid .featured,
.recommend.is-revealed .discover-grid .mini-card,
.recommend.is-revealed .more-cards .mini-card,
.recommend.is-revealed .search-result-grid .mini-card {
  animation: rise-in 0.6s cubic-bezier(0.22, 1, 0.36, 1) both;
}
.discover-grid .mini-card:nth-child(1),
.more-cards .mini-card:nth-child(1),
.search-result-grid .mini-card:nth-child(1) {
  animation-delay: 0.12s;
}
.discover-grid .mini-card:nth-child(2),
.more-cards .mini-card:nth-child(2),
.search-result-grid .mini-card:nth-child(2) {
  animation-delay: 0.19s;
}
.discover-grid .mini-card:nth-child(3),
.more-cards .mini-card:nth-child(3),
.search-result-grid .mini-card:nth-child(3) {
  animation-delay: 0.26s;
}
.discover-grid .mini-card:nth-child(4),
.more-cards .mini-card:nth-child(4),
.search-result-grid .mini-card:nth-child(4) {
  animation-delay: 0.33s;
}
.search-result-grid .mini-card:nth-child(5) {
  animation-delay: 0.4s;
}
.search-result-grid .mini-card:nth-child(6) {
  animation-delay: 0.47s;
}
.search-result-grid .mini-card:nth-child(7) {
  animation-delay: 0.54s;
}
.search-result-grid .mini-card:nth-child(8) {
  animation-delay: 0.61s;
}

/* 搜索后的课程网格，与「我的课程」卡片布局一致 */
.search-results-view {
  position: relative;
  min-height: 180px;
}

/* 检索中的骨架屏：让长耗时搜索有明确的等待反馈 */
.search-skeleton {
  position: relative;
}
.skeleton-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 24px;
  font-family: var(--sto-font);
  font-size: 13px;
  color: var(--sto-text-muted);
}
.search-spinner {
  flex: none;
  width: 16px;
  height: 16px;
  color: var(--sto-primary);
  animation: skeleton-spin 0.9s linear infinite;
}
.skeleton-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 30px 24px;
}
.skeleton-card {
  min-width: 0;
}
.skeleton-cover {
  aspect-ratio: 16 / 9;
  border-radius: 12px;
  background: linear-gradient(
    100deg,
    rgba(255, 255, 255, 0.42) 28%,
    rgba(255, 255, 255, 0.92) 46%,
    rgba(255, 255, 255, 0.42) 64%
  );
  background-size: 220% 100%;
  animation: skeleton-shimmer 1.4s ease-in-out infinite;
}
.skeleton-line {
  width: 68%;
  height: 12px;
  margin-top: 12px;
  border-radius: var(--sto-radius-pill);
  background: linear-gradient(
    100deg,
    rgba(255, 255, 255, 0.42) 28%,
    rgba(255, 255, 255, 0.92) 46%,
    rgba(255, 255, 255, 0.42) 64%
  );
  background-size: 220% 100%;
  animation: skeleton-shimmer 1.4s ease-in-out infinite;
}
.skeleton-card:nth-child(2n) .skeleton-cover,
.skeleton-card:nth-child(2n) .skeleton-line {
  animation-delay: 0.16s;
}
@keyframes skeleton-shimmer {
  0% {
    background-position: 130% 0;
  }
  100% {
    background-position: -50% 0;
  }
}
@keyframes skeleton-spin {
  to {
    transform: rotate(360deg);
  }
}

.search-result-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}
.search-result-head span {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--sto-text-muted);
}
.search-result-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 30px 24px;
}
.search-result-card {
  cursor: pointer;
}
.search-result-footer {
  display: flex;
  align-items: center;
  gap: 8px;
}
.search-result-footer .mini-title {
  flex: 1;
  min-width: 0;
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
  .discover-grid {
    grid-template-columns: 1fr;
  }
  .mini-cards,
  .more-cards,
  .search-result-grid,
  .skeleton-grid {
    grid-template-columns: 1fr 1fr;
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
  .search-spinner,
  .skeleton-cover,
  .skeleton-line,
  .recommend-head,
  .search-result-head,
  .discover-grid .featured,
  .discover-grid .mini-card,
  .more-cards .mini-card,
  .search-result-grid .mini-card {
    animation: none !important;
  }
}

/* ===== 深色主题局部适配 ===== */
html[data-theme='dark'] .composer {
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.32),
    0 0 30px rgba(124, 92, 255, 0.2),
    0 18px 48px rgba(0, 0, 0, 0.5);
}

html[data-theme='dark'] .composer:focus-within {
  box-shadow:
    0 0 0 1px rgba(124, 92, 255, 0.58),
    0 0 40px rgba(124, 92, 255, 0.3),
    0 18px 48px rgba(0, 0, 0, 0.55);
}

html[data-theme='dark'] .voice-btn {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.1);
  color: var(--sto-text-muted);
}

html[data-theme='dark'] .voice-btn:hover {
  background: rgba(124, 92, 255, 0.18);
  color: var(--sto-primary-light);
}

/* 深色主题下录音态保持红色，不被上面的深色底覆盖 */
html[data-theme='dark'] .voice-btn.recording,
html[data-theme='dark'] .voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  border-color: transparent;
  color: #fff;
}

html[data-theme='dark'] .attach-btn {
  color: var(--sto-text-muted);
}

html[data-theme='dark'] .attach-btn:hover {
  color: var(--sto-primary-light);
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

html[data-theme='dark'] .chip {
  background: rgba(30, 43, 70, 0.92);
  border-color: rgba(255, 255, 255, 0.12);
  color: var(--sto-text-muted);
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.24);
}

html[data-theme='dark'] .chip:hover {
  background: rgba(42, 58, 94, 0.98);
  border-color: rgba(124, 92, 255, 0.48);
}

html[data-theme='dark'] .chip.active,
html[data-theme='dark'] .chip.active:hover {
  background: rgba(124, 92, 255, 0.26);
  border-color: rgba(124, 92, 255, 0.42);
  color: #d9d0ff;
}

html[data-theme='dark'] .file-chip {
  background: rgba(124, 92, 255, 0.18);
  color: #c9bcff;
}

html[data-theme='dark'] .chip-divider {
  background: rgba(255, 255, 255, 0.16);
}

html[data-theme='dark'] .arrow-btn {
  border-color: rgba(255, 255, 255, 0.14);
  background: rgba(30, 43, 70, 0.6);
}

html[data-theme='dark'] .arrow-btn:hover {
  background: rgba(45, 60, 95, 0.9);
}
</style>
