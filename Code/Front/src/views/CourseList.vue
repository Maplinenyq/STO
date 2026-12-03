<template>
  <div class="course-page">
    <header class="page-header">
      <div class="header-text">
        <h1>课程中心</h1>
        <p class="sub">
          把 PPT / PDF 放入工作区 <code>Class</code> 目录，点击「导入课件」即可自动复制入库并生成页图
          <span class="hint">（未配置 API Key 时仅生成页图，向量化与问答暂不可用）</span>
        </p>
      </div>
      <div class="actions">
        <el-button @click="$router.push('/')">返回首页</el-button>
        <el-button type="primary" :loading="importing" @click="handleImport">导入 Class 目录课件</el-button>
      </div>
    </header>

    <el-card class="course-card" v-loading="loading" v-if="currentCourse">
      <template #header>
        <div class="course-head">
          <span class="course-name">{{ currentCourse.name }}</span>
          <el-tag v-if="currentCourse.code" size="small" type="info">{{ currentCourse.code }}</el-tag>
          <span v-if="currentCourse.description" class="course-desc">{{ currentCourse.description }}</span>
        </div>
      </template>

      <el-table :data="coursewares" stripe style="width: 100%">
        <el-table-column prop="fileName" label="课件名称" min-width="260" show-overflow-tooltip />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.fileType === 'pdf' ? 'danger' : 'primary'">
              {{ (row.fileType || '').toUpperCase() }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="解析状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="页数" width="80" prop="slideCount" />
        <el-table-column label="切片" width="80" prop="chunkCount" />
        <el-table-column label="大小" width="110">
          <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column label="导入时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              size="small" type="primary" link
              :disabled="row.status !== 'READY' || !row.slideCount"
              @click="openViewer(row)">查看</el-button>
            <el-button size="small" link @click="loadCoursewares">刷新</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无课件，点击右上角「导入 Class 目录课件」开始" />
        </template>
      </el-table>
    </el-card>

    <el-empty v-else-if="!loading" description="还没有课程" />

    <!-- 页图翻页查看 -->
    <el-dialog v-model="viewerVisible" :title="viewerTitle" width="82%" top="5vh" @close="closeViewer">
      <div class="viewer" v-if="currentCw">
        <div class="viewer-toolbar">
          <el-button :disabled="pageNo <= 1" @click="pageNo--">上一页</el-button>
          <span class="page-info">{{ pageNo }} / {{ currentCw.slideCount }}</span>
          <el-button :disabled="pageNo >= currentCw.slideCount" @click="pageNo++">下一页</el-button>
          <el-input-number
            v-model="pageNo" :min="1" :max="currentCw.slideCount"
            size="small" style="width: 130px; margin-left: 12px" />
          <span v-if="currentCw.status === 'FAILED'" class="fail-msg">
            解析失败：{{ currentCw.errorMsg }}
          </span>
        </div>
        <div class="slide-wrap" v-loading="imgLoading">
          <img v-if="slideUrl" :src="slideUrl" class="slide-img" alt="幻灯片页图" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { getCourseList, listCoursewares, importCoursewares } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const courses = ref([])
const currentCourse = ref(null)
const coursewares = ref([])
const loading = ref(false)
const importing = ref(false)
let pollTimer = null

const viewerVisible = ref(false)
const currentCw = ref(null)
const pageNo = ref(1)
const slideUrl = ref('')
const imgLoading = ref(false)
let objectUrl = null

const statusMap = {
  PENDING: { text: '等待解析', type: 'info' },
  PARSING: { text: '解析中', type: 'warning' },
  READY: { text: '就绪', type: 'success' },
  FAILED: { text: '失败', type: 'danger' }
}
const statusType = (s) => statusMap[s]?.type || 'info'
const statusText = (s) => statusMap[s]?.text || s

const formatSize = (b) => {
  if (!b) return '0 B'
  return b > 1024 * 1024 ? (b / 1024 / 1024).toFixed(1) + ' MB' : (b / 1024).toFixed(0) + ' KB'
}
const formatTime = (t) => {
  if (!t) return ''
  if (Array.isArray(t)) return t.slice(0, 6).map((n, i) => (i === 1 ? n : n).toString().padStart(2, '0')).join('-').replace(/(\d{4}-\d{2}-\d{2})-(\d{2})-(\d{2})/, '$1 $2:$3')
  return String(t).replace('T', ' ').slice(0, 19)
}

const viewerTitle = () => currentCw.value ? `课件预览 · ${currentCw.value.fileName}` : '课件预览'

async function loadCourses() {
  const res = await getCourseList()
  courses.value = res.data || []
  if (courses.value.length) {
    currentCourse.value = courses.value[0]
    await loadCoursewares()
  }
}

async function loadCoursewares() {
  if (!currentCourse.value) return
  loading.value = true
  try {
    const res = await listCoursewares(currentCourse.value.id)
    coursewares.value = res.data || []
    schedulePoll()
  } finally {
    loading.value = false
  }
}

function schedulePoll() {
  if (pollTimer) clearInterval(pollTimer)
  const pending = coursewares.value.some((c) => c.status === 'PENDING' || c.status === 'PARSING')
  if (pending) {
    pollTimer = setInterval(() => loadCoursewares(), 3000)
  }
}

async function handleImport() {
  importing.value = true
  try {
    const res = await importCoursewares(currentCourse.value?.id)
    const r = res.data || {}
    const detail = (r.messages || []).slice(0, 3).join('；')
    ElMessage.success(`导入完成：新增 ${r.imported} 个，跳过 ${r.skipped} 个${detail ? '（' + detail + '）' : ''}`)
    await loadCoursewares()
  } catch (e) {
    // 拦截器已统一提示
  } finally {
    importing.value = false
  }
}

async function openViewer(row) {
  currentCw.value = row
  pageNo.value = 1
  viewerVisible.value = true
  await nextTick()
  await loadSlide()
}

function closeViewer() {
  revokeSlide()
  currentCw.value = null
}

function revokeSlide() {
  if (objectUrl) {
    URL.revokeObjectURL(objectUrl)
    objectUrl = null
  }
  slideUrl.value = ''
}

async function loadSlide() {
  if (!currentCw.value) return
  imgLoading.value = true
  revokeSlide()
  try {
    const headers = {}
    if (userStore.token) headers.Authorization = `Bearer ${userStore.token}`
    const resp = await fetch(`/api/coursewares/${currentCw.value.id}/slides/${pageNo.value}`, { headers })
    if (!resp.ok) throw new Error('HTTP ' + resp.status)
    const blob = await resp.blob()
    objectUrl = URL.createObjectURL(blob)
    slideUrl.value = objectUrl
  } catch (e) {
    ElMessage.error('加载页图失败：' + e.message)
  } finally {
    imgLoading.value = false
  }
}

watch(pageNo, () => { loadSlide() })

onMounted(loadCourses)
onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
  revokeSlide()
})
</script>

