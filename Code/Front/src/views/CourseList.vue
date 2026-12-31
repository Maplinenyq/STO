<template>
  <div class="course-page" :class="{ 'page-entering': entering }">
    <CanvasBackground />

    <div class="page-inner">
      <header class="page-header">
        <h1 class="page-title">{{ isAdmin ? $t('course.adminTitle') : $t('course.studentTitle') }}</h1>

        <div class="header-actions">
          <div class="search-box">
            <svg class="search-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" />
              <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            <input
              v-model="keyword"
              type="text"
              :placeholder="isAdmin ? $t('course.searchAdmin') : $t('course.searchStudent')"
            />
          </div>
          <button class="ghost-btn" type="button" :disabled="importing" @click="fileInput?.click()">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 16V5m0 0 4 4m-4-4L8 9" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
              <path d="M4 17v2a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-2" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            {{ importing ? $t('course.importing') : $t('course.import') }}
          </button>
          <input
            ref="fileInput"
            class="file-input"
            type="file"
            accept=".pptx,.pdf"
            multiple
            @change="onFilesPicked"
          />
          <button class="ghost-btn" type="button" @click="openCreateFolder">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
              <path d="M12 11v5M9.5 13.5h5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
            </svg>
            {{ $t('course.newFolder') }}
          </button>
          <button class="ghost-btn back-home-btn" type="button" @click="goHome">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M19 12H6m0 0 5-5m-5 5 5 5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            {{ $t('common.backHome') }}
          </button>
        </div>
      </header>

      <!-- 路径面包屑 -->
      <nav class="crumbs" v-if="userStore.isLoggedIn">
        <button class="crumb" type="button" @click="goToCrumb(-1)">
          {{ isAdmin ? $t('course.adminTitle') : $t('course.studentTitle') }}
        </button>
        <template v-for="(crumb, index) in trail" :key="crumb.id">
          <span class="crumb-sep">/</span>
          <button
            class="crumb"
            :class="{ active: index === trail.length - 1 }"
            type="button"
            @click="goToCrumb(index)"
          >
            {{ crumb.name }}
          </button>
        </template>
      </nav>

      <div class="grid-wrap" v-loading="loading || searching">
        <div v-if="pagedItems.length" class="grid">
          <article
            v-for="(entry, index) in pagedItems"
            :key="entry.key"
            class="card"
            :style="{ '--i': index }"
            :class="entry.type === 'folder' ? 'folder-card' : 'file-card'"
            @click="entry.type === 'folder' ? openFolder(entry.data) : openViewer(entry.data)"
          >
            <div v-if="entry.type === 'folder'" class="thumb folder-thumb">
              <span class="badge count-badge">{{ $t('course.folderCount', { n: entry.data.itemCount || 0 }) }}</span>
              <el-dropdown
                class="card-menu"
                trigger="click"
                placement="bottom-end"
                popper-class="folder-menu-popper"
                @command="(cmd) => onFolderCommand(cmd, entry.data)"
                @click.stop
              >
                <button class="dots-btn" type="button" :aria-label="$t('course.folderActions')" @click.stop>
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <circle cx="5" cy="12" r="1.8" fill="currentColor" />
                    <circle cx="12" cy="12" r="1.8" fill="currentColor" />
                    <circle cx="19" cy="12" r="1.8" fill="currentColor" />
                  </svg>
                </button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="rename">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M4 20h4L19 9a2.1 2.1 0 0 0-3-3L5 17v3Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="M14.5 7.5 17 10" fill="none" stroke="currentColor" stroke-width="1.8" />
                      </svg>
                      {{ $t('course.rename') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="pin">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M9 4h6l-1 5 3 3v2H7v-2l3-3-1-5Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="M12 14v6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
                      </svg>
                      {{ entry.data.pinned ? $t('course.unpin') : $t('course.pin') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" divided class="danger-item">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M5 7h14M10 4h4M7 7l1 13h8l1-13M10 11v6M14 11v6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
                      {{ $t('course.delete') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <svg class="folder-icon" viewBox="0 0 64 64" aria-hidden="true">
                <path d="M8 18a6 6 0 0 1 6-6h11l6 6h19a6 6 0 0 1 6 6v26a6 6 0 0 1-6 6H14a6 6 0 0 1-6-6V18Z" fill="none" stroke="currentColor" stroke-width="4" stroke-linejoin="round" />
              </svg>
            </div>
            <div v-else class="thumb file-thumb">
              <el-dropdown
                class="card-menu"
                trigger="click"
                placement="bottom-end"
                popper-class="folder-menu-popper"
                @command="(cmd) => onFileCommand(cmd, entry.data)"
                @click.stop
              >
                <button class="dots-btn" type="button" :aria-label="$t('course.coursewareActions')" @click.stop>
                  <svg viewBox="0 0 24 24" aria-hidden="true">
                    <circle cx="5" cy="12" r="1.8" fill="currentColor" />
                    <circle cx="12" cy="12" r="1.8" fill="currentColor" />
                    <circle cx="19" cy="12" r="1.8" fill="currentColor" />
                  </svg>
                </button>
                <template #dropdown>
                  <el-dropdown-menu v-if="isAdmin">
                    <el-dropdown-item command="rename">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M4 20h4L19 9a2.1 2.1 0 0 0-3-3L5 17v3Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="M14.5 7.5 17 10" fill="none" stroke="currentColor" stroke-width="1.8" />
                      </svg>
                      {{ $t('course.rename') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="pin">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M9 4h6l-1 5 3 3v2H7v-2l3-3-1-5Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="M12 14v6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
                      </svg>
                      {{ entry.data.pinned ? $t('course.unpin') : $t('course.pin') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="move">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="M9 14h6m0 0-2.5-2.5M15 14l-2.5 2.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
                      {{ $t('course.moveToFolder') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete" divided class="danger-item">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M5 7h14M10 4h4M7 7l1 13h8l1-13M10 11v6M14 11v6" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
                      {{ $t('course.delete') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                  <el-dropdown-menu v-else>
                    <el-dropdown-item command="move">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="M9 14h6m0 0-2.5-2.5M15 14l-2.5 2.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
                      </svg>
                      {{ $t('course.moveToFolder') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="unfavorite">
                      <svg class="menu-icon" viewBox="0 0 24 24" aria-hidden="true">
                        <path d="m12 4 2.4 4.9 5.4.8-3.9 3.8.9 5.4-4.8-2.5-4.8 2.5.9-5.4L4.2 9.7l5.4-.8L12 4Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
                        <path d="m5 19 14-14" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
                      </svg>
                      {{ $t('course.removeFavorite') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <img v-if="covers[entry.data.id]" :src="covers[entry.data.id]" alt="" class="cover" />
              <div v-else class="cover-placeholder">
                <svg viewBox="0 0 48 48" aria-hidden="true">
                  <path d="M10 6h20l8 8v28a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2Z" fill="none" stroke="currentColor" stroke-width="3" stroke-linejoin="round" />
                  <path d="M30 6v8h8M16 24h16M16 31h16" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
                </svg>
                <span v-if="entry.data.status === 'PARSING' || entry.data.status === 'PENDING'" class="parsing">{{ $t('course.parsing') }}</span>
              </div>
              <!-- 左上角浏览次数：打开预览弹窗的次数 -->
              <span
                v-if="entry.data.status !== 'FAILED'"
                class="view-badge"
                :title="$t('common.views', { n: entry.data.viewCount || 0 })"
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" fill="none" stroke="currentColor" stroke-width="1.8" />
                  <circle cx="12" cy="12" r="3" fill="none" stroke="currentColor" stroke-width="1.8" />
                </svg>
                {{ entry.data.viewCount || 0 }}
              </span>
              <span v-if="entry.data.status === 'FAILED'" class="badge danger">{{ $t('course.parseFailed') }}</span>
            </div>

            <div class="card-meta">
              <template v-if="entry.type === 'folder'">
                <span class="folder-tag">{{ $t('course.folderTag') }}</span>
                <h3 class="card-title">{{ entry.data.name }}</h3>
              </template>
              <template v-else>
                <span v-if="entry.data.pinned" class="pin-tag">{{ $t('course.pinnedTag') }}</span>
                <h3 class="card-title">{{ coursewareTitle(entry.data) }}</h3>
                <p class="card-sub">
                  <svg class="sub-icon" viewBox="0 0 24 24" aria-hidden="true">
                    <path d="M6 4h9l4 4v12a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1Z" fill="none" stroke="currentColor" stroke-width="1.6" />
                  </svg>
                  {{ $t('common.pages', { n: entry.data.slideCount || 0 }) }} · {{ formatDate(entry.data.createdAt) }}
                </p>
              </template>
            </div>
          </article>
        </div>

        <el-empty
          v-else-if="!loading && !searching"
          :description="keyword ? $t('course.emptySearch') : (isAdmin ? $t('course.emptyAdmin') : $t('course.emptyStudent'))"
        />

        <BasePagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="totalItems"
          @change="onPageChange"
        />
      </div>

      <!-- 页脚 -->
      <footer class="footer">
        <div class="footer-inner">
          <span>{{ $t('home.footerPlatform') }}</span>
          <span>{{ $t('home.footerCredit') }}</span>
        </div>
      </footer>
    </div>

    <!-- 新建文件夹 -->
    <BaseDialog
      v-model="folderDialog"
      :title="$t('course.newFolderTitle')"
      :description="$t('course.newFolderDesc')"
      width="440px"
    >
      <el-input
        v-model="newFolderName"
        class="dialog-input"
        maxlength="128"
        :placeholder="$t('course.folderNamePlaceholder')"
        @keyup.enter="submitFolder"
      />
      <template #footer>
        <button class="dialog-btn" type="button" @click="folderDialog = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" :disabled="creating" @click="submitFolder">
          {{ creating ? $t('course.creating') : $t('course.create') }}
        </button>
      </template>
    </BaseDialog>

    <!-- 重命名文件夹 -->
    <BaseDialog
      v-model="renameDialog"
      :title="$t('course.renameFolderTitle')"
      :description="$t('course.renameFolderDesc')"
      width="440px"
    >
      <el-input
        v-model="renameValue"
        class="dialog-input"
        maxlength="128"
        :placeholder="$t('course.folderNamePlaceholder')"
        @keyup.enter="submitRename"
      />
      <template #footer>
        <button class="dialog-btn" type="button" @click="renameDialog = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" :disabled="renaming" @click="submitRename">
          {{ renaming ? $t('course.saving') : $t('course.save') }}
        </button>
      </template>
    </BaseDialog>

    <!-- 删除文件夹确认 -->
    <BaseDialog
      v-model="deleteDialog"
      :title="$t('course.deleteFolderTitle')"
      :description="deleteDescription"
      width="440px"
    >
      <template #footer>
        <button class="dialog-btn" type="button" @click="deleteDialog = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--danger" type="button" :disabled="deleting" @click="submitDelete">
          {{ deleting ? $t('course.deleting') : $t('course.delete') }}
        </button>
      </template>
    </BaseDialog>

    <!-- 课件操作：重命名 / 删除 -->
    <BaseDialog
      v-model="fileRenameDialog"
      :title="$t('course.renameCoursewareTitle')"
      :description="$t('course.renameCoursewareDesc')"
      width="440px"
    >
      <el-input
        v-model="fileRenameValue"
        class="dialog-input"
        maxlength="200"
        :placeholder="$t('course.coursewareNamePlaceholder')"
        @keyup.enter="submitFileRename"
      />
      <template #footer>
        <button class="dialog-btn" type="button" @click="fileRenameDialog = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" :disabled="fileRenaming" @click="submitFileRename">
          {{ fileRenaming ? $t('course.saving') : $t('course.save') }}
        </button>
      </template>
    </BaseDialog>

    <BaseDialog
      v-model="fileDeleteDialog"
      :title="$t('course.deleteCoursewareTitle')"
      :description="fileDeleteDescription"
      width="440px"
    >
      <template #footer>
        <button class="dialog-btn" type="button" @click="fileDeleteDialog = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--danger" type="button" :disabled="fileDeleting" @click="submitFileDelete">
          {{ fileDeleting ? $t('course.deleting') : $t('course.delete') }}
        </button>
      </template>
    </BaseDialog>

    <!-- 移动到文件夹 -->
    <BaseDialog
      v-model="moveDialog"
      :title="$t('course.moveTitle')"
      :description="$t('course.moveDesc')"
      width="460px"
    >
      <el-select v-model="moveTargetFolder" class="dialog-select" :placeholder="$t('course.movePlaceholder')">
        <el-option :value="0" :label="$t('course.rootOption')" />
        <el-option
          v-for="folder in moveFolderOptions"
          :key="folder.id"
          :value="folder.id"
          :label="folder.path"
        />
      </el-select>
      <template #footer>
        <button class="dialog-btn" type="button" @click="moveDialog = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--primary" type="button" :disabled="moving" @click="submitMove">
          {{ moving ? $t('course.moving') : $t('course.move') }}
        </button>
      </template>
    </BaseDialog>

    <!-- 课件预览（抽成公共组件，首页也可复用） -->
    <CoursewareViewer
      v-model="viewerVisible"
      :courseware="currentCw"
      :show-favorite="isStudent"
      :favorited="viewerFavorited"
      @view="onViewerCount"
      @toggle-favorite="toggleViewerFavorite"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import CanvasBackground from '@/components/CanvasBackground.vue'
import BaseDialog from '@/components/BaseDialog.vue'
import BasePagination from '@/components/BasePagination.vue'
import CoursewareViewer from '@/components/CoursewareViewer.vue'
import {
  createFolder,
  deleteCourseware,
  deleteFolder,
  favoriteCourseware,
  getCourseList,
  getCourseware,
  listCoursewares,
  listFavoriteCoursewares,
  listFolders,
  listAllFolders,
  moveCourseware,
  pinCourseware,
  renameCourseware,
  searchCoursewares,
  unfavoriteCourseware,
  updateFolder,
  uploadCourseware
} from '@/api'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/stores/user'
import { coursewareTitle } from '@/utils/courseware'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()

// 入场动效：纯 CSS 关键帧（与登录页一致），只播放一次，结束后不影响 hover
const entering = ref(true)
let enteringTimer = null

function goHome() {
  router.push('/')
}

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)
const isStudent = computed(() => userStore.isStudent)

const course = ref(null)
const folders = ref([])
const files = ref([])
const trail = ref([])
const keyword = ref('')
const loading = ref(false)
const importing = ref(false)
const fileInput = ref(null)

const covers = ref({})
let pollTimer = null

// 搜索（ES）
const searchResults = ref([])
const searching = ref(false)
let searchTimer = null

// 新建文件夹
const folderDialog = ref(false)
const newFolderName = ref('')
const creating = ref(false)

// 重命名文件夹
const renameDialog = ref(false)
const renameTarget = ref(null)
const renameValue = ref('')
const renaming = ref(false)

// 删除文件夹
const deleteDialog = ref(false)
const deleteTarget = ref(null)
const deleting = ref(false)
const deleteDescription = computed(() =>
  deleteTarget.value
    ? t('course.deleteFolderConfirm', { name: deleteTarget.value.name })
    : ''
)

// 课件操作：重命名 / 删除
const fileRenameDialog = ref(false)
const fileRenameTarget = ref(null)
const fileRenameValue = ref('')
const fileRenaming = ref(false)
const fileDeleteDialog = ref(false)
const fileDeleteTarget = ref(null)
const fileDeleting = ref(false)
const fileDeleteDescription = computed(() =>
  fileDeleteTarget.value
    ? t('course.deleteCoursewareConfirm', { name: coursewareTitle(fileDeleteTarget.value) })
    : ''
)

// 移动到文件夹
const moveDialog = ref(false)
const moveTarget = ref(null)
const moveTargetFolder = ref(0)
const moveFolderOptions = ref([])
const moving = ref(false)

// 查看器：弹窗已抽成 CoursewareViewer 组件，这里只保留打开状态
const viewerVisible = ref(false)
const currentCw = ref(null)
// 学生视角下当前预览的课件默认已收藏（列表本身来自收藏）
const viewerFavorited = ref(false)

const currentParentId = computed(() => (trail.value.length ? trail.value[trail.value.length - 1].id : null))

// 分页：文件夹视图前端分页，搜索结果走后端分页
const page = ref(1)
const pageSize = 12
const searchTotal = ref(0)

const allEntries = computed(() => {
  if (keyword.value.trim()) {
    // 两种角色的搜索都走 searchResults：管理员 ES 检索，学生收藏本地过滤
    return searchResults.value.map((item) => ({ type: 'file', data: item, key: 'c-' + item.id }))
  }
  return [
    ...folders.value.map((folder) => ({ type: 'folder', data: folder, key: 'f-' + folder.id })),
    ...files.value.map((item) => ({ type: 'file', data: item, key: 'c-' + item.id }))
  ]
})

const totalItems = computed(() =>
  keyword.value.trim() && isAdmin.value ? searchTotal.value : allEntries.value.length
)

const pagedItems = computed(() => {
  if (keyword.value.trim() && isAdmin.value) return allEntries.value
  const start = (page.value - 1) * pageSize
  return allEntries.value.slice(start, start + pageSize)
})

const formatDate = (value) => {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return String(value).slice(0, 10).replace(/-/g, '/')
  return `${d.getFullYear()}/${d.getMonth() + 1}/${d.getDate()}`
}

async function loadAll() {
  if (!course.value) return
  loading.value = true
  try {
    const parentId = currentParentId.value
    if (isAdmin.value) {
      const [folderRes, fileRes] = await Promise.all([
        listFolders(course.value.id, parentId),
        listCoursewares(course.value.id, parentId)
      ])
      folders.value = folderRes.data || []
      files.value = fileRes.data || []
    } else {
      // 学生视角：个人文件夹 + 收藏课件（按收藏所在文件夹过滤）
      const [folderRes, favRes] = await Promise.all([
        listFolders(course.value.id, parentId),
        listFavoriteCoursewares(parentId)
      ])
      folders.value = folderRes.data || []
      files.value = favRes.data || []
    }
    // 数据变少时把页码收回到有效范围
    const maxPage = Math.max(1, Math.ceil((folders.value.length + files.value.length) / pageSize))
    if (page.value > maxPage) page.value = maxPage
    loadCovers()
    schedulePoll()
  } finally {
    loading.value = false
  }
}

function loadCovers(list = files.value) {
  const pending = list.filter(
    (item) => item.status === 'READY' && item.slideCount > 0 && !covers.value[item.id]
  )
  if (!pending.length) return
  // 入场动画期间不抢主线程：等浏览器空闲再拉封面，避免背景动画掉帧
  const run = () => pending.forEach((item) => fetchCover(item.id))
  if (typeof window.requestIdleCallback === 'function') {
    window.requestIdleCallback(run, { timeout: 1500 })
  } else {
    setTimeout(run, 500)
  }
}

async function fetchCover(id) {
  try {
    // 页图接口需要鉴权，<img> 无法带 token，这里 fetch 成 blob 再转 objectURL
    const headers = {}
    if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
    const resp = await fetch(`/api/coursewares/${id}/slides/1`, { headers })
    if (!resp.ok) throw new Error('HTTP ' + resp.status)
    const blob = await resp.blob()
    // 直接属性赋值：只触发读了这个 key 的那张卡片重渲染，不再整网格重排
    covers.value[id] = URL.createObjectURL(blob)
  } catch (e) {
    // 封面加载失败不打断整页
  }
}

function schedulePoll() {
  if (pollTimer) clearInterval(pollTimer)
  const pending = files.value.some((c) => c.status === 'PENDING' || c.status === 'PARSING')
  if (pending) {
    pollTimer = setInterval(async () => {
      await loadAll()
    }, 3000)
  }
}

function openFolder(folder) {
  trail.value = [...trail.value, { id: folder.id, name: folder.name }]
  keyword.value = ''
  searchResults.value = []
  page.value = 1
  loadAll()
}

function goToCrumb(index) {
  trail.value = index < 0 ? [] : trail.value.slice(0, index + 1)
  keyword.value = ''
  searchResults.value = []
  page.value = 1
  loadAll()
}

// 搜索防抖 300ms：管理员走 ES（跨文件夹），学生拉全部收藏后本地过滤
watch(keyword, (value) => {
  if (searchTimer) clearTimeout(searchTimer)
  const kw = value.trim()
  page.value = 1
  if (!kw) {
    if (searchResults.value.length) {
      searchResults.value = []
      searchTotal.value = 0
    }
    return
  }
  searchTimer = setTimeout(() => runSearch(kw), 300)
})

// 翻页：管理员搜索态重新请求后端，其余由 pagedItems 本地切片
function onPageChange() {
  const kw = keyword.value.trim()
  if (kw && isAdmin.value) runSearch(kw)
}

async function runSearch(kw) {
  if (!course.value) return
  searching.value = true
  try {
    if (isAdmin.value) {
      const res = await searchCoursewares({
        courseId: course.value.id,
        q: kw,
        current: page.value,
        size: pageSize
      })
      searchResults.value = res.data?.records || []
      searchTotal.value = res.data?.total || 0
    } else {
      const res = await listFavoriteCoursewares()
      const filtered = (res.data || [])
        .filter((item) => (item.fileName || '').toLowerCase().includes(kw.toLowerCase()))
      searchResults.value = filtered
      searchTotal.value = filtered.length
    }
    loadCovers(searchResults.value)
  } catch (e) {
    searchResults.value = []
    searchTotal.value = 0
  } finally {
    searching.value = false
  }
}

function openCreateFolder() {
  newFolderName.value = ''
  folderDialog.value = true
}

async function submitFolder() {
  const name = newFolderName.value.trim()
  if (!name) {
    ElMessage.warning(t('course.msgEnterFolderName'))
    return
  }
  creating.value = true
  try {
    await createFolder({
      courseId: course.value?.id,
      parentId: currentParentId.value,
      name
    })
    folderDialog.value = false
    ElMessage.success(t('course.msgFolderCreated'))
    await loadAll()
  } catch (e) {
    // 拦截器已提示
  } finally {
    creating.value = false
  }
}

// ---------- 文件夹编辑：重命名 / 置顶 / 删除 ----------
function onFolderCommand(command, folder) {
  if (command === 'rename') {
    renameTarget.value = folder
    renameValue.value = folder.name
    renameDialog.value = true
  } else if (command === 'pin') {
    togglePin(folder)
  } else if (command === 'delete') {
    confirmDelete(folder)
  }
}

async function togglePin(folder) {
  try {
    await updateFolder(folder.id, { pinned: !folder.pinned })
    ElMessage.success(folder.pinned ? t('course.msgUnpinned') : t('course.msgPinned'))
    await loadAll()
  } catch (e) {
    // 拦截器已提示
  }
}

function confirmDelete(folder) {
  deleteTarget.value = folder
  deleteDialog.value = true
}

async function submitDelete() {
  if (!deleteTarget.value) return
  deleting.value = true
  try {
    await deleteFolder(deleteTarget.value.id)
    deleteDialog.value = false
    ElMessage.success(t('course.msgFolderDeleted'))
    await loadAll()
  } catch (e) {
    // 拦截器已提示（文件夹非空等）
  } finally {
    deleting.value = false
  }
}

// ---------- 课件编辑：重命名 / 删除 ----------
function onFileCommand(command, item) {
  if (command === 'rename') {
    fileRenameTarget.value = item
    fileRenameValue.value = coursewareTitle(item, { bracket: false, withSubtitle: false })
    fileRenameDialog.value = true
  } else if (command === 'pin') {
    toggleFilePin(item)
  } else if (command === 'move') {
    openMoveDialog(item)
  } else if (command === 'delete') {
    fileDeleteTarget.value = item
    fileDeleteDialog.value = true
  } else if (command === 'unfavorite') {
    unfavoriteFile(item)
  }
}

async function unfavoriteFile(item) {
  try {
    await unfavoriteCourseware(item.id)
    ElMessage.success(t('course.msgUnfavorited'))
    await loadAll()
  } catch (e) {
    // 拦截器已提示
  }
}

async function toggleFilePin(item) {
  try {
    await pinCourseware(item.id, !item.pinned)
    ElMessage.success(item.pinned ? t('course.msgUnpinned') : t('course.msgPinned'))
    await refreshAfterMutation()
  } catch (e) {
    // 拦截器已提示
  }
}

// 把扁平文件夹列表拼成「父 / 子」路径，便于选择
function buildFolderPaths(folders) {
  const map = new Map(folders.map((folder) => [folder.id, folder]))
  return folders.map((folder) => {
    const names = [folder.name]
    let parentId = folder.parentId
    let guard = 0
    while (parentId && map.has(parentId) && guard < 20) {
      const parent = map.get(parentId)
      names.unshift(parent.name)
      parentId = parent.parentId
      guard++
    }
    return { id: folder.id, path: names.join(' / ') }
  })
}

async function openMoveDialog(item) {
  moveTarget.value = item
  // 学生移动的是自己的收藏，默认回到根目录重新选择
  moveTargetFolder.value = isAdmin.value ? (item.folderId || 0) : 0
  moveFolderOptions.value = []
  moveDialog.value = true
  try {
    const res = await listAllFolders(course.value?.id)
    moveFolderOptions.value = buildFolderPaths(res.data || [])
  } catch (e) {
    // 拦截器已提示
  }
}

async function submitMove() {
  if (!moveTarget.value) return
  moving.value = true
  try {
    const folderId = moveTargetFolder.value === 0 ? null : moveTargetFolder.value
    if (isAdmin.value) {
      await moveCourseware(moveTarget.value.id, folderId)
    } else {
      await moveFavoriteCourseware(moveTarget.value.id, folderId)
    }
    moveDialog.value = false
    ElMessage.success(t('course.msgMoved'))
    await refreshAfterMutation()
  } catch (e) {
    // 拦截器已提示
  } finally {
    moving.value = false
  }
}

// 搜索态下改完数据要重跑检索，否则列表仍显示旧结果
async function refreshAfterMutation() {
  const kw = keyword.value.trim()
  if (kw) {
    await runSearch(kw)
  } else {
    await loadAll()
  }
}

async function submitFileRename() {
  if (!fileRenameTarget.value) return
  const name = fileRenameValue.value.trim()
  if (!name) {
    ElMessage.warning(t('course.msgEnterCoursewareName'))
    return
  }
  fileRenaming.value = true
  try {
    await renameCourseware(fileRenameTarget.value.id, name)
    fileRenameDialog.value = false
    ElMessage.success(t('course.msgRenamed'))
    await refreshAfterMutation()
  } catch (e) {
    // 拦截器已提示
  } finally {
    fileRenaming.value = false
  }
}

async function submitFileDelete() {
  if (!fileDeleteTarget.value) return
  fileDeleting.value = true
  try {
    await deleteCourseware(fileDeleteTarget.value.id)
    delete covers.value[fileDeleteTarget.value.id]
    fileDeleteDialog.value = false
    ElMessage.success(t('course.msgCoursewareDeleted'))
    await refreshAfterMutation()
  } catch (e) {
    // 拦截器已提示
  } finally {
    fileDeleting.value = false
  }
}

async function submitRename() {
  const name = renameValue.value.trim()
  if (!name) {
    ElMessage.warning(t('course.msgEnterFolderName'))
    return
  }
  renaming.value = true
  try {
    await updateFolder(renameTarget.value.id, { name })
    renameDialog.value = false
    ElMessage.success(t('course.msgRenamed'))
    await loadAll()
  } catch (e) {
    // 拦截器已提示
  } finally {
    renaming.value = false
  }
}

async function onFilesPicked(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (!files.length) return
  if (!course.value) {
    ElMessage.warning(t('course.msgNoCourse'))
    return
  }
  const allowed = ['pptx', 'pdf']
  const maxSize = 50 * 1024 * 1024
  importing.value = true
  let success = 0
  const failures = []
  for (const file of files) {
    const ext = (file.name.split('.').pop() || '').toLowerCase()
    if (!allowed.includes(ext)) {
      failures.push(t('course.uploadUnsupported', { name: file.name }))
      continue
    }
    if (file.size > maxSize) {
      failures.push(t('course.uploadTooLarge', { name: file.name }))
      continue
    }
    const formData = new FormData()
    formData.append('file', file)
    try {
      await uploadCourseware(formData, {
        courseId: course.value.id,
        folderId: currentParentId.value || undefined
      })
      success++
    } catch (e) {
      failures.push(file.name)
    }
  }
  importing.value = false
  if (success) {
    ElMessage.success(t('course.uploadSuccess', { n: success }))
  }
  if (failures.length) {
    ElMessage.warning(t('course.uploadPartial', { names: failures.join(t('common.listSeparator')) }))
  }
  await loadAll()
}

// ---------- 查看器 ----------
// 把最新浏览次数同步到列表 / 搜索结果里对应的卡片
function applyViewCount(id, count) {
  ;[files.value, searchResults.value].forEach((list) => {
    list.forEach((item) => {
      if (item.id === id) item.viewCount = count
    })
  })
  if (currentCw.value && currentCw.value.id === id) currentCw.value.viewCount = count
}

function openViewer(item) {
  currentCw.value = item
  // 学生列表/搜索结果本身来自收藏，按是否在列表里判断收藏态
  const inFavorites = files.value.some((i) => i.id === item.id)
    || searchResults.value.some((i) => i.id === item.id)
  viewerFavorited.value = isStudent.value && inFavorites
  viewerVisible.value = true
}

// 弹窗内收藏 / 取消收藏（学生）
async function toggleViewerFavorite() {
  const cw = currentCw.value
  if (!cw) return
  try {
    if (viewerFavorited.value) {
      await unfavoriteCourseware(cw.id)
      viewerFavorited.value = false
      files.value = files.value.filter((item) => item.id !== cw.id)
      searchResults.value = searchResults.value.filter((item) => item.id !== cw.id)
      ElMessage.success(t('course.msgUnfavorited'))
    } else {
      await favoriteCourseware(cw.id)
      viewerFavorited.value = true
      ElMessage.success(t('course.msgFavorited'))
    }
  } catch (e) {
    // 拦截器已提示
  }
}

// CoursewareViewer 打开时上报的次数回写到卡片
function onViewerCount({ id, count }) {
  applyViewCount(id, count)
}

onMounted(async () => {
  enteringTimer = setTimeout(() => { entering.value = false }, 1600)

  const res = await getCourseList()
  const list = res.data || []
  course.value = list[0] || null
  if (!course.value) {
    ElMessage.warning(t('course.msgNoCourse'))
    return
  }
  await loadAll()

  const openId = Number(route.query.open)
  if (Number.isInteger(openId) && openId > 0) {
    try {
      const detail = await getCourseware(openId)
      if (detail.data) await openViewer(detail.data)
    } catch (e) {
      // 课件可能已删除，保留课程列表即可
    }
  }
})

onBeforeUnmount(() => {
  if (enteringTimer) clearTimeout(enteringTimer)
  if (pollTimer) clearInterval(pollTimer)
  if (searchTimer) clearTimeout(searchTimer)
  Object.values(covers.value).forEach((url) => URL.revokeObjectURL(url))
})
</script>

<style scoped>
.course-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--sto-bg);
  overflow-x: hidden;
}
.page-inner {
  position: relative;
  z-index: 1;
  flex: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: 1180px;
  margin: 0 auto;
  padding: 46px 32px 0;
  box-sizing: border-box;
}
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}
.page-entering .page-header {
  animation: enter-drop 0.5s cubic-bezier(0.22, 1, 0.36, 1) backwards;
}
.page-entering .crumbs {
  animation: enter-rise 0.45s cubic-bezier(0.22, 1, 0.36, 1) 0.08s backwards;
}
.page-entering .grid .card {
  animation: enter-rise 0.55s cubic-bezier(0.22, 1, 0.36, 1) backwards;
  animation-delay: calc(0.16s + var(--i, 0) * 0.045s);
}
@keyframes enter-drop {
  from { opacity: 0; transform: translateY(-14px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes enter-rise {
  from { opacity: 0; transform: translateY(18px); }
  to { opacity: 1; transform: translateY(0); }
}
@media (prefers-reduced-motion: reduce) {
  .page-entering .page-header,
  .page-entering .crumbs,
  .page-entering .grid .card {
    animation: none;
  }
}
.page-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: var(--sto-text-dark);
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.search-box {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 240px;
  height: 40px;
  padding: 0 14px;
  border-radius: var(--sto-radius-pill);
  background: rgba(255, 255, 255, 0.75);
  border: 1px solid rgba(109, 74, 255, 0.16);
  box-shadow: 0 2px 10px rgba(30, 45, 90, 0.05);
  box-sizing: border-box;
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease,
              border-color 0.22s ease;
}
.search-box:hover,
.search-box:focus-within {
  transform: translateY(-2px) scale(1.02);
  border-color: rgba(109, 74, 255, 0.35);
  box-shadow: 0 10px 24px rgba(22, 35, 59, 0.1),
              0 0 0 1px rgba(109, 74, 255, 0.08);
}
.search-icon {
  width: 16px;
  height: 16px;
  color: var(--sto-text-muted);
  flex: none;
}
.search-box input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13px;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
}
.search-box input::placeholder {
  color: #a4b0c4;
}
.ghost-btn {
  position: relative;
  isolation: isolate;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 16px;
  border-radius: var(--sto-radius-pill);
  border: 1px solid rgba(109, 74, 255, 0.18);
  background: rgba(255, 255, 255, 0.75);
  color: var(--sto-text-dark);
  font-size: 13px;
  font-family: var(--sto-font);
  cursor: pointer;
  transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.22s ease,
              border-color 0.22s ease,
              color 0.22s ease;
  box-shadow: 0 2px 10px rgba(30, 45, 90, 0.05);
}
/* 与主页 pill 一致的底部紫色光晕 */
.ghost-btn::after {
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
.ghost-btn:hover:not(:disabled) {
  transform: translateY(-2px) scale(1.04);
  border-color: rgba(109, 74, 255, 0.4);
  color: var(--sto-primary);
  box-shadow: 0 10px 24px rgba(22, 35, 59, 0.1),
              0 0 0 1px rgba(109, 74, 255, 0.08);
}
.ghost-btn:hover:not(:disabled)::after {
  opacity: 1;
  transform: scaleX(1);
}
.ghost-btn:active:not(:disabled) {
  transform: translateY(0) scale(0.97);
}
.ghost-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.ghost-btn svg {
  width: 16px;
  height: 16px;
  transition: transform 0.2s ease;
}
.ghost-btn:hover:not(:disabled) svg {
  transform: translateY(-1px);
}
.file-input {
  display: none;
}

.crumbs {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 22px 0 18px;
  flex-wrap: wrap;
  font-family: var(--sto-font);
  font-size: 13px;
  line-height: 1.6;
}
.crumb {
  border: none;
  background: transparent;
  padding: 2px 4px;
  color: var(--sto-text-muted);
  font-family: inherit;
  font-size: 13px;
  font-weight: 400;
  line-height: inherit;
  cursor: pointer;
  border-radius: 6px;
  transition: color 0.2s ease;
}
.crumb:hover {
  color: var(--sto-primary);
}
.crumb.active {
  color: var(--sto-text-dark);
  cursor: default;
}
.crumb-sep {
  color: #c3cbdb;
  font-size: 13px;
}

.grid-wrap {
  min-height: 320px;
  padding-bottom: 56px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 26px 24px;
}
.card {
  cursor: pointer;
  transition: transform 0.22s ease;
}
.card:hover {
  transform: translateY(-4px);
}
.thumb {
  position: relative;
  aspect-ratio: 16 / 10;
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 6px 18px rgba(35, 50, 90, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.9);
}
.folder-thumb {
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(150deg, #eef0ff 0%, #e6e9ff 55%, #efeaff 100%);
}
.folder-icon {
  width: 58px;
  height: 58px;
  color: #a9b0ff;
}
.badge {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 3px 10px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.55);
  color: #fff;
  font-size: 11px;
  line-height: 1.4;
  backdrop-filter: blur(4px);
}
.badge.danger {
  left: 10px;
  right: auto;
  background: rgba(214, 69, 69, 0.85);
}
.count-badge {
  left: 10px;
  right: auto;
}
/* 课件卡片左上角浏览次数 */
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
/* 文件夹卡片右上角操作入口 */
.card-menu {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 2;
}
.dots-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: var(--sto-text-muted);
  cursor: pointer;
  opacity: 0;
  pointer-events: none;
  box-shadow: 0 2px 8px rgba(22, 35, 59, 0.12);
  transition: transform 0.2s ease, opacity 0.2s ease, color 0.2s ease, background 0.2s ease;
}
/* 鼠标移到卡片上才显示三个点 */
.card:hover .dots-btn,
.card:focus-within .dots-btn {
  opacity: 1;
  pointer-events: auto;
}
.dots-btn:hover {
  color: var(--sto-primary);
  background: #fff;
  transform: scale(1.08);
}
.dots-btn svg {
  width: 16px;
  height: 16px;
}
.file-thumb {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f6f4ee;
}
.cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: top center;
  display: block;
}
.cover-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: #c8c2b2;
}
.cover-placeholder svg {
  width: 42px;
  height: 42px;
}
.parsing {
  font-size: 11px;
  color: var(--sto-text-muted);
}
.card-meta {
  padding: 10px 4px 0;
}
.folder-tag {
  display: block;
  font-size: 11px;
  color: #8a7bff;
  margin-bottom: 2px;
}
.card-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--sto-text-dark);
  line-height: 1.45;
  display: -webkit-box;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.card-sub {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--sto-text-muted);
}
.sub-icon {
  width: 13px;
  height: 13px;
  flex: none;
  color: #9aa6bb;
}

.dialog-input :deep(.el-input__wrapper) {
  height: 44px;
  padding: 0 14px;
  border-radius: 12px;
  background: rgba(246, 247, 251, 0.9);
  box-shadow: 0 0 0 1px rgba(22, 35, 59, 0.1) inset;
  transition: box-shadow 0.2s ease, background 0.2s ease;
}
.dialog-input :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(109, 74, 255, 0.35) inset;
}
.dialog-input :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--sto-primary) inset,
              0 6px 16px rgba(109, 74, 255, 0.12);
}
.dialog-select {
  width: 100%;
}
.dialog-select :deep(.el-select__wrapper) {
  min-height: 44px;
  border-radius: 12px;
  background: rgba(246, 247, 251, 0.9);
  box-shadow: 0 0 0 1px rgba(22, 35, 59, 0.1) inset;
  transition: box-shadow 0.2s ease, background 0.2s ease;
}
.dialog-select :deep(.el-select__wrapper.is-focused) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--sto-primary) inset,
              0 6px 16px rgba(109, 74, 255, 0.12);
}
.pin-tag {
  display: inline-block;
  margin-bottom: 6px;
  padding: 1px 7px;
  border-radius: 6px;
  background: rgba(109, 74, 255, 0.1);
  color: var(--sto-primary);
  font-family: var(--sto-font);
  font-size: 11px;
  line-height: 18px;
}

/* 页脚 */
.footer {
  position: relative;
  z-index: 2;
  margin-top: auto;
  padding: 22px 0 24px;
  border-top: 1px solid rgba(43, 74, 122, 0.1);
}
.footer-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: var(--sto-text-faint);
}
@media (max-width: 640px) {
  .footer-inner {
    flex-direction: column;
    gap: 6px;
    text-align: center;
  }
}

/* ===== 深色主题适配 ===== */
html[data-theme='dark'] .ghost-btn {
  background: rgba(124, 92, 255, 0.16);
  border-color: rgba(124, 92, 255, 0.34);
  color: #e3ddff;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.25);
}

html[data-theme='dark'] .ghost-btn:hover:not(:disabled) {
  background: rgba(124, 92, 255, 0.26);
  border-color: rgba(124, 92, 255, 0.55);
  color: #fff;
  box-shadow: 0 10px 24px rgba(0, 0, 0, 0.35);
}

html[data-theme='dark'] .search-box {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(124, 92, 255, 0.28);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.25);
}

html[data-theme='dark'] .search-box:hover,
html[data-theme='dark'] .search-box:focus-within {
  background: rgba(255, 255, 255, 0.09);
  border-color: rgba(124, 92, 255, 0.55);
  box-shadow: 0 10px 24px rgba(0, 0, 0, 0.35);
}

html[data-theme='dark'] .search-box input::placeholder {
  color: var(--sto-text-faint);
}

html[data-theme='dark'] .thumb {
  background: #1a2438;
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.35);
}

html[data-theme='dark'] .folder-thumb {
  background: linear-gradient(150deg, #241f45 0%, #2a2452 55%, #241f45 100%);
}

html[data-theme='dark'] .file-thumb {
  background: #1a2438;
}

html[data-theme='dark'] .dots-btn {
  background: rgba(22, 31, 52, 0.9);
  color: var(--sto-text-muted);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.4);
}

html[data-theme='dark'] .dots-btn:hover {
  background: rgba(124, 92, 255, 0.3);
  color: #fff;
}

html[data-theme='dark'] .dialog-input :deep(.el-input__wrapper),
html[data-theme='dark'] .dialog-select :deep(.el-select__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.12) inset;
}

html[data-theme='dark'] .dialog-input :deep(.el-input__wrapper.is-focus),
html[data-theme='dark'] .dialog-select :deep(.el-select__wrapper.is-focused) {
  background: rgba(255, 255, 255, 0.1);
}

html[data-theme='dark'] .footer {
  border-top-color: rgba(255, 255, 255, 0.08);
}
</style>

<style>
/* 文件夹操作菜单（popper 挂载在 body，不能用 scoped） */
.folder-menu-popper.el-popper {
  padding: 6px;
  border-radius: 14px;
  border: 1px solid rgba(109, 74, 255, 0.12);
  box-shadow: 0 14px 34px rgba(22, 35, 59, 0.13);
}
.folder-menu-popper .el-dropdown-menu {
  min-width: 176px;
  padding: 0;
  background: transparent;
}
.folder-menu-popper .el-dropdown-menu__item {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 2px 0;
  padding: 9px 12px;
  border-radius: 9px;
  font-family: var(--sto-font);
  font-size: 13px;
  line-height: 1.4;
  color: var(--sto-text-dark);
  transition: background 0.18s ease, color 0.18s ease;
}
/* 灰底圆角长方形，四周留白，不铺满整行 */
.folder-menu-popper .el-dropdown-menu__item:not(.is-disabled):hover,
.folder-menu-popper .el-dropdown-menu__item:not(.is-disabled):focus {
  background: rgba(22, 35, 59, 0.06);
  color: var(--sto-primary);
}
.folder-menu-popper .menu-icon {
  width: 16px;
  height: 16px;
  flex-shrink: 0;
}
/* 分隔线改为内缩细线，不贴边 */
.folder-menu-popper .el-dropdown-menu__item--divided {
  position: relative;
  margin-top: 8px;
  border-top: none;
}
.folder-menu-popper .el-dropdown-menu__item--divided::before {
  content: '';
  position: absolute;
  top: -5px;
  left: 12px;
  right: 12px;
  height: 1px;
  background: rgba(22, 35, 59, 0.08);
}
.folder-menu-popper .el-dropdown-menu__item.danger-item {
  color: #d64545;
}
.folder-menu-popper .el-dropdown-menu__item.danger-item:hover {
  background: rgba(214, 69, 69, 0.08);
  color: #c0392b;
}
</style>
