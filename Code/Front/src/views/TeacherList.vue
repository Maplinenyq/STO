<template>
  <div class="teacher-page" :class="{ 'page-entering': entering }">
    <AmbientBackground />

    <div class="page-inner">
      <header class="page-header">
        <div class="title-wrap">
          <h1 class="page-title">{{ isAdmin ? '教师管理' : '选择教师' }}</h1>
          <p class="page-sub">
            {{ isAdmin ? '维护数字教师形象与介绍，学生只能从已启用的教师中选择' : '选择一位喜欢的教师，进入课堂后将由 TA 为你讲解课件' }}
          </p>
        </div>

        <div class="header-actions">
          <div class="search-box">
            <svg class="search-icon" viewBox="0 0 24 24" aria-hidden="true">
              <circle cx="11" cy="11" r="6.5" fill="none" stroke="currentColor" stroke-width="2" />
              <path d="m16 16 4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            <input v-model="keyword" type="text" placeholder="搜索教师 / 标签" />
          </div>
          <button v-if="isAdmin" class="ghost-btn" type="button" @click="openCreate">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M12 5v14M5 12h14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
            新建教师
          </button>
          <button class="ghost-btn back-home-btn" type="button" @click="goHome">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M19 12H6m0 0 5-5m-5 5 5 5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            返回首页
          </button>
        </div>
      </header>

      <div class="grid-wrap" v-loading="loading">
        <div v-if="filteredTeachers.length" class="grid">
          <article
            v-for="(teacher, index) in filteredTeachers"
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
                class="card-live2d"
              />
              <img v-else-if="teacher.avatarUrl" :src="teacher.avatarUrl" :alt="teacher.name" class="avatar" />
              <div v-else class="avatar avatar-fallback">{{ (teacher.name || '师').slice(0, 1) }}</div>
              <span class="model-badge" :class="teacher.modelType">
                {{ teacher.modelType === 'live2d' ? 'Live2D' : '立绘' }}
              </span>
              <span v-if="!teacher.enabled" class="off-badge">已停用</span>
            </div>

            <div class="card-meta">
              <div class="name-row">
                <h3 class="card-title">{{ teacher.name }}</h3>
              </div>
              <p class="greeting">{{ teacher.greeting || '这位老师还没有填写开场白。' }}</p>
              <div v-if="parseTags(teacher.tags).length" class="tag-row">
                <span v-for="tag in parseTags(teacher.tags)" :key="tag" class="tag">{{ tag }}</span>
              </div>

              <div class="card-actions">
                <button v-if="isAdmin" class="mini-btn" type="button" @click="openEdit(teacher)">编辑</button>
                <button v-if="teacher.id === selectedId" class="mini-btn selected" type="button" disabled>已选择</button>
                <button
                  v-else
                  class="mini-btn primary"
                  type="button"
                  :disabled="!teacher.enabled || choosing"
                  @click="choose(teacher)"
                >
                  {{ choosing ? '选择中…' : '选择 TA' }}
                </button>
              </div>
            </div>
          </article>
        </div>

        <el-empty
          v-else-if="!loading"
          :description="keyword ? '没有匹配的教师' : (isAdmin ? '还没有教师，点右上角新建教师' : '暂时没有可选择的教师')"
        />
      </div>

      <footer class="footer">
        <div class="footer-inner">
          <span>STO · AI 数字虚拟教师在线教学平台</span>
          <span>© 2026 STO · 20230144022宁永前 · 毕业设计</span>
        </div>
      </footer>
    </div>

    <!-- 新建 / 编辑教师 -->
    <BaseDialog
      v-model="editorVisible"
      :title="editingId ? '编辑教师' : '新建教师'"
      description="每位教师对应一个 Live2D 模型，课堂上会加载该模型作为数字教师形象。"
      width="560px"
    >
      <div class="form">
        <label class="form-item">
          <span class="form-label">教师名称</span>
          <el-input v-model="form.name" maxlength="64" placeholder="例如：林汐" />
        </label>

        <div class="form-row">
          <label class="form-item">
            <span class="form-label">Live2D 模型路径</span>
            <el-input v-model="form.live2dModel" placeholder="/live2d/shizuku/shizuku.model.json" />
          </label>
          <label class="form-item form-item--narrow">
            <span class="form-label">排序</span>
            <el-input-number v-model="form.sortOrder" :min="0" :max="999" controls-position="right" />
          </label>
        </div>

        <label class="form-item">
          <span class="form-label">标签（英文或中文逗号分隔）</span>
          <el-input v-model="form.tags" maxlength="255" placeholder="耐心细致,思路严谨,举一反三" />
        </label>

        <label class="form-item">
          <span class="form-label">开场白</span>
          <el-input
            v-model="form.greeting"
            type="textarea"
            :rows="2"
            maxlength="512"
            placeholder="进入课堂时老师说的第一句话"
          />
        </label>

        <label class="switch-row">
          <span class="form-label">启用该教师</span>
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
            删除教师
          </button>
          <div class="dialog-footer-actions">
            <button class="dialog-btn" type="button" @click="editorVisible = false">取消</button>
            <button class="dialog-btn dialog-btn--primary" type="button" :disabled="saving" @click="submit">
              {{ saving ? '保存中…' : '保存' }}
            </button>
          </div>
        </div>
      </template>
    </BaseDialog>

    <!-- 删除确认 -->
    <BaseDialog v-model="deleteVisible" title="删除教师" :description="deleteDescription" width="440px">
      <template #footer>
        <button class="dialog-btn" type="button" @click="deleteVisible = false">取消</button>
        <button class="dialog-btn dialog-btn--danger" type="button" :disabled="deleting" @click="submitDelete">
          {{ deleting ? '删除中…' : '删除' }}
        </button>
      </template>
    </BaseDialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AmbientBackground from '@/components/AmbientBackground.vue'
import BaseDialog from '@/components/BaseDialog.vue'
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

const router = useRouter()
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
  return teachers.value.filter((t) =>
    [t.name, t.tags].some((value) => (value || '').toLowerCase().includes(kw))
  )
})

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
    ? `确定删除教师「${deleteTarget.value.name}」吗？已选择该教师的学生会被清除选择，无法恢复。`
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
    ElMessage.warning('请输入教师名称')
    return
  }
  if (!form.live2dModel.trim()) {
    ElMessage.warning('请输入 Live2D 模型路径')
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
      ElMessage.success('教师已更新')
    } else {
      await createTeacher(payload)
      ElMessage.success('教师已创建')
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
  deleteTarget.value = { id: editingId.value, name: form.name || '该教师' }
  deleteVisible.value = true
}

async function submitDelete() {
  if (!deleteTarget.value) return
  deleting.value = true
  try {
    await deleteTeacher(deleteTarget.value.id)
    deleteVisible.value = false
    editorVisible.value = false
    ElMessage.success('教师已删除')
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
    ElMessage.success(`已选择 ${teacher.name} 老师，进入课堂即可体验`)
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
  margin-top: 4px;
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
</style>
