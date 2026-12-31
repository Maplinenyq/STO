<template>
  <div class="teacher-page" :class="{ 'page-entering': entering }">
    <CanvasBackground />

    <div class="page-inner">
      <header class="page-header">
        <div class="title-wrap">
          <h1 class="page-title">{{ isAdmin ? $t('teacher.adminTitle') : $t('teacher.studentTitle') }}</h1>
          <p class="page-sub">
            {{ isAdmin ? $t('teacher.adminSub') : $t('teacher.studentSub') }}
          </p>
        </div>

        <div class="header-actions">
          <div class="search-box">
            <svg class="search-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" />
              <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            <input v-model="keyword" type="text" :placeholder="$t('teacher.searchPlaceholder')" />
          </div>
          <button v-if="isAdmin" class="ghost-btn" type="button" @click="openCreate">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 5v14M5 12h14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            {{ $t('teacher.newTeacher') }}
          </button>
          <button class="ghost-btn back-home-btn" type="button" @click="goHome">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M19 12H6m0 0 5-5m-5 5 5 5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            {{ $t('common.backHome') }}
          </button>
        </div>
      </header>

      <div class="grid-wrap" v-loading="loading">
        <div v-if="pagedTeachers.length" class="grid">
          <article
            v-for="(teacher, index) in pagedTeachers"
            :key="teacher.id"
            class="teacher-card"
            :class="{
              'is-selected': !isAdmin && teacher.id === selectedId,
              'is-disabled': !teacher.enabled
            }"
            :style="{ '--i': index }"
          >
            <div class="avatar-wrap">
              <Live2DTeacher
                v-if="teacher.modelType === 'live2d' && teacher.live2dModel"
                :key="teacher.id + teacher.live2dModel"
                :model-url="teacher.live2dModel"
                :frame="cardFrame(teacher)"
                :init-delay="index * 150"
                class="card-live2d"
              />
              <img v-else-if="teacher.avatarUrl" :src="teacher.avatarUrl" :alt="teacherName(teacher)" class="avatar" />
              <div v-else class="avatar avatar-fallback">{{ (teacherName(teacher) || $t('teacher.avatarFallback')).slice(0, 1) }}</div>
              <span class="model-badge" :class="teacher.modelType">
                {{ teacher.modelType === 'live2d' ? 'Live2D' : $t('teacher.modelBadgeImage') }}
              </span>
              <span v-if="!teacher.enabled" class="off-badge">{{ $t('teacher.disabled') }}</span>
            </div>

            <div class="card-meta">
              <div class="name-row">
                <h3 class="card-title">{{ teacherName(teacher) }}</h3>
              </div>
              <p class="greeting">{{ teacherGreeting(teacher) || $t('teacher.greetingFallback') }}</p>
              <div v-if="teacherTags(teacher).length" class="tag-row">
                <span v-for="tag in teacherTags(teacher)" :key="tag" class="tag">{{ tag }}</span>
              </div>

              <div class="card-actions">
                <button v-if="isAdmin" class="mini-btn" type="button" @click="openEdit(teacher)">{{ $t('teacher.edit') }}</button>
                <button v-if="teacher.id === selectedId" class="mini-btn selected" type="button" disabled>{{ $t('teacher.selected') }}</button>
                <button
                  v-else
                  class="mini-btn primary"
                  type="button"
                  :disabled="!teacher.enabled || choosing"
                  @click="choose(teacher)"
                >
                  {{ choosing ? $t('teacher.choosing') : $t('teacher.choose') }}
                </button>
              </div>
            </div>
          </article>
        </div>

        <el-empty
          v-else-if="!loading"
          :description="keyword ? $t('teacher.emptySearch') : (isAdmin ? $t('teacher.emptyAdmin') : $t('teacher.emptyStudent'))"
        />

        <BasePagination
          v-model:current-page="page"
          :page-size="pageSize"
          :total="totalItems"
          @change="onPageChange"
        />
      </div>

      <footer class="footer">
        <div class="footer-inner">
          <span>{{ $t('home.footerPlatform') }}</span>
          <span>{{ $t('home.footerCredit') }}</span>
        </div>
      </footer>
    </div>

    <!-- 新建 / 编辑教师 -->
    <BaseDialog
      v-model="editorVisible"
      :title="editingId ? $t('teacher.editTitle') : $t('teacher.createTitle')"
      :description="$t('teacher.editorDesc')"
      width="560px"
    >
      <div class="form">
        <label class="form-item">
          <span class="form-label">{{ $t('teacher.name') }}</span>
          <el-input v-model="form.name" maxlength="64" :placeholder="$t('teacher.namePlaceholder')" />
        </label>

        <div class="form-row">
          <label class="form-item">
            <span class="form-label">{{ $t('teacher.modelPath') }}</span>
            <el-input v-model="form.live2dModel" placeholder="/live2d/shizuku/shizuku.model.json" />
          </label>
          <label class="form-item form-item--narrow">
            <span class="form-label">{{ $t('teacher.sortOrder') }}</span>
            <el-input-number v-model="form.sortOrder" :min="0" :max="999" controls-position="right" />
          </label>
        </div>

        <label class="form-item">
          <span class="form-label">{{ $t('teacher.tagsLabel') }}</span>
          <el-input v-model="form.tags" maxlength="255" :placeholder="$t('teacher.tagsPlaceholder')" />
        </label>

        <label class="form-item">
          <span class="form-label">{{ $t('teacher.greeting') }}</span>
          <el-input
            v-model="form.greeting"
            type="textarea"
            :rows="2"
            maxlength="512"
            :placeholder="$t('teacher.greetingPlaceholder')"
          />
        </label>

        <label class="switch-row">
          <span class="form-label">{{ $t('teacher.enabled') }}</span>
          <el-switch v-model="form.enabled" />
        </label>
      </div>

      <template #footer>
        <div class="dialog-footer">
          <button
            v-if="editingId"
            class="dialog-btn dialog-btn--danger"
            type="button"
            @click="confirmDeleteEditing"
          >
            {{ $t('teacher.deleteTeacher') }}
          </button>
          <div class="dialog-footer-actions">
            <button class="dialog-btn" type="button" @click="editorVisible = false">{{ $t('common.cancel') }}</button>
            <button class="dialog-btn dialog-btn--primary" type="button" :disabled="saving" @click="submit">
              {{ saving ? $t('teacher.saving') : $t('teacher.save') }}
            </button>
          </div>
        </div>
      </template>
    </BaseDialog>

    <!-- 删除确认 -->
    <BaseDialog v-model="deleteVisible" :title="$t('teacher.deleteTeacher')" :description="deleteDescription" width="440px">
      <template #footer>
        <button class="dialog-btn" type="button" @click="deleteVisible = false">{{ $t('common.cancel') }}</button>
        <button class="dialog-btn dialog-btn--danger" type="button" :disabled="deleting" @click="submitDelete">
          {{ deleting ? $t('teacher.deleting') : $t('teacher.delete') }}
        </button>
      </template>
    </BaseDialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import CanvasBackground from '@/components/CanvasBackground.vue'
