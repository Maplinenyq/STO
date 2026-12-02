import { createRouter, createWebHistory } from 'vue-router'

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
    meta: { title: '课程 · STO' }
  },
  {
    path: '/classroom/:id',
    name: 'classroom',
    component: () => import('@/views/Classroom.vue'),
    meta: { title: '课堂 · STO' }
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

router.afterEach((to) => {
  document.title = to.meta.title || 'STO · AI 数字虚拟教师在线教学平台'
})

export default router
