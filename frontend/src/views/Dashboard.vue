<template>
  <div class="page">
    <div class="page-head">
      <div class="head-actions">
        <router-link :to="{ name: 'detect' }" class="btn btn-primary">发起图片检测</router-link>
      </div>
    </div>

    <section class="ai-hero">
      <div class="ai-hero-head">
        <span class="ai-tag">大模型 API</span>
        <h2 class="ai-hero-title">AI 智能分析</h2>
        <span class="ai-state" :class="aiOn ? 'on' : 'off'">
          <i class="dot"></i>{{ aiOn ? aiLabel + ' · 已接入' : '规则兜底（未配置模型）' }}
        </span>
      </div>
      <p class="ai-hero-sub">用一句话问出统计结论、按当前账号的数据给出跟进建议——问数的数字全部由数据库统计得出，模型只负责理解问题和组织语言。</p>
      <div class="grid grid-2">
        <div class="card">
          <div class="card-head">
            <div class="card-title">自然语言问数<span class="card-sub">{{ aiOn ? '大模型解析问题 · 数据库取数' : '关键词解析 · 规则回答' }}</span></div>
          </div>
          <div class="card-body">
            <div class="ask-row">
              <input v-model.trim="askText" class="input" maxlength="60"
                     placeholder="例如：最近 7 天高风险预警有多少条" @keyup.enter="ask" />
              <button class="btn btn-primary" :disabled="asking" @click="ask">
                {{ asking ? '查询中…' : '查询' }}
              </button>
            </div>
            <div class="ask-chips">
              <button v-for="q in askSamples" :key="q" class="chip" @click="askQuick(q)">{{ q }}</button>
            </div>
            <div v-if="answer" class="ask-answer">
              <div class="ask-text">{{ answer.answer }}</div>
              <div class="ask-basis">
                <span v-for="b in answer.basis" :key="b.name" class="basis-item">
                  {{ b.name }} <b>{{ b.value }}</b>
                </span>
              </div>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head">
            <div class="card-title">个性化建议<span class="card-sub">{{ aiOn ? aiLabel + ' 生成' : '按你的数据自动生成' }}</span></div>
          </div>
          <div class="card-body">
            <div v-if="recommend.items.length" class="rec-list">
              <div v-for="(it, i) in recommend.items" :key="i" class="rec-item">
                <span class="rec-dot"></span>
                <router-link v-if="it.route" :to="{ name: it.route }" class="rec-link">{{ it.text }}</router-link>
                <span v-else>{{ it.text }}</span>
              </div>
            </div>
            <div v-else class="empty">
              <div class="empty-title">还没有可以提示的内容</div>
              <div>完成一次检测后这里会给出跟进建议</div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="grid grid-4" style="margin-bottom: 16px">
      <div class="card kpi">
        <div class="kpi-label">今日检测任务</div>
        <div class="kpi-value">{{ loading ? '—' : data.todayTasks }}<span class="kpi-unit">次</span></div>
        <div class="kpi-foot">累计 {{ data.totalTasks }} 次检测</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">今日预警</div>
        <div class="kpi-value" :class="{ danger: data.todayWarnings > 0 }">{{ loading ? '—' : data.todayWarnings }}<span class="kpi-unit">条</span></div>
        <div class="kpi-foot">按风险规则自动生成</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">待处理预警</div>
        <div class="kpi-value">{{ loading ? '—' : data.unhandledWarnings }}<span class="kpi-unit">条</span></div>
        <div class="kpi-foot">
          <router-link :to="{ name: 'warnings', query: { handled: 0 } }">前往预警管理</router-link>
        </div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">平均推理耗时</div>
        <div class="kpi-value">{{ loading ? '—' : data.avgCostMs }}<span class="kpi-unit">ms</span></div>
        <div class="kpi-foot">YOLOv8n 单张图片</div>
      </div>
    </div>

    <div class="grid grid-2" style="margin-bottom: 16px">
      <div class="card">
        <div class="card-head">
          <div class="card-title">近 7 天预警趋势<span class="card-sub">单位：条</span></div>
        </div>
        <div class="card-body">
          <div v-if="loading" class="loading">数据加载中…</div>
          <Chart v-else-if="hasTrend" :option="trendOption" :height="238" />
          <div v-else class="empty">
            <div class="empty-title">近 7 天没有预警记录</div>
            <div>完成一次图片检测后，这里会显示每天产生的预警数量</div>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <div class="card-title">目标类别分布<span class="card-sub">全部检测记录</span></div>
        </div>
        <div class="card-body">
          <div v-if="loading" class="loading">数据加载中…</div>
          <Chart v-else-if="data.labelDist.length" :option="labelOption" :height="238" />
          <div v-else class="empty">
            <div class="empty-title">暂无检测目标</div>
            <div>检测结果中的车辆、行人等目标会在此汇总</div>
          </div>
        </div>
      </div>
    </div>

    <div class="grid grid-2">
      <div class="card">
        <div class="card-head">
          <div class="card-title">最近检测任务</div>
          <router-link :to="{ name: 'detect' }" class="link-sm">查看全部</router-link>
        </div>
        <div class="card-body tight">
          <div v-if="loading" class="loading">数据加载中…</div>
          <div v-else-if="!data.recentTasks.length" class="empty">
            <div class="empty-title">还没有检测记录</div>
            <div>在「检测中心」上传一张车载视角图片即可开始</div>
          </div>
          <table v-else class="data">
            <thead>
              <tr>
                <th>图片</th>
                <th>车辆</th>
                <th class="num">目标数</th>
                <th>风险</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="task in data.recentTasks" :key="task.id">
                <td>
                  <div class="file-cell">
                    <img v-if="task.imagePath" :src="'/uploads/' + task.imagePath" alt="" />
                    <span class="file-name">{{ task.sourceName }}</span>
                  </div>
                </td>
                <td class="nowrap">{{ task.plateNo || '未关联' }}</td>
                <td class="num">{{ task.objectCount }}</td>
                <td><LevelTag :level="task.riskLevel" /></td>
                <td class="right nowrap">
                  <router-link :to="{ name: 'taskDetail', params: { id: task.id } }" class="link-sm">详情</router-link>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <div class="card-title">待处理预警</div>
          <router-link :to="{ name: 'warnings', query: { handled: 0 } }" class="link-sm">全部处理</router-link>
        </div>
        <div class="card-body tight">
          <div v-if="loadingWarn" class="loading">数据加载中…</div>
          <div v-else-if="!warnings.length" class="empty">
            <div class="empty-title">没有待处理预警</div>
            <div>所有预警均已完成处置</div>
          </div>
          <ul v-else class="warn-list">
            <li v-for="w in warnings" :key="w.id">
              <div class="warn-main">
                <div class="warn-title">
                  <LevelTag :level="w.level" />
                  <span>{{ w.title }}</span>
                </div>
                <div class="warn-detail">{{ w.detail }}</div>
              </div>
              <div class="warn-meta">
                <span class="muted">{{ w.createTime }}</span>
                <router-link :to="{ name: 'warnings', query: { handled: 0 } }" class="link-sm">处理</router-link>
              </div>
            </li>
          </ul>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Chart from '../components/Chart.vue'
