import { reactive } from 'vue'
import { getToken } from '../api/request'

/**
 * 实时预警通道
 *
 * - 登录后用 JWT 建立 WebSocket 连接（/ws/alerts?token=xxx）
 * - 断线自动重连，间隔从 3 秒逐步退避到 15 秒
 * - 客户端每 25 秒发一次 PING，服务端回 PONG，用于尽早发现“假连接”
 * - 收到的预警存进 realtimeState.alerts，供监控页和顶部提示共用
 */
export const realtimeState = reactive({
  status: 'idle', // idle 未连接 / connecting 连接中 / online 已连接 / offline 断开
  online: 0,
  alerts: [],
  unread: 0
})

const MAX_ALERTS = 60
const listeners = new Set()

let socket = null
let heartbeatTimer = null
let retryTimer = null
let retryDelay = 3000
let manualClosed = false

export function onAlert(handler) {
  listeners.add(handler)
  return () => listeners.delete(handler)
}

export function connectRealtime() {
  const token = getToken()
  if (!token || socket) {
    return
  }
  manualClosed = false
  realtimeState.status = 'connecting'

  const scheme = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const url = `${scheme}//${location.host}/ws/alerts?token=${encodeURIComponent(token)}`

  try {
    socket = new WebSocket(url)
  } catch (e) {
    realtimeState.status = 'offline'
    scheduleReconnect()
    return
  }

  socket.onopen = () => {
    realtimeState.status = 'online'
    retryDelay = 3000
    startHeartbeat()
  }

  socket.onmessage = (event) => {
    let payload = null
    try {
      payload = JSON.parse(event.data)
    } catch (e) {
      return
    }
    if (payload.type === 'WELCOME') {
      realtimeState.online = payload.online || 0
      return
    }
    if (payload.type === 'ALERT' && payload.data) {
      pushAlert(payload.data)
    }
  }

  socket.onerror = () => {
    // 出错后浏览器会继续走 onclose，这里不重复处理
  }

  socket.onclose = () => {
    clearHeartbeat()
    socket = null
    if (manualClosed) {
      realtimeState.status = 'idle'
      return
    }
    realtimeState.status = 'offline'
    scheduleReconnect()
  }
}

export function disconnectRealtime() {
  manualClosed = true
  clearHeartbeat()
  clearTimeout(retryTimer)
  retryTimer = null
  if (socket) {
    socket.close()
    socket = null
  }
  realtimeState.status = 'idle'
  realtimeState.online = 0
  realtimeState.alerts = []
  realtimeState.unread = 0
}

export function markAlertsRead() {
  realtimeState.unread = 0
}

function pushAlert(alert) {
  realtimeState.alerts.unshift({
    ...alert,
    key: `${alert.taskId || 0}-${alert.time || ''}-${Math.random().toString(36).slice(2, 7)}`
  })
  if (realtimeState.alerts.length > MAX_ALERTS) {
    realtimeState.alerts.length = MAX_ALERTS
  }
  realtimeState.unread += 1
  listeners.forEach((handler) => {
    try {
      handler(alert)
    } catch (e) {
      // 单个订阅者出错不影响其他订阅者
    }
  })
}

function startHeartbeat() {
  clearHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (socket && socket.readyState === WebSocket.OPEN) {
      socket.send('PING')
    }
  }, 25000)
}

function clearHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

function scheduleReconnect() {
  if (manualClosed || retryTimer) {
    return
  }
  retryTimer = setTimeout(() => {
    retryTimer = null
    connectRealtime()
  }, retryDelay)
  retryDelay = Math.min(retryDelay * 2, 15000)
}
