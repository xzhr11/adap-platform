import { createRouter, createWebHistory } from 'vue-router'
import { getToken, getUser } from '../api/request'

const routes = [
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
      { path: 'users', name: 'users', component: () => import('../views/Users.vue'), meta: { title: '用户管理', admin: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) {
    return true
  }
  if (!getToken()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  const user = getUser()
  if (to.meta.admin && user && user.role !== 'ADMIN') {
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
