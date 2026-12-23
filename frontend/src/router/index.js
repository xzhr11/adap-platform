import { createRouter, createWebHistory } from 'vue-router'
import { getToken, getUser } from '../api/request'

const routes = [
  {
    // 对外首页：未登录时唯一可见的页面，右上角提供登录入口
    path: '/home',
    name: 'home',
    component: () => import('../views/Home.vue'),
    meta: { public: true, title: '首页' }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '工作台' } },
      { path: 'monitor', name: 'monitor', component: () => import('../views/Monitor.vue'), meta: { title: '实时监控' } },
      { path: 'detect', name: 'detect', component: () => import('../views/Detect.vue'), meta: { title: '检测中心' } },
      { path: 'tasks/:id', name: 'taskDetail', component: () => import('../views/TaskDetail.vue'), meta: { title: '检测详情' } },
      { path: 'warnings', name: 'warnings', component: () => import('../views/Warnings.vue'), meta: { title: '预警管理' } },
      { path: 'vehicles', name: 'vehicles', component: () => import('../views/Vehicles.vue'), meta: { title: '车辆档案', admin: true } },
      { path: 'devices', name: 'devices', component: () => import('../views/Devices.vue'), meta: { title: '设备管理' } },
      { path: 'stats', name: 'stats', component: () => import('../views/Stats.vue'), meta: { title: '统计报表' } },
      { path: 'users', name: 'users', component: () => import('../views/Users.vue'), meta: { title: '用户管理', admin: true } },
      { path: 'profile', name: 'profile', component: () => import('../views/Profile.vue'), meta: { title: '我的', userOnly: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = getToken()
  // 已登录时不再停留在首页与登录页，直接进入系统
  if (to.meta.public && token && (to.name === 'home' || to.name === 'login')) {
    return { name: 'dashboard' }
  }
  if (to.meta.public) {
    return true
  }
  // 未登录：先回到首页，从首页右上角登录，避免直接落到登录表单
  if (!token) {
    return { name: 'home' }
  }
  const user = getUser()
  if (to.meta.admin && user && user.role !== 'ADMIN') {
    return { name: 'dashboard' }
  }
  // 「我的」是普通用户的自助页面（改密码、本人设备），管理员不需要，直接回工作台
  if (to.meta.userOnly && user && user.role === 'ADMIN') {
    return { name: 'dashboard' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title
    ? `${to.meta.title} · 电动车辅助驾驶感知与预警平台`
    : '电动车辅助驾驶感知与预警平台'
})

export default router
