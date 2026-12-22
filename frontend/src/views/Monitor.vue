<template>
  <div class="page monitor-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">实时监控</h2>
        <p class="page-desc">每次检测完成后，预警通过 WebSocket 实时推送到本页与页面顶部提示，断线自动重连</p>
      </div>
      <div class="head-tools">
        <span class="conn" :class="'conn-' + realtimeState.status">
          <i class="conn-dot"></i>实时通道{{ statusText }}
        </span>
        <button class="btn btn-ghost btn-sm" @click="toggleFull">{{ fullscreen ? '退出全屏' : '全屏' }}</button>
      </div>
    </div>

    <div class="stat-row">
      <div class="stat-card">
        <div class="stat-label">今日检测任务</div>
        <div class="stat-value">{{ data.todayTasks }}</div>
        <div class="stat-foot">累计 {{ data.totalTasks }} 次</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">今日预警</div>
        <div class="stat-value stat-warn">{{ data.todayWarnings }}</div>
        <div class="stat-foot">由风险规则自动生成</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">待处理预警</div>
        <div class="stat-value">{{ data.unhandledWarnings }}</div>
        <div class="stat-foot">
          <router-link class="link" to="/warnings">前往处置</router-link>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-label">在线监控端</div>
        <div class="stat-value">{{ realtimeState.online }}</div>
        <div class="stat-foot">{{ realtimeState.status === 'online' ? '通道已连接' : '通道未连接' }}</div>
      </div>
    </div>

    <div class="monitor-grid">
      <div class="card feed-card">
        <div class="card-head">
          <div class="card-title">
            实时预警流
            <span class="card-sub">收到 {{ realtimeState.alerts.length }} 条</span>
          </div>
          <div class="feed-tools">
            <span v-if="freshCount" class="fresh">新增 {{ freshCount }}</span>
            <button class="btn btn-ghost btn-sm" :disabled="!realtimeState.alerts.length" @click="clearFeed">清空</button>
          </div>
        </div>

        <ul v-if="realtimeState.alerts.length" class="feed">
          <li v-for="item in realtimeState.alerts" :key="item.key"
              class="feed-item" :class="'lvl-' + (item.level || 'low').toLowerCase()"
              @click="openTask(item.taskId)">
            <div class="feed-time">{{ item.time }}</div>
            <div class="feed-body">
              <div class="feed-head">
                <LevelTag :level="item.level" />
                <span class="feed-title">{{ item.title }}</span>
                <span v-if="item.fromHistory" class="history-flag">历史</span>
              </div>
              <div class="feed-detail">{{ item.detail }}</div>
              <div class="feed-meta">
                <span v-if="item.plateNo">{{ item.plateNo }}</span>
                <span v-if="item.distanceM">距离 {{ item.distanceM }} m</span>
                <span>任务 #{{ item.taskId }}</span>
                <span class="go">查看检测画面 →</span>
              </div>
            </div>
          </li>
        </ul>

        <div v-else class="empty">
          <div class="empty-title">暂无预警</div>
          <div>到检测中心上传一张道路图片，这里的预警流会实时更新</div>
        </div>
      </div>

      <div class="side-col">
        <div class="card">
          <div class="card-head">
            <div class="card-title">预警等级分布</div>
            <span class="card-sub">全部记录</span>
          </div>
          <div class="card-body">
            <Chart v-if="data.levelDist.length" :option="levelOption" :height="196" />
            <div v-else class="empty empty-sm">
              <div>暂无数据</div>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head">
            <div class="card-title">最近检测任务</div>
            <router-link class="link" :to="{ name: 'detect' }">去检测</router-link>
          </div>
          <ul v-if="data.recentTasks.length" class="task-list">
            <li v-for="task in data.recentTasks.slice(0, 4)" :key="task.id" @click="openTask(task.id)">
              <img :src="'/uploads/' + task.imagePath" :alt="task.sourceName" />
              <div class="task-main">
                <div class="task-name">{{ task.sourceName }}</div>
                <div class="task-meta">
                  <span>{{ task.plateNo || '未关联车辆' }}</span>
                  <span>{{ task.objectCount }} 目标</span>
                  <span>{{ task.costMs }} ms</span>
                </div>
              </div>
              <LevelTag :level="task.riskLevel" />
            </li>
          </ul>
          <div v-else class="empty empty-sm">
            <div>还没有检测记录</div>
          </div>
        </div>

        <div class="channel-note">
          <div class="note-title">通道说明</div>
          <p>连接地址 <code>/ws/alerts</code>，握手时携带登录令牌；管理员接收全部预警，操作员只接收自己任务产生的预警。客户端每 25 秒发送一次心跳，服务端无响应时按 3 秒起步自动重连。</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Chart from '../components/Chart.vue'
