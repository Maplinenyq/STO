import request from './request'

// 认证
export const login = (data) => request.post('/auth/login', data)
export const getUserInfo = () => request.get('/auth/me')

// 课程 / 班级
export const getCourseList = (params) => request.get('/courses', { params })
export const getCourseDetail = (id) => request.get(`/courses/${id}`)

// 课件：上传与解析状态（异步任务，解析状态回写查询）
export const uploadCourseware = (data) => request.post('/coursewares', data)
export const getCoursewareStatus = (id) => request.get(`/coursewares/${id}/status`)

// 课件：从 Class 目录批量导入、列表、详情（用于轮询解析状态）
export const importCoursewares = (courseId) =>
  request.post('/coursewares/import', null, { params: courseId ? { courseId } : {} })
export const listCoursewares = (courseId) => request.get('/coursewares', { params: { courseId } })
export const getCourseware = (id) => request.get(`/coursewares/${id}`)

// 问答：普通 REST 兜底；流式回答由课堂页使用 EventSource(SSE) 处理
export const sendQuestion = (data) => request.post('/qa/messages', data)
export const getChatHistory = (courseId) => request.get(`/qa/messages`, { params: { courseId } })

// 学情统计
export const getLearningStats = (params) => request.get('/stats', { params })
