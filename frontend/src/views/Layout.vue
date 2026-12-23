<template>
  <div class="app">
    <header class="appbar">
      <div class="bar-top">
        <div class="brand">
          <div class="brand-mark">AD</div>
          <div class="brand-title">辅助驾驶感知平台</div>
          <span class="brand-sub">电动车 · 目标感知与碰撞预警</span>
        </div>
        <span class="bar-sep"></span>
        <div class="crumb">{{ currentTitle }}</div>
        <div class="user">
          <div class="service" :title="service.online ? (service.model + ' · ' + service.device) : '请启动 detect-service'">
            <span class="dot" :class="service.online ? 'dot-on' : 'dot-off'"></span>
            <span>{{ service.online ? '检测服务在线' : '检测服务离线' }}</span>
          </div>
          <template v-if="user?.role === 'ADMIN'">
            <span class="user-name">{{ user?.realName || user?.username }}</span>
            <span class="tag tag-primary">管理员</span>
          </template>
          <span v-else class="tag tag-gray">普通用户</span>
          <button class="btn btn-ghost btn-sm" @click="logout">退出登录</button>
        </div>
      </div>

      <nav class="nav">
        <router-link v-for="item in menus" :key="item.name" :to="{ name: item.name }" class="nav-item"
                     active-class="active">
          <span class="nav-icon" v-html="item.icon"></span>
          <span>{{ item.label }}</span>
          <span v-if="item.name === 'monitor' && realtimeState.unread" class="nav-dot">{{ realtimeState.unread > 99 ? '99+' : realtimeState.unread }}</span>
        </router-link>
      </nav>
    </header>

    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { detectionApi } from '../api'
import { clearToken, getUser } from '../api/request'
import { toast, toastSuccess } from '../utils/toast'
import { connectRealtime, disconnectRealtime, markAlertsRead, onAlert, realtimeState } from '../utils/realtime'

const route = useRoute()
const router = useRouter()
const user = getUser()

const service = reactive({ online: false, model: '', device: '' })

const icon = {
  dashboard: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></svg>',
  detect: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 15l4-4 3 3 3-4 5 5"/><circle cx="9" cy="9.5" r="1.2"/></svg>',
  warnings: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M12 4l9 16H3L12 4z"/><path d="M12 10v4"/><circle cx="12" cy="17" r="0.8" fill="currentColor" stroke="none"/></svg>',
  vehicles: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M4 16v-4l2-4h12l2 4v4"/><path d="M4 16h16"/><circle cx="7.5" cy="17.5" r="1.6"/><circle cx="16.5" cy="17.5" r="1.6"/></svg>',
  devices: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><rect x="3" y="6" width="13" height="10" rx="1.5"/><path d="M16 10.5l5-2.5v8l-5-2.5"/><path d="M7 20h6"/></svg>',
  monitor: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M2 12h4l2.5-6 3 12 2.5-6H22"/></svg>',
  stats: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M4 20V10"/><path d="M10 20V4"/><path d="M16 20v-7"/><path d="M22 20H2"/></svg>',
  profile: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><circle cx="12" cy="8.4" r="3.6"/><path d="M4.5 19.5c.9-3.4 3.9-5.2 7.5-5.2s6.6 1.8 7.5 5.2"/></svg>',
  users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><circle cx="9" cy="8" r="3.2"/><path d="M3.5 19c.6-3 2.9-4.6 5.5-4.6s4.9 1.6 5.5 4.6"/><path d="M16 5.5a3 3 0 010 5.6"/><path d="M17.5 14.6c2 .6 3.2 2 3.6 4.4"/></svg>'
}

const menus = computed(() => {
  const list = [
    { name: 'dashboard', label: '工作台', icon: icon.dashboard },
    { name: 'monitor', label: '实时监控', icon: icon.monitor },
    { name: 'detect', label: '检测中心', icon: icon.detect },
    { name: 'warnings', label: '预警管理', icon: icon.warnings },
    { name: 'devices', label: '设备管理', icon: icon.devices },
    { name: 'stats', label: '统计报表', icon: icon.stats }
  ]
  // 「我的」只属于普通用户：管理员在用户管理里改别人的密码，不需要个人中心
  if (user?.role !== 'ADMIN') {
    list.push({ name: 'profile', label: '我的', icon: icon.profile })
  }
  // 车辆档案与用户管理属于管理员功能，普通用户不显示入口
  if (user?.role === 'ADMIN') {
    list.splice(4, 0, { name: 'vehicles', label: '车辆档案', icon: icon.vehicles })
    list.push({ name: 'users', label: '用户管理', icon: icon.users })
  }
  return list
})