import LevelTag from '../components/LevelTag.vue'
import { statApi, warningApi } from '../api'
import { markAlertsRead, onAlert, realtimeState } from '../utils/realtime'

const router = useRouter()

const data = reactive({
  todayTasks: 0,
  todayWarnings: 0,
  unhandledWarnings: 0,
  totalTasks: 0,
  trend: [],
  levelDist: [],
  recentTasks: []
})

const freshCount = ref(0)
const fullscreen = ref(false)
let refreshTimer = null
let unsubscribe = null

const statusText = computed(() => ({
  online: '已连接',
  connecting: '连接中',
  offline: '已断开，正在重连',
  idle: '未连接'
}[realtimeState.status] || '未连接'))

const levelOption = computed(() => {
  const colorMap = { HIGH: '#b23b3b', MEDIUM: '#a8701c', LOW: '#3a6ea5' }
  const nameMap = { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）' },
    legend: {
      bottom: 0,
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: '#5b6672', fontSize: 12 }
    },
    series: [{
      type: 'pie',
      radius: ['52%', '72%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      label: { show: false },
      data: data.levelDist.map((item) => ({
        name: nameMap[item.name] || item.name,
        value: item.value,
        itemStyle: { color: colorMap[item.name] || '#8a949e' }
      }))
    }]
  }
})

async function load() {
  try {
    const res = await statApi.dashboard()
    Object.assign(data, {
      todayTasks: res.todayTasks,
      todayWarnings: res.todayWarnings,
      unhandledWarnings: res.unhandledWarnings,
      totalTasks: res.totalTasks,
      trend: res.trend || [],
      levelDist: res.levelDist || [],
      recentTasks: res.recentTasks || []
    })
  } catch (e) {
    // 顶部已有统一错误提示，这里保持页面可用
  }
}

async function loadHistory() {
  if (realtimeState.alerts.length) {
    return
  }
  try {
    const res = await warningApi.page({ page: 1, size: 10 })
    const list = (res.list || []).map((item) => ({
      level: item.level,
      title: item.title,
      detail: item.detail,
      objectLabel: item.objectLabel,
      distanceM: item.distanceM,
      plateNo: item.plateNo,
      taskId: item.taskId,
      time: (item.createTime || '').slice(11, 19),
      fromHistory: true,
      key: `h-${item.id}`
    }))
    realtimeState.alerts.push(...list)
  } catch (e) {
    // 历史数据加载失败不影响实时通道
  }
}

function scheduleRefresh() {
  if (refreshTimer) {
    return
  }
  refreshTimer = setTimeout(() => {
    refreshTimer = null
    load()
  }, 3000)
}

function clearFeed() {
  realtimeState.alerts.length = 0
  freshCount.value = 0
}

function openTask(taskId) {
  if (taskId) {
    router.push({ name: 'taskDetail', params: { id: taskId } })
  }
}

async function toggleFull() {
  try {
    if (!document.fullscreenElement) {
      await document.documentElement.requestFullscreen()
      fullscreen.value = true
    } else {
      await document.exitFullscreen()
      fullscreen.value = false
    }
  } catch (e) {
    fullscreen.value = false
  }
}

onMounted(() => {
  markAlertsRead()
  load()
  loadHistory()
  unsubscribe = onAlert(() => {
    freshCount.value += 1
    scheduleRefresh()
  })
  markAlertsRead()
})

onBeforeUnmount(() => {
  unsubscribe && unsubscribe()
  clearTimeout(refreshTimer)
})
</script>

