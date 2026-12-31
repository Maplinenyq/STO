import request from './request'

// 认证
export const login = (data) => request.post('/auth/login', data)
export const sendSmsCode = (data) => request.post('/auth/sms-code', data)
export const register = (data) => request.post('/auth/register', data)
export const resetPassword = (data) => request.post('/auth/reset-password', data)
export const getUserInfo = () => request.get('/auth/me')
export const updateProfile = (data) => request.put('/auth/profile', data)
// 阿优悬浮助手：平台使用答疑
export const helpChat = (data) => request.post('/chat/help', data)

// 语音识别：上传录制的音频（multipart，字段名 file），返回识别文本
export const transcribeSpeech = (formData) => request.post('/speech/transcribe', formData)

// 课程 / 班级
export const getCourseList = (params) => request.get('/courses', { params })
export const getCourseDetail = (id) => request.get(`/courses/${id}`)

// 课件：从本地电脑上传（multipart），可选放入指定文件夹
export const uploadCourseware = (formData, params) =>
  request.post('/coursewares', formData, { params })
export const getCoursewareStatus = (id) => request.get(`/coursewares/${id}/status`)

// 课件：从 Class 目录批量导入、列表、详情（用于轮询解析状态）
export const importCoursewares = (courseId, folderId) =>
  request.post('/coursewares/import', null, {
    params: { courseId, ...(folderId ? { folderId } : {}) }
  })
export const listCoursewares = (courseId, folderId) =>
  request.get('/coursewares', { params: { courseId, ...(folderId ? { folderId } : {}) } })
export const getCourseware = (id) => request.get(`/coursewares/${id}`)
// 课件预览状态：是否已解析完成，以及可恢复的所属课堂会话
export const getCoursewarePrepStatus = (id) => request.get(`/coursewares/${id}/prep-status`)
// 课堂流程编排（聚光 / 讲稿节点）
export const getLectureFlow = (id) => request.get(`/coursewares/${id}/lecture`)
// 学生确认「开始解析课件」后构建课堂流程
export const prepareLectureFlow = (id) => request.post(`/coursewares/${id}/lecture/prepare`)
// AI 生成课件：后端同步生成 pptx，页图由解析管线异步渲染，需要较长超时
export const generateCourseware = (data) =>
  request.post('/coursewares/generate', data, { timeout: 180000 })
// 打开预览弹窗时上报一次浏览，返回最新浏览次数
export const recordCoursewareView = (id) => request.post(`/coursewares/${id}/view`)
export const listFavoriteCoursewares = (folderId) =>
  request.get('/coursewares/favorites', { params: folderId ? { folderId } : {} })
export const favoriteCourseware = (id) => request.post(`/coursewares/${id}/favorite`)
export const unfavoriteCourseware = (id) => request.delete(`/coursewares/${id}/favorite`)
export const moveFavoriteCourseware = (id, folderId) =>
  request.put(`/coursewares/${id}/favorite/folder`, { folderId })
export const renameCourseware = (id, name) => request.put(`/coursewares/${id}/rename`, { name })
export const pinCourseware = (id, pinned) => request.put(`/coursewares/${id}/pin`, { pinned })
export const moveCourseware = (id, folderId) => request.put(`/coursewares/${id}/move`, { folderId })
export const deleteCourseware = (id) => request.delete(`/coursewares/${id}`)

// 课件搜索：Elasticsearch 全文检索（跨文件夹，按课程范围）
export const searchCoursewares = (params) => request.get('/coursewares/search', { params })
export const recommendCoursewares = (size = 6) =>
  request.get('/coursewares/recommend', { params: { size } })

// 课件文件夹：按层级列出、新建
export const listFolders = (courseId, parentId) =>
  request.get('/coursewares/folders', { params: { courseId, ...(parentId ? { parentId } : {}) } })
export const listAllFolders = (courseId) =>
  request.get('/coursewares/folders/all', { params: { courseId } })
export const createFolder = (data) => request.post('/coursewares/folders', data)
export const updateFolder = (id, data) => request.put(`/coursewares/folders/${id}`, data)
export const deleteFolder = (id) => request.delete(`/coursewares/folders/${id}`)

// 问答：普通 REST 兜底；流式回答由课堂页使用 fetch(SSE) 处理
export const prepTitle = (data) => request.post('/chat/prep/title', data)
// 备课历史对话（Redis）：列表、详情、重命名、删除、撤回
export const listPrepConversations = () => request.get('/chat/prep/conversations')
export const getPrepConversation = (id) => request.get(`/chat/prep/conversations/${id}`)
export const renamePrepConversation = (id, title) =>
  request.put(`/chat/prep/conversations/${id}/title`, { title })
export const deletePrepConversation = (id) => request.delete(`/chat/prep/conversations/${id}`)
export const rollbackPrepConversation = (id, count = 2) =>
  request.post(`/chat/prep/conversations/${id}/rollback`, { count })
// 把课件 / 场景绑定到会话，历史对话进入时据此恢复右侧课件
export const bindPrepContext = (id, data) =>
  request.post(`/chat/prep/conversations/${id}/context`, data)
export const sendQuestion = (data) => request.post('/qa/messages', data)
export const getChatHistory = (courseId) => request.get(`/qa/messages`, { params: { courseId } })

// 学情统计
export const getLearningStats = (params) => request.get('/stats', { params })

// 教师：管理员维护教师形象，学生选择自己喜欢的教师
export const getTeacherList = (keyword) =>
  request.get('/teachers', { params: keyword ? { keyword } : {} })
export const getTeacher = (id) => request.get(`/teachers/${id}`)
export const getTeacherPreference = () => request.get('/teachers/preference')
export const setTeacherPreference = (teacherId) => request.put('/teachers/preference', { teacherId })
export const createTeacher = (data) => request.post('/teachers', data)
export const updateTeacher = (id, data) => request.put(`/teachers/${id}`, data)
export const deleteTeacher = (id) => request.delete(`/teachers/${id}`)