import LevelTag from '../components/LevelTag.vue'
import { aiApi, statApi, warningApi } from '../api'

const loading = ref(true)
const askText = ref('')
const asking = ref(false)
const answer = ref(null)
const recommend = reactive({ title: '', engine: '', model: '', items: [] })

// 是否真的接上了大模型：以后端返回的 engine 为准，模型名用于界面展示
const aiOn = computed(() => recommend.engine === 'llm')
const aiLabel = computed(() => {
  const m = recommend.model || (answer.value && answer.value.model) || ''
  if (/glm/i.test(m)) return '智谱 GLM-4.5-Flash'
  if (/doubao|seed/i.test(m)) return '豆包大模型'
  return m || '大模型'
})

const askSamples = [
  '最近 7 天高风险预警有多少条',
  '最近 30 天处置率多少',
  '最近 7 天哪种预警最多',
  '哪辆车预警最多'
]

async function ask() {
  const q = askText.value.trim()
  if (!q) {
    return
  }
  asking.value = true
  try {
    answer.value = await aiApi.ask(q)
  } catch (e) {
    answer.value = null
  } finally {
    asking.value = false
  }
}

function askQuick(q) {
  askText.value = q
  ask()
}

async function loadRecommend() {
  try {
    const data = await aiApi.recommend()
    recommend.title = data.title
    recommend.engine = data.engine
    recommend.model = data.model || ''
    recommend.items = data.items || []
  } catch (e) {
    recommend.items = []
  }
}
const loadingWarn = ref(true)
const warnings = ref([])

const data = reactive({
  todayTasks: 0,
  todayWarnings: 0,
  unhandledWarnings: 0,
  totalTasks: 0,
  avgCostMs: 0,
  trend: [],
  labelDist: [],
  levelDist: [],
  recentTasks: []
})

const hasTrend = computed(() => data.trend.some((item) => item.value > 0))

const axisText = { color: '#8a949e', fontSize: 11 }