<style scoped>
.course-page {
  min-height: 100vh;
  padding: 28px 36px 60px;
  background: var(--sto-bg);
  box-sizing: border-box;
}
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}
.header-text h1 {
  margin: 0 0 6px;
  font-family: var(--sto-font-display);
  color: var(--sto-text-dark);
  font-size: 26px;
}
.sub {
  margin: 0;
  color: var(--sto-text-muted);
  font-size: 13px;
  line-height: 1.7;
}
.sub code {
  background: rgba(0, 0, 0, 0.06);
  padding: 1px 6px;
  border-radius: 4px;
  font-family: var(--sto-font);
}
.hint {
  color: #e6a23c;
}
.actions { display: flex; gap: 10px; }
.course-card { border-radius: 12px; }
.course-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.course-name {
  font-weight: 600;
  font-size: 16px;
  color: var(--sto-text-dark);
}
.course-desc {
  color: var(--sto-text-muted);
  font-size: 13px;
}
.viewer-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}
.page-info {
  font-weight: 600;
  color: var(--sto-text-dark);
}
.fail-msg {
  margin-left: 16px;
  color: #f56c6c;
  font-size: 13px;
}
.slide-wrap {
  min-height: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  border-radius: 8px;
  padding: 16px;
}
.slide-img {
  max-width: 100%;
  max-height: 70vh;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.12);
  border-radius: 6px;
}
</style>