import BaseDialog from '@/components/BaseDialog.vue'
import BasePagination from '@/components/BasePagination.vue'
import Live2DTeacher from '@/components/Live2DTeacher.vue'
import {
  createTeacher,
  deleteTeacher,
  getTeacherList,
  getTeacherPreference,
  setTeacherPreference,
  updateTeacher
} from '@/api'
import { useUserStore } from '@/stores/user'
import { localizeTeacherGreeting, localizeTeacherName, localizeTeacherTags } from '@/utils/teacherText'

const router = useRouter()
const { t, locale } = useI18n()
const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const entering = ref(true)
let enteringTimer = null

const teachers = ref([])
const loading = ref(false)
const keyword = ref('')

// 学生当前选择的教师
const selectedId = ref(null)
const choosing = ref(false)

const filteredTeachers = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return teachers.value
  return teachers.value.filter((item) => [
    item.name,
    localizeTeacherName(item.name, locale.value),
    item.tags,
    localizeTeacherTags(item.tags, locale.value).join(','),
    localizeTeacherGreeting(item.greeting, locale.value)
  ].some((value) => (value || '').toLowerCase().includes(kw)))
})

function teacherGreeting(teacher) {
  return localizeTeacherGreeting(teacher?.greeting, locale.value)
}

function teacherName(teacher) {
  return localizeTeacherName(teacher?.name, locale.value)
}

function teacherTags(teacher) {
  return localizeTeacherTags(teacher?.tags, locale.value)
}

