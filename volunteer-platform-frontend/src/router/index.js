import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/auth'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { public: true, title: '注册' },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { public: true, title: '首页' },
      },
      {
        path: 'activities',
        name: 'ActivityList',
        component: () => import('@/views/ActivityList.vue'),
        meta: { public: true, title: '志愿活动' },
      },
      {
        path: 'activities/:id',
        name: 'ActivityDetail',
        component: () => import('@/views/ActivityDetail.vue'),
        meta: { public: true, title: '活动详情' },
      },
      {
        path: 'map',
        name: 'MapPage',
        component: () => import('@/views/MapPage.vue'),
        meta: { roles: ['student'], title: '活动地图' },
      },
      {
        path: 'student/attendance',
        name: 'AttendanceCheck',
        component: () => import('@/views/AttendanceCheck.vue'),
        meta: { roles: ['student'], title: '签到签退系统' },
      },
      {
        path: 'student/center',
        name: 'StudentCenter',
        component: () => import('@/views/StudentCenter.vue'),
        meta: { roles: ['student'], title: '个人中心' },
      },
      {
        path: 'organizer',
        name: 'OrganizerHome',
        component: () => import('@/views/OrganizerHome.vue'),
        meta: { roles: ['organizer', 'admin'], title: '负责人工作台' },
      },
      {
        path: 'organizer/publish',
        name: 'ActivityPublish',
        component: () => import('@/views/ActivityPublish.vue'),
        meta: { roles: ['organizer', 'admin'], title: '发布活动' },
      },
      {
        path: 'organizer/signup-manage',
        name: 'SignupManage',
        component: () => import('@/views/SignupManage.vue'),
        meta: { roles: ['organizer', 'admin'], title: '报名管理' },
      },
      {
        path: 'organizer/attendance',
        name: 'AttendanceManage',
        component: () => import('@/views/AttendanceManage.vue'),
        meta: { roles: ['organizer', 'admin'], title: '签到与时长' },
      },
      {
        path: 'admin',
        name: 'AdminDashboard',
        component: () => import('@/views/AdminDashboard.vue'),
        meta: { roles: ['admin'], title: '管理后台' },
      },

    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} · 高校志愿者服务平台` : '高校志愿者服务平台'

  if (to.meta.public) {
    next()
    return
  }

  const token = getToken()
  if (!token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }

  const userStore = useUserStore()
  const role = userStore.role
  const needRoles = to.meta.roles
  if (Array.isArray(needRoles) && needRoles.length) {
    if (!needRoles.includes(role)) {
      next({ path: '/' })
      return
    }
  }

  next()
})

export default router
