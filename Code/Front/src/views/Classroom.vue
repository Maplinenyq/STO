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
      <!-- 左：编辑模式为对话，上课模式为数字教师形象 -->
      <section v-if="mode === 'edit'" class="chat-panel">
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
                  {{ isSearchMode ? $t('classroom.searchMeta') : (streamsPrep ? metaLabel(m) : $t('classroom.thought', { page: m.page || pageNo })) }}
                </div>
                <div class="ai-card">
                  <div v-if="m.generating" class="ai-generating">
                    <span class="gen-dots" aria-hidden="true"><i></i><i></i><i></i></span>
                    <span class="gen-label">{{ m.text }}</span>
                    <span class="gen-elapsed">{{ $t('classroom.elapsedSeconds', { s: elapsed }) }}</span>
                  </div>
                  <p v-else class="ai-text">
                    {{ m.text }}<span v-if="m.streaming" class="caret"></span>
                  </p>
                  <div v-if="m.generating" class="gen-bar" aria-hidden="true"><span></span></div>
                  <div v-if="!m.generating && m.options && m.options.length && !m.streaming" class="ai-options">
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
                  <div v-if="!m.streaming && !m.generating" class="msg-actions">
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
                <div v-if="m.coursewares && m.coursewares.length" class="rec-block">
                  <p class="rec-title">
                    {{ $t('classroom.recommendCourses') }}
                    <span class="rec-sub">{{ $t('classroom.coursePickHint') }}</span>
                  </p>
                  <div class="rec-course-grid">
                    <button
                      v-for="c in m.coursewares"
                      :key="'cw-' + c.id"
                      class="rec-course-card"
                      type="button"
                      @click="pickRecommendCourseware(c)"
                    >
                      <span class="rec-cover">
                        <img v-if="recommendCovers[c.id]" :src="recommendCovers[c.id]" :alt="stripExt(c.fileName)" />
                        <span v-else class="rec-cover-fallback">
                          <svg viewBox="0 0 24 24" aria-hidden="true">
                            <rect x="3" y="4" width="18" height="14" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                            <path d="M8 21h8M12 18v3" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
                          </svg>
                        </span>
                        <span class="rec-cover-chip">{{ $t('common.pages', { n: c.slideCount }) }}</span>
                      </span>
                      <span class="rec-course-name">{{ stripExt(c.fileName) }}</span>
                    </button>
                  </div>
                </div>
                <div v-if="m.teachers && m.teachers.length" class="rec-block">
                  <p class="rec-title">
                    {{ $t('classroom.recommendTeachers') }}
                    <span class="rec-sub">{{ $t('classroom.teacherPickHint') }}</span>
                  </p>
                  <div class="rec-teacher-grid">
                    <button
                      v-for="item in m.teachers"
                      :key="'t-' + item.id"
                      class="rec-teacher-card"
                      :class="{ selected: teacher && teacher.id === item.id }"
                      type="button"
                      @click="pickRecommendTeacher(item)"
                    >
                      <img v-if="item.avatarUrl" class="rec-avatar" :src="item.avatarUrl" alt="" />
                      <Live2DTeacher
                        v-else-if="item.modelType === 'live2d' && item.live2dModel"
                        :key="'rc-' + item.id + item.live2dModel"
                        :model-url="item.live2dModel"
                        :frame="teacherCardFrame(item)"
                        class="rec-live2d"
                      />
                      <QAvatar v-else class="rec-avatar" :size="30" variant="teacher" />
                      <span class="rec-main">
                        <span class="rec-name">{{ item.name }}</span>
                        <span class="rec-tag-row">
                          <span v-for="tag in teacherTagList(item)" :key="tag" class="rec-tag">{{ tag }}</span>
                        </span>
                      </span>
                      <span v-if="teacher && teacher.id === item.id" class="rec-check">✓</span>
                    </button>
                  </div>
                </div>
                <div v-if="m.switchButton" class="switch-class-row">
                  <button class="switch-class-btn" type="button" @click="goLearningPage">
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                      <rect x="3" y="4" width="18" height="12" rx="2" fill="none" stroke="currentColor" stroke-width="1.6" />
                      <path d="M10.2 7.6v4.8l4-2.4-4-2.4Z" fill="currentColor" />
                    </svg>
                    {{ $t('classroom.switchLearning') }}
                  </button>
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
            @input="onDraftInput"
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
                <svg v-else viewBox="0 0 24 24" aria-hidden="true">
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
              <div v-if="deckPreparing || editingPage === pageNo || deletingPage === pageNo" key="deck-skeleton" class="deck-skeleton">
                <span class="deck-line w1"></span>
                <span class="deck-line w2"></span>
                <div class="deck-row">
                  <span class="deck-card"></span>
                  <span class="deck-card"></span>
                </div>
                <p class="deck-hint"><i class="deck-dot"></i>{{ editingPage === pageNo ? $t('classroom.pageUpdating') : (deletingPage === pageNo ? $t('classroom.pageDeleting') : $t('classroom.deckGenerating')) }}<span class="deck-timer">{{ $t('classroom.elapsedSeconds', { s: elapsed }) }}</span></p>
              </div>
              <div v-else-if="currentUrl" :key="pageNo" class="slide-frame">
                <img class="slide-img" :src="currentUrl" :alt="$t('classroom.slideAlt', { n: pageNo })" />
              </div>
              <div v-else-if="imgLoading" key="skeleton" class="slide-holder">
                <div class="slide-skeleton"></div>
              </div>
              <div v-else key="empty" class="slide-holder">
                <div class="slide-empty">
                  <span class="empty-icon">
                    <svg viewBox="0 0 48 48" aria-hidden="true">
                      <rect x="7" y="10" width="34" height="23" rx="4" fill="none" stroke="currentColor" stroke-width="2.2" />
                      <path d="M24 33v6M18 39h12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" />
                      <path d="M20.5 17.5v7.5l6.5-3.75-6.5-3.75Z" fill="currentColor" />
                    </svg>
                  </span>
                  <p class="empty-title">{{ isSearchMode ? $t('classroom.searchSlideTitle') : $t('classroom.slidePreparing') }}</p>
                  <p class="empty-hint">{{ isSearchMode ? $t('classroom.searchSlideHint') : $t('classroom.slidePreparingHint') }}</p>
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
            <strong>{{ scriptMode === 'edit' ? $t('classroom.editCourseware') : $t('classroom.scriptTitle') }}</strong>
            <span>{{ scriptMode === 'edit' ? $t('classroom.editCoursewareSub') : $t('classroom.scriptSub') }}</span>
            <div class="script-switch" role="tablist" :aria-label="$t('classroom.scriptSwitchAria')">
              <span class="ss-thumb" :class="{ right: scriptMode === 'script' }"></span>
              <button
                type="button"
                role="tab"
                :aria-selected="scriptMode === 'edit'"
                :class="{ on: scriptMode === 'edit' }"
                :title="$t('classroom.editCourseware')"
                :aria-label="$t('classroom.editCourseware')"
                @click="scriptMode = 'edit'"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 20h4L18.5 9.5a2.5 2.5 0 0 0-3.5-3.5L4.5 16.5 4 20Z" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" />
                </svg>
              </button>
              <button
                type="button"
                role="tab"
                :aria-selected="scriptMode === 'script'"
                :class="{ on: scriptMode === 'script' }"
                :title="$t('classroom.scriptTitle')"
                :aria-label="$t('classroom.scriptTitle')"
                @click="scriptMode = 'script'"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M4 6a2 2 0 0 1 2-2h9.5v16H6a2 2 0 0 1-2-2V6Z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
                  <path d="M8 8.5h4.5M8 12h4.5M8 15.5h2.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                </svg>
              </button>
            </div>
          </header>
          <div class="script-track" @wheel="onScriptWheel">
            <template v-if="deckPreparing">
              <div v-for="n in 3" :key="'sk' + n" class="script-card script-skeleton">
                <span class="sk-line sk-idx"></span>
                <span class="sk-line sk-title"></span>
                <span class="sk-line sk-text"></span>
              </div>
            </template>
            <div v-else-if="scriptMode === 'edit' && !scriptCards.length" class="script-empty">
              <span class="se-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24">
                  <rect x="3" y="4" width="18" height="13" rx="2.5" fill="none" stroke="currentColor" stroke-width="1.5" />
                  <path d="M7 9h6M7 12.5h9" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                  <path d="M9 20h6" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
                </svg>
              </span>
              <p class="se-title">{{ $t('classroom.scriptEmptyTitle') }}</p>
              <p class="se-sub">{{ $t('classroom.scriptEmptySub') }}</p>
            </div>
            <!-- 讲稿模式：生成课堂讲解的能力还没做，先用统一占位 -->
            <div v-else-if="scriptMode === 'script'" class="script-empty">
              <span class="se-icon" aria-hidden="true">
                <svg viewBox="0 0 24 24">
                  <circle cx="12" cy="12" r="8.5" fill="none" stroke="currentColor" stroke-width="1.5" />
                  <path d="M10.2 8.6v6.8l5.6-3.4-5.6-3.4Z" fill="currentColor" />
                </svg>
              </span>
              <p class="se-title">{{ $t('classroom.scriptPendingTitle') }}</p>
              <p class="se-sub">{{ $t('classroom.scriptPendingSub') }}</p>
            </div>
            <template v-else>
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
                <span v-if="card.text" class="script-text">{{ card.text }}</span>
                <span class="script-actions">
                  <span class="sa-btn" role="button" :title="$t('classroom.editPage')" @click.stop="editSlidePage(card.page)">
                    <svg viewBox="0 0 16 16" aria-hidden="true">
                      <path d="M11.2 2.4l2.4 2.4L6 12.4 3.4 13l.6-2.6 7.2-7.2z" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linejoin="round" />
                    </svg>
                  </span>
                  <span class="sa-btn del" role="button" :title="$t('classroom.deletePage')" @click.stop="deleteSlidePage(card.page)">
                    <svg viewBox="0 0 16 16" aria-hidden="true">
                      <path d="M3.4 4.8h9.2M6.4 4.8V3.2h3.2v1.6M4.9 4.8l.6 8h5l.6-8" fill="none" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" stroke-linejoin="round" />
                    </svg>
                  </span>
                </span>
              </button>
            </template>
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
import BaseDialog from '@/components/BaseDialog.vue'
import { ElMessage } from 'element-plus'
import Live2DTeacher from '@/components/Live2DTeacher.vue'
import QAvatar from '@/components/QAvatar.vue'
import ayouAvatar from '@/assets/ayou-avatar.jpg'
import { bindPrepContext, generateCourseware, getCourseware, getPrepConversation, getTeacher, getTeacherList, getTeacherPreference, prepTitle, recommendCoursewares, rollbackPrepConversation, searchCoursewares, setTeacherPreference } from '@/api'
import { useUserStore } from '@/stores/user'
import { useVoiceInput } from '@/composables/useVoiceInput'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const userStore = useUserStore()