// 卡片分页：每页 8 个，不足一页时 BasePagination 自动隐藏
const page = ref(1)
const pageSize = 8
const totalItems = computed(() => filteredTeachers.value.length)
const pagedTeachers = computed(() => {
  const start = (page.value - 1) * pageSize
  return filteredTeachers.value.slice(start, start + pageSize)
})

// 搜索关键词变化回到第一页；列表变短时收敛页码避免越界
watch(keyword, () => {
  page.value = 1
})
watch(totalItems, () => {
  const maxPage = Math.max(1, Math.ceil(totalItems.value / pageSize))
  if (page.value > maxPage) page.value = maxPage
})

function onPageChange() {
  document.querySelector('.grid-wrap')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

// 新建 / 编辑
const editorVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({
  name: '',
  live2dModel: '',
  greeting: '',
  tags: '',
  sortOrder: 0,
  enabled: true
})

// 删除
const deleteVisible = ref(false)
const deleteTarget = ref(null)
const deleting = ref(false)
const deleteDescription = computed(() =>
  deleteTarget.value
    ? t('teacher.deleteConfirm', { name: deleteTarget.value.name })
    : ''
)

function goHome() {
  router.push('/')
}

function parseTags(tags) {
  return (tags || '')
    .split(/[,，]/)
    .map((tag) => tag.trim())
    .filter(Boolean)
}

// 全身校服模型在卡片里裁成半身；本身就是胸像/半身的模型完整展示
function cardFrame(teacher) {
  const url = teacher.live2dModel || ''
  return ['/chitose/', '/hibiki/', '/tsumiki/', '/z16/', '/haru/'].some((key) => url.includes(key))
    ? 'bust'
    : 'contain'
}

async function load() {
  loading.value = true
  try {
    const res = await getTeacherList()
    teachers.value = res.data || []
    const pref = await getTeacherPreference()
    selectedId.value = pref.data?.id || null
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    name: '',
    live2dModel: '',
    greeting: '',
    tags: '',
    sortOrder: teachers.value.length + 1,
    enabled: true
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  editorVisible.value = true
}

function openEdit(teacher) {
  editingId.value = teacher.id
  Object.assign(form, {
    name: teacher.name || '',
    live2dModel: teacher.live2dModel || '',
    greeting: teacher.greeting || '',
    tags: teacher.tags || '',
    sortOrder: teacher.sortOrder ?? 0,
    enabled: teacher.enabled !== false
  })
  editorVisible.value = true
}

async function submit() {
  if (!form.name.trim()) {
    ElMessage.warning(t('teacher.msgEnterName'))
    return
  }
  if (!form.live2dModel.trim()) {
    ElMessage.warning(t('teacher.msgEnterModel'))
    return
  }
  const payload = {
    name: form.name.trim(),
    avatarUrl: '',
    modelType: 'live2d',
    live2dModel: form.live2dModel.trim(),
    greeting: form.greeting.trim(),
    tags: form.tags.trim(),
    sortOrder: form.sortOrder ?? 0,
    enabled: form.enabled
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateTeacher(editingId.value, payload)
      ElMessage.success(t('teacher.msgUpdated'))
    } else {
      await createTeacher(payload)
      ElMessage.success(t('teacher.msgCreated'))
    }
    editorVisible.value = false
    await load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

function confirmDeleteEditing() {
  if (!editingId.value) return
  deleteTarget.value = { id: editingId.value, name: form.name || t('teacher.thisTeacher') }
  deleteVisible.value = true
}

async function submitDelete() {
  if (!deleteTarget.value) return
  deleting.value = true
  try {
    await deleteTeacher(deleteTarget.value.id)
    deleteVisible.value = false
    editorVisible.value = false
    ElMessage.success(t('teacher.msgDeleted'))
    await load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    deleting.value = false
  }
}

async function choose(teacher) {
  if (choosing.value || teacher.id === selectedId.value) return
  choosing.value = true
  try {
    await setTeacherPreference(teacher.id)
    selectedId.value = teacher.id
    ElMessage.success(t('teacher.msgChosen', { name: teacherName(teacher) }))
  } catch (e) {
    // 拦截器已提示
  } finally {
    choosing.value = false
  }
}

onMounted(async () => {
  enteringTimer = setTimeout(() => {
    entering.value = false
  }, 1600)
  await load()
})

onBeforeUnmount(() => {
  if (enteringTimer) clearTimeout(enteringTimer)
})
</script>

<style scoped>
.teacher-page {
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
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}
.page-entering .page-header {
  animation: enter-drop 0.5s cubic-bezier(0.22, 1, 0.36, 1) backwards;
}
.page-entering .grid .teacher-card {
  animation: enter-rise 0.55s cubic-bezier(0.22, 1, 0.36, 1) backwards;
  animation-delay: calc(0.16s + var(--i, 0) * 0.05s);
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
  .page-entering .grid .teacher-card {
    animation: none;
  }
}
.title-wrap {
  min-width: 0;
}
.page-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: var(--sto-text-dark);
}
.page-sub {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--sto-text-muted);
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
.ghost-btn svg {
  width: 16px;
  height: 16px;
  transition: transform 0.2s ease;
}

.grid-wrap {
  min-height: 320px;
  padding: 28px 0 56px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(224px, 1fr));
  gap: 28px 24px;
}
.teacher-card {
  position: relative;
  display: flex;
  flex-direction: column;
  border-radius: 18px;
  background: linear-gradient(180deg, #f3efff 0%, #f8f5ff 30%, #ffffff 64%);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 10px 26px rgba(35, 50, 90, 0.08);
  overflow: hidden;
  transition: transform 0.24s ease, box-shadow 0.24s ease, border-color 0.24s ease;
}
.teacher-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 18px 38px rgba(35, 50, 90, 0.14);
}
.teacher-card.is-selected {
  border-color: rgba(109, 74, 255, 0.55);
  box-shadow: 0 16px 36px rgba(109, 74, 255, 0.22);
}
.teacher-card.is-disabled {
  opacity: 0.72;
}
.avatar-wrap {
  position: relative;
  aspect-ratio: 3 / 4;
  overflow: hidden;
  background: transparent;
}
.avatar-wrap::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 64px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0), rgba(255, 255, 255, 0.96));
  pointer-events: none;
  z-index: 1;
}
.card-live2d {
  width: 100%;
  height: 100%;
}
.avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: top center;
  display: block;
}
.avatar-fallback {
  display: grid;
  place-items: center;
  font-family: var(--sto-font-display);
  font-size: 54px;
  color: #7c5cff;
  background: radial-gradient(circle at 30% 22%, #f1ecff, #d9ccff 62%, #bda6ff 100%);
}
.model-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 2;
  padding: 3px 9px;
  border-radius: var(--sto-radius-pill);
  font-size: 11px;
  line-height: 1.4;
  color: #fff;
  background: rgba(124, 92, 255, 0.85);
  backdrop-filter: blur(4px);
}
.model-badge.image {
  background: rgba(22, 35, 59, 0.55);
}
.off-badge {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 2;
  padding: 3px 9px;
  border-radius: var(--sto-radius-pill);
  font-size: 11px;
  color: #fff;
  background: rgba(214, 69, 69, 0.82);
}
.card-meta {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px 16px;
}
.name-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}
.card-title {
  margin: 0;
  font-family: var(--sto-font-display);
  font-size: 17px;
  font-weight: 700;
  color: var(--sto-text-dark);
}
.greeting {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--sto-text-muted);
  display: -webkit-box;
  line-clamp: 2;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 41px;
}
.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.tag {
  padding: 2px 8px;
  border-radius: var(--sto-radius-pill);
  background: rgba(22, 35, 59, 0.05);
  font-size: 11px;
  color: var(--sto-text-secondary);
}
.card-actions {
  display: flex;
  gap: 8px;
  margin-top: auto;
  padding-top: 4px;
}
.mini-btn {
  flex: 1;
  height: 34px;
  border-radius: 10px;
  border: 1px solid rgba(22, 35, 59, 0.12);
  background: #fff;
  color: var(--sto-text-dark);
  font-family: var(--sto-font);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.mini-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  border-color: rgba(109, 74, 255, 0.35);
  color: var(--sto-primary);
  box-shadow: 0 6px 16px rgba(22, 35, 59, 0.08);
}
.mini-btn.primary {
  border: none;
  color: #fff;
  background: linear-gradient(135deg, #8a6bff, #6d4aff);
  box-shadow: 0 8px 18px rgba(109, 74, 255, 0.24);
}
.mini-btn.primary:hover:not(:disabled) {
  color: #fff;
}
.mini-btn.selected {
  border-color: rgba(109, 74, 255, 0.4);
  color: var(--sto-primary);
  background: rgba(109, 74, 255, 0.08);
  cursor: default;
}
.mini-btn.danger {
  flex: 0 0 auto;
  width: 64px;
  border-color: rgba(214, 69, 69, 0.25);
  color: #d64545;
}
.mini-btn.danger:hover:not(:disabled) {
  border-color: rgba(214, 69, 69, 0.5);
  color: #c0392b;
  background: rgba(214, 69, 69, 0.06);
}
.mini-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.form-row {
  display: flex;
  gap: 14px;
}
.form-item {
  display: flex;
  flex-direction: column;
  gap: 7px;
  flex: 1;
  min-width: 0;
}
.form-item--narrow {
  flex: 0 0 132px;
}
.form-label {
  font-size: 12.5px;
  color: var(--sto-text-secondary);
}
.form :deep(.el-input__wrapper),
.form :deep(.el-textarea__inner) {
  border-radius: 11px;
  background: rgba(246, 247, 251, 0.9);
  box-shadow: 0 0 0 1px rgba(22, 35, 59, 0.1) inset;
}
.form :deep(.el-input__wrapper.is-focus),
.form :deep(.el-textarea__inner:focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--sto-primary) inset;
}
.form :deep(.el-input-number) {
  width: 100%;
}
.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 0;
}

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
.dialog-footer {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 12px;
}
.dialog-footer-actions {
  display: flex;
  gap: 10px;
  margin-left: auto;
}
@media (max-width: 640px) {
  .form-row {
    flex-direction: column;
  }
  .form-item--narrow {
    flex: 1;
  }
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

html[data-theme='dark'] .teacher-card {
  background: linear-gradient(180deg, #241f45 0%, #1b2340 40%, #16213a 100%);
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 10px 26px rgba(0, 0, 0, 0.4);
}

html[data-theme='dark'] .teacher-card:hover {
  box-shadow: 0 18px 38px rgba(0, 0, 0, 0.5);
}

html[data-theme='dark'] .teacher-card.is-selected {
  border-color: rgba(124, 92, 255, 0.6);
  box-shadow: 0 16px 36px rgba(0, 0, 0, 0.5);
}

html[data-theme='dark'] .avatar-wrap::after {
  background: linear-gradient(180deg, rgba(22, 33, 58, 0), rgba(22, 33, 58, 0.96));
}

html[data-theme='dark'] .avatar-fallback {
  background: radial-gradient(circle at 30% 22%, #3a2f68, #2b2450 62%, #201a3d 100%);
  color: #c9bcff;
}

html[data-theme='dark'] .tag {
  background: rgba(255, 255, 255, 0.08);
}

html[data-theme='dark'] .mini-btn {
  background: rgba(255, 255, 255, 0.06);
  border-color: rgba(255, 255, 255, 0.14);
  color: var(--sto-text-dark);
}

html[data-theme='dark'] .mini-btn:hover:not(:disabled) {
  border-color: rgba(124, 92, 255, 0.5);
  color: var(--sto-primary-light);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.35);
}

html[data-theme='dark'] .mini-btn.primary {
  background: linear-gradient(135deg, #8a6bff, #6d4aff);
  color: #fff;
  border: none;
}

html[data-theme='dark'] .mini-btn.selected {
  background: rgba(124, 92, 255, 0.18);
  border-color: rgba(124, 92, 255, 0.5);
  color: var(--sto-primary-light);
}

html[data-theme='dark'] .mini-btn.danger {
  background: rgba(214, 69, 69, 0.12);
  border-color: rgba(214, 69, 69, 0.4);
  color: #ff8b99;
}

html[data-theme='dark'] .mini-btn.danger:hover:not(:disabled) {
  background: rgba(214, 69, 69, 0.2);
  border-color: rgba(214, 69, 69, 0.6);
  color: #ffb3bd;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper),
html[data-theme='dark'] .form :deep(.el-textarea__inner) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.12) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper.is-focus),
html[data-theme='dark'] .form :deep(.el-textarea__inner:focus) {
  background: rgba(255, 255, 255, 0.1);
}

html[data-theme='dark'] .footer {
  border-top-color: rgba(255, 255, 255, 0.08);
}
</style>
