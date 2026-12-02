import { defineStore } from 'pinia'
import { ref } from 'vue'

// 课堂状态：当前课程、课件页码、对话列表、SSE 连接状态（开题报告：Pinia 统一管理）
export const useClassroomStore = defineStore('classroom', () => {
  const currentCourse = ref(null)
  const coursewarePage = ref(1)
  const messages = ref([])
  const sseConnected = ref(false)

  function setCourse(course) {
    currentCourse.value = course
  }

  function setPage(page) {
    coursewarePage.value = page
  }

  function setSseStatus(status) {
    sseConnected.value = status
  }

  function pushMessage(message) {
    messages.value.push(message)
  }

  function clearMessages() {
    messages.value = []
  }

  return {
    currentCourse,
    coursewarePage,
    messages,
    sseConnected,
    setCourse,
    setPage,
    setSseStatus,
    pushMessage,
    clearMessages
  }
})