// 当前学生选择的教师；未选择时回退到默认数字教师
const teacher = ref(null)
const teacherName = computed(() => teacher.value?.name || '小枫')
const teacherAvatar = computed(() => teacher.value?.avatarUrl || '')
// 编辑模式头部是备课助教阿优，与上课时的数字教师不是同一位
const chatAvatar = ayouAvatar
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
const title = computed(() => {
  if (aiTitle.value) return aiTitle.value
  // 智能搜索时标题保持用户搜索的内容，选中课件后也不被课件名覆盖
  if (isSearchMode.value) {
    return String(route.query.title || t('classroom.defaultTitle')).replace(/\.[^.]+$/, '')
  }
  const name = cw.value?.fileName || String(route.query.title || t('classroom.defaultTitle'))
  return name.replace(/\.[^.]+$/, '')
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

// 语音输入：与首页共用同一套录音转写逻辑
const { state: voiceState, title: voiceTitle, toggle: toggleVoice } = useVoiceInput((text) => {
  draft.value = draft.value ? `${draft.value} ${text}` : text
})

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
// 右侧下方卡片：编辑课件 / 课件讲稿 两种模式
const scriptMode = ref('edit')
// 正在生成课件：右侧上下两块都铺过场动画，不再显示静态占位
const deckPreparing = ref(false)
// 正在被 AI 改写的那一页；生成期间该页显示骨架动画，其余页保持原样
const editingPage = ref(0)
// 正在被删除的那一页；删除完成前只有这一页显示过场动画
const deletingPage = ref(0)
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

// 生成中计时：等待时给出「已用时 N 秒」，比一直转圈更有反馈
const elapsed = ref(0)
let elapsedTimer = null
watch([thinking, deckPreparing, editingPage, deletingPage], (states) => {
  const busy = Boolean(states[0] || states[1] || states[2] || states[3])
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
    streaming: true,
    // 这一轮自己的技能 / 知识库调用次数，历史回放时由后端返回
    skills: 0,
    kbCalls: 0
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

// 有耗时的轮次显示「工具调用 N 次 · 耗时 M 秒」
function metaLabel(m) {
  const tools = msgSkills(m) + msgKnowledge(m)
  const seconds = m.duration || 0
  return seconds > 0
    ? t('classroom.callStatsWithTime', { tools, seconds })
    : t('classroom.callStats', { tools })
}

// 当前会话关联的课件：已加载取详情 id，否则用路由里的课件 id
function activeCoursewareId() {
  const rid = route.params.id
  if (rid && rid !== 'new') return Number(rid)
  return cw.value?.id || null
}

async function streamPrep(question, msg) {
  const headers = { 'Content-Type': 'application/json' }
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
      } else if (event === 'generate') {
        // 学生已确认生成：等这句话说完后再触发，避免文字和进度气泡抢屏
        msg.needsGenerate = true
        msg.generateTopic = payload.topic || rawTopic.value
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
      title: aiTitle.value || title.value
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
function stripExt(name) {
  return String(name || '').replace(/\.[^.]+$/, '')
}

function teacherTagList(item) {
  const tags = String(item?.tags || '')
    .split(/[,，]/)
    .map((tag) => tag.trim())
    .filter(Boolean)
    .slice(0, 2)
  return tags.length ? tags : [t('classroom.onlineStatus')]
}

// 与教师管理页一致：全身校服模型裁半身，胸像模型完整展示
function teacherCardFrame(item) {
  const url = item?.live2dModel || ''
  return ['/chitose/', '/hibiki/', '/tsumiki/', '/z16/', '/haru/'].some((key) => url.includes(key))
    ? 'bust'
    : 'contain'
}

// 把老师名单的姓名和性格标签整理成提示词上下文
function buildTeacherOptions() {
  const pool = recommendedTeachers.value.length ? recommendedTeachers.value : allTeachers.value
  return pool
    .filter((item) => item?.name)
    .map((item) => {
      const tags = String(item.tags || '').replace(/[,，]/g, '、').trim()
      return `- ${item.name}：${tags || '风格温和'}`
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

// 讲稿卡片横向排列：鼠标在卡片区滚轮时转成横向滚动
function onScriptWheel(e) {
  const el = e.currentTarget
  if (!el || el.scrollWidth <= el.clientWidth) return
  const delta = e.deltaY || e.deltaX
  if (!delta) return
  e.preventDefault()
  el.scrollLeft += delta
}

// 单页编辑 / 删除：重写整份 pptx 后等页图重新渲染再刷新
async function slideApi(url, options = {}) {
  const headers = { ...(options.headers || {}) }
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
    await new Promise((resolve) => setTimeout(resolve, 1000))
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
        return
      }
      if (detail?.status === 'FAILED') return
    } catch (e) {
      // 忽略单次轮询失败
    }
  }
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
  // 只有这一页显示过场动画；删除完成后停在原位置（即自动跳到下一页）
  deletingPage.value = page
  try {
    await slideApi(`/api/coursewares/${id}/slides/${page}`, { method: 'DELETE' })
    await waitCoursewareReady(id, page)
    ElMessage.success(t('classroom.pageDeleted'))
  } catch (e) {
    ElMessage.error(t('classroom.pageDeleteFailed'))
  } finally {
    deletingPage.value = 0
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
    existing.text = t('classroom.teacherReady', { name: item.name })
  } else {
    messages.value.push({
      id: ++uid,
      role: 'assistant',
      page: pageNo.value,
      text: t('classroom.teacherReady', { name: item.name }),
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
    messages.value = list.map((item) => {
      const content = String(item.content || '')
      const generated = item.role !== 'user' && Boolean(data.coursewareId) && generatingMark.test(content)
      return {
        id: ++uid,
        role: item.role === 'user' ? 'user' : 'assistant',
        page: 1,
        text: generated ? t('classroom.generated') : content,
        options: generated
          ? [t('classroom.optContinueEdit'), t('classroom.optParseCourseware')]
          : (Array.isArray(item.suggestions) ? item.suggestions : []),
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
      } catch (e) {
        // 课件已删除时忽略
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
/* 生成中：跳动三点 + 流光进度条，替代静态占位 */
.ai-generating {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 22px;
}
.gen-elapsed {
  margin-left: auto;
  flex: none;
  font-size: 11.5px;
  color: var(--sto-text-faint);
  font-variant-numeric: tabular-nums;
}
.deck-timer {
  margin-left: 4px;
  font-variant-numeric: tabular-nums;
}
.gen-dots {
  display: inline-flex;
  gap: 4px;
}
.gen-dots i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--sto-primary);
  animation: dot-bounce 1.1s infinite;
}
.gen-dots i:nth-child(2) {
  animation-delay: 0.15s;
}
.gen-dots i:nth-child(3) {
  animation-delay: 0.3s;
}
.gen-label {
  font-size: 14px;
  color: #24324a;
}
.gen-bar {
  position: relative;
  height: 4px;
  margin-top: 10px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(109, 74, 255, 0.1);
}
.gen-bar span {
  position: absolute;
  top: 0;
  left: -40%;
  width: 40%;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(
    90deg,
    rgba(109, 74, 255, 0) 0%,
    var(--sto-primary) 50%,
    rgba(109, 74, 255, 0) 100%
  );
  animation: gen-slide 1.4s ease-in-out infinite;
}
@keyframes gen-slide {
  0% {
    left: -40%;
  }
  100% {
    left: 100%;
  }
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

/* 智能搜索：推荐课程 / 老师卡片 */
.rec-block {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-top: 10px;
}
.rec-title {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  color: var(--sto-text-secondary);
}
.rec-sub {
  margin-left: 6px;
  font-weight: 400;
  opacity: 0.8;
}
/* 推荐老师：两列小卡片，露出头像即可 */
.rec-teacher-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.rec-teacher-card {
  display: flex;
  align-items: center;
  gap: 7px;
  min-width: 0;
  padding: 6px 8px;
  text-align: left;
  border: 1px solid rgba(109, 74, 255, 0.14);
  border-radius: 10px;
  background: #f9f8ff;
  font-family: var(--sto-font);
  cursor: pointer;
  transition: all 0.18s ease;
}
.rec-teacher-card:hover {
  border-color: rgba(109, 74, 255, 0.4);
  background: #f3f0ff;
  transform: translateY(-1px);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.1);
}
.rec-teacher-card.selected {
  border-color: var(--sto-primary);
  background: #f1edff;
}
.switch-class-row {
  margin-top: 10px;
}
.switch-class-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #5a3fd0);
  color: #fff;
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.25);
  transition: all 0.18s ease;
}
.switch-class-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 12px 22px rgba(109, 74, 255, 0.32);
}
.switch-class-btn svg {
  width: 15px;
  height: 15px;
}
/* 推荐课程：两列封面卡片 */
.rec-course-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.rec-course-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 0;
  text-align: left;
  border: none;
  background: transparent;
  font-family: var(--sto-font);
  cursor: pointer;
}
.rec-cover {
  position: relative;
  display: block;
  width: 100%;
  aspect-ratio: 16 / 10;
  border: 1px solid rgba(109, 74, 255, 0.14);
  border-radius: 10px;
  overflow: hidden;
  background: linear-gradient(135deg, #efeaff, #e6f0ff);
}
.rec-cover img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.25s ease;
}
.rec-course-card:hover .rec-cover img {
  transform: scale(1.04);
}
.rec-cover-fallback {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: var(--sto-primary);
}
.rec-cover-fallback svg {
  width: 22px;
  height: 22px;
}
.rec-cover-chip {
  position: absolute;
  right: 6px;
  bottom: 6px;
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.6);
  color: #fff;
  font-size: 10px;
  line-height: 1.5;
}
.rec-course-name {
  font-size: 12.5px;
  color: #24324a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rec-teacher-card .rec-name {
  font-size: 12px;
}
.rec-tag-row {
  display: flex;
  gap: 3px;
  overflow: hidden;
}
.rec-tag {
  flex: none;
  max-width: 62px;
  padding: 1px 5px;
  border-radius: 999px;
  background: #efeaff;
  color: var(--sto-primary);
  font-size: 10px;
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.rec-check {
  flex: none;
  margin-left: auto;
  width: 16px;
  height: 16px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: var(--sto-primary);
  color: #fff;
  font-size: 10px;
  line-height: 1;
}
.rec-avatar {
  flex: none;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
  background: #efeaff;
}
/* Live2D 老师：卡片里展示与管理页一致的真实形象 */
.rec-live2d {
  flex: none;
  width: 40px;
  height: 46px;
  border-radius: 10px;
  overflow: hidden;
  background: linear-gradient(160deg, #efeaff, #e6f0ff);
}
.rec-live2d :deep(.live2d-fallback) {
  gap: 0;
}
.rec-live2d :deep(.fallback-orb) {
  width: 100%;
  height: 100%;
  border-radius: 10px;
  font-size: 9px;
  box-shadow: none;
}
.rec-live2d :deep(.live2d-fallback p) {
  display: none;
}
.rec-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.rec-name {
  font-size: 13px;
  color: #24324a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
/* 录音中：红色底色 + 声波条 */
.voice-btn.recording {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
  box-shadow: 0 0 0 3px rgba(239, 68, 68, 0.16);
}
.voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
}
.voice-btn.busy {
  cursor: progress;
  opacity: 0.75;
}
.voice-waves {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  height: 14px;
}
.voice-waves i {
  width: 2px;
  height: 5px;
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
    height: 4px;
  }
  50% {
    height: 14px;
  }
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
  /* 课件铺满可用区域，翻页按钮浮在两侧 */
  padding: 0;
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
/* 生成课件时的过场动画：标题 + 双卡片骨架，配合流光与呼吸点 */
.deck-skeleton {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
  height: 100%;
  padding: 30px 26px;
  box-sizing: border-box;
}
.deck-line,
.deck-card,
.sk-line {
  display: block;
  background: linear-gradient(100deg, #eef1f8 20%, #f9fafd 40%, #eef1f8 60%);
  background-size: 200% 100%;
  animation: shimmer 1.4s linear infinite;
  border-radius: 8px;
}
.deck-line.w1 {
  width: 46%;
  height: 20px;
}
.deck-line.w2 {
  width: 30%;
  height: 12px;
}
.deck-row {
  display: flex;
  gap: 12px;
  flex: 1;
  min-height: 0;
}
.deck-card {
  flex: 1;
  border-radius: 12px;
}
.deck-hint {
  display: flex;
  align-items: center;
  gap: 7px;
  margin: 0;
  font-size: 11.5px;
  color: var(--sto-text-faint);
}
.deck-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #7c5cff;
  animation: deck-pulse 1s ease-in-out infinite;
}
@keyframes deck-pulse {
  0%, 100% { opacity: 0.35; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1.15); }
}
.script-skeleton {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  pointer-events: none;
}
.script-skeleton .sk-idx {
  width: 28px;
  height: 13px;
  border-radius: 6px;
}
.script-skeleton .sk-title {
  width: 64%;
  height: 13px;
}
.script-skeleton .sk-text {
  width: 88%;
  height: 11px;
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
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
}
.script-head strong {
  font-family: var(--sto-font-display);
  font-size: 13px;
  font-weight: 600;
}
.script-head > span {
  font-size: 10.5px;
  color: var(--sto-text-secondary);
}
/* 编辑课件 / 课件讲稿 切换开关：贴在卡片右上角 */
.script-switch {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  width: 58px;
  flex: none;
  margin-left: auto;
  padding: 2px;
  border-radius: 999px;
  background: rgba(240, 238, 250, 0.9);
  border: 1px solid rgba(109, 74, 255, 0.12);
  isolation: isolate;
}
.ss-thumb {
  position: absolute;
  z-index: 0;
  top: 2px;
  bottom: 2px;
  left: 2px;
  width: calc(50% - 2px);
  border-radius: 999px;
  background: linear-gradient(135deg, #7c5cff, #a78bfa);
  box-shadow: 0 4px 10px rgba(109, 74, 255, 0.3);
  transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
}
.ss-thumb.right {
  transform: translateX(100%);
}
.script-switch button {
  position: relative;
  z-index: 1;
  display: grid;
  place-items: center;
  padding: 4px 0;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--sto-text-secondary);
  cursor: pointer;
  transition: color 0.22s ease;
}
.script-switch button svg {
  width: 13px;
  height: 13px;
}
.script-switch button.on {
  color: #fff;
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
/* 还没生成课件：讲稿栏展示空状态，不再显示通用讲稿卡片 */
.script-empty {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 16px;
  border: 1px dashed rgba(22, 35, 59, 0.14);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.55);
  text-align: center;
}
.se-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  margin-bottom: 2px;
  border-radius: 12px;
  background: rgba(124, 107, 176, 0.1);
  color: var(--sto-primary);
}
.se-icon svg {
  width: 20px;
  height: 20px;
}
.se-title {
  margin: 0;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--sto-text-secondary);
}
.se-sub {
  margin: 0;
  font-size: 11px;
  color: var(--sto-text-faint);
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
/* 悬停卡片时浮出编辑 / 删除按钮 */
.script-actions {
  display: flex;
  gap: 8px;
  margin-top: auto;
  padding-top: 10px;
  opacity: 0;
  transform: translateY(3px);
  transition: opacity 0.16s ease, transform 0.16s ease;
}
.script-card:hover .script-actions,
.script-card:focus-visible .script-actions {
  opacity: 1;
  transform: translateY(0);
}
.sa-btn {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: rgba(124, 92, 255, 0.12);
  color: #6b5bd2;
  cursor: pointer;
  transition: background 0.14s ease, color 0.14s ease, transform 0.14s ease;
}
.sa-btn svg {
  width: 17px;
  height: 17px;
}
.sa-btn:hover {
  background: rgba(124, 92, 255, 0.24);
  transform: translateY(-1px);
}
.sa-btn.del:hover {
  background: rgba(255, 92, 92, 0.18);
  color: #d64545;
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
  background: var(--sto-primary);
  border-color: var(--sto-primary);
  color: #fff;
}
html[data-theme='dark'] .icon-btn:hover {
  background: #5a3fd0;
  border-color: #5a3fd0;
  color: #fff;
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
/* 深色主题下录音态保持红色 */
html[data-theme='dark'] .voice-btn.recording,
html[data-theme='dark'] .voice-btn.recording:hover {
  background: linear-gradient(135deg, #ff7a8a, #ef4444);
  color: #fff;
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
html[data-theme='dark'] .deck-line,
html[data-theme='dark'] .deck-card,
html[data-theme='dark'] .sk-line {
  background: linear-gradient(100deg, #16213a 20%, #1e2b47 40%, #16213a 60%);
  background-size: 200% 100%;
}
html[data-theme='dark'] .script-card {
  background: rgba(255, 255, 255, 0.04);
}
html[data-theme='dark'] .script-empty {
  border-color: rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.03);
}
html[data-theme='dark'] .script-switch {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.08);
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

/* 智能搜索：暗色下的推荐卡片 */
html[data-theme='dark'] .rec-title,
html[data-theme='dark'] .rec-sub {
  color: var(--sto-text-secondary);
}
html[data-theme='dark'] .rec-teacher-card {
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.1);
}
html[data-theme='dark'] .rec-teacher-card:hover {
  background: rgba(124, 92, 255, 0.16);
  border-color: rgba(124, 92, 255, 0.42);
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.35);
}
html[data-theme='dark'] .rec-teacher-card.selected {
  background: rgba(124, 92, 255, 0.22);
  border-color: var(--sto-primary-light);
}
html[data-theme='dark'] .rec-name,
html[data-theme='dark'] .rec-course-name {
  color: var(--sto-text);
}
html[data-theme='dark'] .rec-tag {
  background: rgba(124, 92, 255, 0.2);
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .rec-cover {
  background: linear-gradient(135deg, rgba(124, 92, 255, 0.24), rgba(56, 189, 248, 0.14));
  border-color: rgba(255, 255, 255, 0.1);
}
html[data-theme='dark'] .rec-live2d {
  background: linear-gradient(160deg, rgba(124, 92, 255, 0.26), rgba(56, 189, 248, 0.12));
}
html[data-theme='dark'] .rec-cover-fallback {
  color: var(--sto-primary-light);
}
html[data-theme='dark'] .switch-class-btn {
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.4);
}
</style>