const currentTitle = computed(() => route.meta.title || '')

async function loadService() {
  try {
    const data = await detectionApi.health()
    service.online = !!data.available
    service.model = data.model || ''
    service.device = data.device || ''
  } catch (e) {
    service.online = false
  }
}

let timer = null
let unsubscribeAlert = null

const levelText = { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }

onMounted(() => {
  loadService()
  timer = setInterval(loadService, 30000)

  // 建立实时预警通道，连接状态与预警都会在页面顶部提示
  connectRealtime()
  unsubscribeAlert = onAlert((alert) => {
    if (route.name === 'monitor') {
      markAlertsRead()
    }
    toast(`【${levelText[alert.level] || '预警'}】${alert.title}　${alert.detail || ''}`, 'alert')
  })
})

onBeforeUnmount(() => {
  timer && clearInterval(timer)
  unsubscribeAlert && unsubscribeAlert()
  disconnectRealtime()
})

function logout() {
  disconnectRealtime()
  clearToken()
  toastSuccess('已退出登录')
  router.push({ name: 'login' })
}
</script>

<style scoped>
.app {
  min-height: 100vh;
  background: var(--bg);
}

/* 顶部导航条：品牌 + 页面标题 + 服务状态与账号，菜单横排在第二行 */
.appbar {
  position: sticky;
  top: 0;
  z-index: 30;
  background: #fff;
  border-bottom: 1px solid var(--border);
}
.bar-top {
  height: 58px;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 0 24px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 9px;
  flex: none;
}
.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 6px;
  background: var(--primary);
  color: #fff;
  font-size: 12.5px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  letter-spacing: 0.5px;
}
.brand-title {
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
}
.brand-sub {
  font-size: 11.5px;
  color: var(--text-3);
  white-space: nowrap;
  padding-left: 9px;
  border-left: 1px solid var(--border);
}
.bar-sep {
  width: 1px;
  height: 22px;
  background: var(--border);
  flex: none;
}
.crumb {
  font-size: 19px;
  font-weight: 600;
  letter-spacing: 0.3px;
  color: var(--text);
  margin-right: auto;
  white-space: nowrap;
}
.user {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: none;
}
.user-name {
  font-size: 13px;
}
.service {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-3);
  cursor: default;
}
.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex: 0 0 7px;
}
.dot-on {
  background: var(--ok);
}
.dot-off {
  background: var(--high);
}

.nav {
  height: 48px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 20px;
  border-top: 1px solid #f1f3f5;
  overflow-x: auto;
}
.nav::-webkit-scrollbar {
  height: 0;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 15px;
  border-radius: 6px;
  color: var(--text-2);
  font-size: 13px;
  white-space: nowrap;
  flex: none;
}
.nav-item:hover {
  background: #f4f6f7;
  color: var(--text);
}
.nav-item.active {
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-weight: 600;
}
.nav-icon {
  width: 16px;
  height: 16px;
  display: inline-flex;
  flex: none;
}
.nav-icon :deep(svg) {
  width: 100%;
  height: 100%;
}
.nav-dot {
  margin-left: 2px;
  min-width: 17px;
  height: 17px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--high);
  color: #fff;
  font-size: 11px;
  line-height: 17px;
  text-align: center;
}

.content {
  min-height: calc(100vh - 105px);
}

@media (max-width: 1180px) {
  .brand-sub {
    display: none;
  }
}
@media (max-width: 820px) {
  .bar-top {
    padding: 0 14px;
    gap: 10px;
  }
  .brand-title {
    display: none;
  }
  .crumb {
    font-size: 16px;
  }
  .service span:last-child {
    display: none;
  }
}
</style>