const trendOption = computed(() => ({
  grid: { left: 36, right: 16, top: 16, bottom: 26 },
  tooltip: { trigger: 'axis', borderColor: '#e2e5e9', textStyle: { fontSize: 12 } },
  xAxis: {
    type: 'category',
    data: data.trend.map((i) => i.name),
    axisLine: { lineStyle: { color: '#e2e5e9' } },
    axisTick: { show: false },
    axisLabel: axisText
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    splitLine: { lineStyle: { color: '#f0f2f4' } },
    axisLabel: axisText
  },
  series: [{
    type: 'bar',
    data: data.trend.map((i) => i.value),
    barWidth: 18,
    itemStyle: { color: '#2f8079', borderRadius: [2, 2, 0, 0] }
  }]
}))

const labelOption = computed(() => ({
  grid: { left: 60, right: 28, top: 10, bottom: 10 },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, textStyle: { fontSize: 12 } },
  xAxis: {
    type: 'value',
    minInterval: 1,
    splitLine: { lineStyle: { color: '#f0f2f4' } },
    axisLabel: axisText
  },
  yAxis: {
    type: 'category',
    inverse: true,
    data: data.labelDist.map((i) => i.name),
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: '#5b6672', fontSize: 12 }
  },
  series: [{
    type: 'bar',
    data: data.labelDist.map((i) => i.value),
    barWidth: 14,
    itemStyle: { color: '#6f9d99', borderRadius: [0, 2, 2, 0] },
    label: { show: true, position: 'right', color: '#5b6672', fontSize: 11 }
  }]
}))

async function load() {
  loading.value = true
  try {
    const res = await statApi.dashboard()
    Object.assign(data, res)
  } finally {
    loading.value = false
  }
}

async function loadWarnings() {
  loadingWarn.value = true
  try {
    const res = await warningApi.page({ page: 1, size: 4, handled: 0 })
    warnings.value = res.list
  } finally {
    loadingWarn.value = false
  }
}

onMounted(() => {
  load()
  loadWarnings()
  loadRecommend()
})
</script>

<style scoped>
.ai-hero {
  background: linear-gradient(135deg, rgba(31, 111, 107, 0.07), rgba(31, 111, 107, 0.02));
  border: 1px solid rgba(31, 111, 107, 0.2);
  border-radius: 8px;
  padding: 16px 16px 0;
  margin-bottom: 16px;
}
.ai-hero-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.ai-tag {
  background: var(--primary);
  color: #fff;
  font-size: 12px;
  line-height: 1;
  padding: 5px 10px;
  border-radius: 999px;
  letter-spacing: 0.5px;
}
.ai-hero-title {
  font-size: 17px;
  font-weight: 700;
  margin: 0;
}
.ai-state {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 999px;
}
.ai-state.on {
  color: var(--primary);
  background: var(--primary-soft);
}
.ai-state.off {
  color: var(--medium);
  background: var(--medium-soft);
}
.ai-state .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}
.ai-hero-sub {
  margin: 8px 0 14px;
  font-size: 12.5px;
  color: var(--text-2);
}
.ask-row {
  display: flex;
  gap: 10px;
  align-items: center;
}
.ask-row .input {
  flex: 1;
  min-width: 0;
}
.ask-row .btn {
  flex: none;
  white-space: nowrap;
}
.ask-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.chip {
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--border);
  border-radius: 14px;
  background: var(--panel);
  color: var(--text-2);
  font-size: 12px;
  cursor: pointer;
}
.chip:hover {
  border-color: var(--primary);
  color: var(--primary);
}
.ask-answer {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 8px;
  background: var(--primary-soft);
}
.ask-text {
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--text);
}
.ask-basis {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-3);
}
.rec-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.rec-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-2);
}
.rec-dot {
  flex: none;
  width: 5px;
  height: 5px;
  margin-top: 9px;
  border-radius: 50%;
  background: var(--primary);
}
.rec-link {
  color: var(--primary);
  text-decoration: none;
}
.rec-link:hover {
  text-decoration: underline;
}
.head-actions { display: flex; gap: 10px; }
.kpi-value.danger { color: var(--high); }
.link-sm { font-size: 12.5px; }
.right { text-align: right; }
.file-cell { display: flex; align-items: center; gap: 8px; min-width: 0; max-width: 240px; }
.nowrap { white-space: nowrap; }
.file-cell img { width: 36px; height: 26px; object-fit: cover; border-radius: 3px; border: 1px solid var(--border); }
.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12.5px;
  color: var(--text-2);
}
.warn-list { list-style: none; margin: 0; padding: 0; }
.warn-list li {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f4;
}
.warn-list li:last-child { border-bottom: none; }
.warn-main { min-width: 0; }
.warn-title { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.warn-title span { font-weight: 500; }
.warn-detail {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 400px;
}
.warn-meta { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; font-size: 12px; }
</style>
