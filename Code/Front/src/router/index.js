import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import i18n from '@/i18n'

const routes = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/Home.vue'),
    meta: { titleKey: 'routeTitle.home' }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { titleKey: 'routeTitle.login' }
  },
  {
    path: '/courses',
    name: 'course-list',
    component: () => import('@/views/CourseList.vue'),
    meta: { titleKey: 'routeTitle.courseList', requiresAuth: true }
  },
  {
    path: '/teachers',
    name: 'teacher-list',
    component: () => import('@/views/TeacherList.vue'),
    meta: { titleKey: 'routeTitle.teacherList', requiresAuth: true }
  },
  {
    path: '/classroom/:id',
    name: 'classroom',
    component: () => import('@/views/Classroom.vue'),
    meta: { titleKey: 'routeTitle.classroom', requiresAuth: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFound.vue'),
    meta: { titleKey: 'routeTitle.notFound' }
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
  document.title = to.meta.titleKey
    ? i18n.global.t(to.meta.titleKey)
    : i18n.global.t('routeTitle.home')
})

export default router