<style scoped>
.head-tools { display: flex; align-items: center; gap: 10px; }

.conn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  font-size: 12px;
  border: 1px solid var(--border);
  border-radius: 999px;
  color: var(--text-2);
  background: #fff;
}
.conn-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--text-3); }
.conn-online { color: var(--ok); border-color: #cfe6da; background: var(--ok-soft); }
.conn-online .conn-dot { background: var(--ok); }
.conn-connecting { color: var(--medium); border-color: #efe0c2; background: var(--medium-soft); }
.conn-connecting .conn-dot { background: var(--medium); }
.conn-offline { color: var(--high); border-color: #f0d7d7; background: var(--high-soft); }
.conn-offline .conn-dot { background: var(--high); }

.stat-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}
.stat-card {
  padding: 14px 16px;
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}
.stat-label { font-size: 12px; color: var(--text-2); }
.stat-value { margin-top: 4px; font-size: 26px; font-weight: 600; letter-spacing: 0.5px; }
.stat-warn { color: var(--high); }
.stat-foot { margin-top: 2px; font-size: 12px; color: var(--text-3); }

.monitor-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(0, 1fr);
  gap: 12px;
  align-items: start;
}

.feed-card .card-head { align-items: center; }
.feed-tools { display: flex; align-items: center; gap: 8px; }
.fresh {
  font-size: 12px;
  color: var(--medium);
  background: var(--medium-soft);
  border-radius: 999px;
  padding: 2px 8px;
}

.feed {
  list-style: none;
  margin: 0;
  padding: 4px 0 8px;
  max-height: 560px;
  overflow: auto;
}
.feed-item {
  display: flex;
  gap: 12px;
  padding: 10px 16px 10px 14px;
  border-left: 3px solid transparent;
  border-bottom: 1px solid #f0f2f4;
  cursor: pointer;
}
.feed-item:hover { background: #fafbfb; }
.lvl-high { border-left-color: var(--high); }
.lvl-medium { border-left-color: var(--medium); }
.lvl-low { border-left-color: var(--low); }
.feed-time {
  width: 62px;
  flex: none;
  font-family: var(--mono);
  font-size: 12px;
  color: var(--text-3);
  padding-top: 2px;
}
.feed-body { min-width: 0; flex: 1; }
.feed-head { display: flex; align-items: center; gap: 8px; }
.feed-title { font-weight: 600; color: var(--text); }
.history-flag {
  font-size: 11px;
  color: var(--text-3);
  border: 1px solid var(--border);
  border-radius: 3px;
  padding: 0 4px;
}
.feed-detail {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.feed-meta {
  display: flex;
  gap: 12px;
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-3);
}
.feed-meta .go { color: var(--primary); margin-left: auto; }

.side-col { display: flex; flex-direction: column; gap: 12px; }
.task-list { list-style: none; margin: 0; padding: 0; }
.task-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 16px;
  border-bottom: 1px solid #f0f2f4;
  cursor: pointer;
}
.task-list li:last-child { border-bottom: none; }
.task-list li:hover { background: #fafbfb; }
.task-list img {
  width: 52px;
  height: 34px;
  object-fit: cover;
  border-radius: 3px;
  border: 1px solid var(--border);
  flex: none;
}
.task-main { min-width: 0; flex: 1; }
.task-name {
  font-size: 13px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.task-meta { display: flex; gap: 10px; font-size: 12px; color: var(--text-3); }

.channel-note {
  padding: 12px 16px;
  border: 1px dashed var(--border-strong);
  border-radius: var(--radius);
  background: #fbfcfc;
}
.note-title { font-size: 12px; font-weight: 600; color: var(--text-2); margin-bottom: 4px; }
.channel-note p { margin: 0; font-size: 12px; line-height: 1.7; color: var(--text-3); }
.channel-note code {
  font-family: var(--mono);
  font-size: 11px;
  color: var(--primary);
  background: var(--primary-soft);
  padding: 1px 4px;
  border-radius: 3px;
}

.empty-sm { padding: 28px 0; }

@media (max-width: 1200px) {
  .stat-row { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .monitor-grid { grid-template-columns: minmax(0, 1fr); }
}
</style>
