import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/Home.vue'),
    meta: { title: 'STO · AI 数字虚拟教师在线教学平台' }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录 · STO' }
  },
  {
    path: '/courses',
    name: 'course-list',
    component: () => import('@/views/CourseList.vue'),
    meta: { title: '课程 · STO', requiresAuth: true }
  },
  {
    path: '/teachers',
    name: 'teacher-list',
    component: () => import('@/views/TeacherList.vue'),
    meta: { title: '教师 · STO', requiresAuth: true }
  },
  {
    path: '/classroom/:id',
    name: 'classroom',
    component: () => import('@/views/Classroom.vue'),
    meta: { title: '课堂 · STO', requiresAuth: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在 · STO' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  // 已登录时不再停留在登录页
  if (to.name === 'login' && userStore.isLoggedIn) {
    return { name: 'home' }
  }
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title || 'STO · AI 数字虚拟教师在线教学平台'
})

export default router

