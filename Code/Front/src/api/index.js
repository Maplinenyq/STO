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

// 问答：普通 REST 兜底；流式回答由课堂页使用 EventSource(SSE) 处理
export const sendQuestion = (data) => request.post('/qa/messages', data)
export const getChatHistory = (courseId) => request.get(`/qa/messages`, { params: { courseId } })

// 学情统计
export const getLearningStats = (params) => request.get('/stats', { params })
