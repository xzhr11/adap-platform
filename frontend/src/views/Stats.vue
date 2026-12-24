<template>
  <div class="page">
    <div class="page-head">
      <div class="range">
        <button v-for="d in [7, 30, 90]" :key="d" class="btn btn-sm" :class="{ 'btn-primary': days === d }" @click="changeDays(d)">
          最近 {{ d }} 天
        </button>
      </div>
    </div>

    <div class="grid grid-4" style="margin-bottom: 16px">
      <div class="card kpi">
        <div class="kpi-label">检测任务</div>
        <div class="kpi-value">{{ loading ? '—' : data.totalTasks }}<span class="kpi-unit">次</span></div>
        <div class="kpi-foot">统计区间内提交的检测次数</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">产生预警</div>
        <div class="kpi-value">{{ loading ? '—' : data.totalWarnings }}<span class="kpi-unit">条</span></div>
        <div class="kpi-foot">触发风险阈值的预警总数</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">已处置</div>
        <div class="kpi-value">{{ loading ? '—' : data.handledWarnings }}<span class="kpi-unit">条</span></div>
        <div class="kpi-foot">完成处置说明的预警</div>
      </div>
      <div class="card kpi">
        <div class="kpi-label">处置率</div>
        <div class="kpi-value">{{ loading ? '—' : data.handledRate }}<span class="kpi-unit">%</span></div>
        <div class="kpi-foot">已处置 / 预警总数</div>
      </div>
    </div>

    <div class="card" style="margin-bottom: 16px">
      <div class="card-head">
        <div class="card-title">任务与预警趋势<span class="card-sub">柱状为检测任务，折线为预警数量</span></div>
      </div>
      <div class="card-body">
        <div v-if="loading" class="loading">报表加载中…</div>
        <Chart v-else-if="hasData" :option="trendOption" :height="280" />
        <div v-else class="empty">
          <div class="empty-title">统计区间内没有数据</div>
          <div>换个时间范围，或先完成几次图片检测</div>
        </div>
      </div>
    </div>

    <div class="card" style="margin-bottom: 16px">
      <div class="card-head">
        <div class="card-title">预警量走势预测<span class="card-sub">{{ forecast.method || '按最近 21 天序列外推' }}</span></div>
      </div>
      <div class="card-body">
        <div v-if="forecastLoading" class="loading">预测计算中…</div>
        <Chart v-else-if="forecast.history.length" :option="forecastOption" :height="260" />
        <div v-else class="empty">暂无预测数据</div>
      </div>
    </div>

    <div class="grid grid-3">
      <div class="card">
        <div class="card-head"><div class="card-title">目标类别分布</div></div>
        <div class="card-body">
          <Chart v-if="!loading && data.labelDist.length" :option="labelOption" :height="240" />
          <div v-else-if="loading" class="loading">加载中…</div>
          <div v-else class="empty">暂无目标数据</div>
        </div>
      </div>

      <div class="card">
        <div class="card-head"><div class="card-title">风险等级分布</div></div>
        <div class="card-body">
          <Chart v-if="!loading && data.levelDist.length" :option="levelOption" :height="240" />
          <div v-else-if="loading" class="loading">加载中…</div>
          <div v-else class="empty">暂无预警数据</div>
        </div>
      </div>

      <div class="card">
        <div class="card-head"><div class="card-title">预警类型分布</div></div>
        <div class="card-body">
          <Chart v-if="!loading && data.typeDist.length" :option="typeOption" :height="240" />
          <div v-else-if="loading" class="loading">加载中…</div>
          <div v-else class="empty">暂无预警数据</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Chart from '../components/Chart.vue'
import { aiApi, statApi } from '../api'

const days = ref(7)
const loading = ref(true)

const data = reactive({
  days: 7,
  taskTrend: [],
  warningTrend: [],
  labelDist: [],
  levelDist: [],
  typeDist: [],
  totalTasks: 0,
  totalWarnings: 0,
  handledWarnings: 0,
  handledRate: 0
})

const forecast = reactive({ history: [], predict: [], method: '' })
const forecastLoading = ref(false)

const forecastOption = computed(() => {
  const days = [
    ...forecast.history.map((i) => i.name),
    ...forecast.predict.map((i) => i.date)
  ]
  const actual = [
    ...forecast.history.map((i) => i.value),
    ...forecast.predict.map(() => null)
  ]
  const predicted = [
    ...forecast.history.map(() => null),
    ...forecast.predict.map((i) => i.value)
  ]
  const upper = [
    ...forecast.history.map(() => null),
    ...forecast.predict.map((i) => i.upper)
  ]
  const lower = [
    ...forecast.history.map(() => null),
    ...forecast.predict.map((i) => i.lower)
  ]
  return {
    grid: { left: 40, right: 18, top: 30, bottom: 28 },
    tooltip: { trigger: 'axis', borderColor: '#e2e5e9', textStyle: { fontSize: 12 } },
    legend: { right: 10, top: 2, itemWidth: 14, itemHeight: 8, textStyle: { fontSize: 11, color: '#5b6672' } },
    xAxis: {
      type: 'category',
      data: days,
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
    series: [
      {
        name: '实际',
        type: 'line',
        smooth: true,
        data: actual,
        itemStyle: { color: '#1f6f6b' },
        lineStyle: { width: 2 },
        symbolSize: 5
      },
      {
        name: '预测',
        type: 'line',
        smooth: true,
        data: predicted,
        itemStyle: { color: '#b23b3b' },
        lineStyle: { width: 2, type: 'dashed' },
        symbolSize: 5
      },
      {
        name: '预测区间上界',
        type: 'line',
        data: upper,
        lineStyle: { width: 1, type: 'dotted', color: '#d8a4a4' },
        itemStyle: { color: '#d8a4a4' },
        symbol: 'none',
        silent: true,
        tooltip: { show: false }
      },
      {
        name: '预测区间下界',
        type: 'line',
        data: lower,
        lineStyle: { width: 1, type: 'dotted', color: '#d8a4a4' },
        itemStyle: { color: '#d8a4a4' },
        symbol: 'none',
        silent: true,
        tooltip: { show: false }
      }
    ]
  }
})

async function loadForecast() {
  forecastLoading.value = true
  try {
    const res = await aiApi.forecast(7)
    forecast.history = res.history || []
    forecast.predict = res.predict || []
    forecast.method = res.method
  } catch (e) {
    forecast.history = []
  } finally {
    forecastLoading.value = false
  }
}

const typeName = {
  VULNERABLE_USER: '弱势交通参与者',
  SAFE_DISTANCE: '跟车距离不足',
  SIGNAL_AHEAD: '前方交通设施',
  DENSE_SCENE: '多目标聚集',
  OTHER: '其他目标'
}
const levelName = { HIGH: '高风险', MEDIUM: '中风险', LOW: '低风险' }

const axisText = { color: '#8a949e', fontSize: 11 }
const hasData = computed(() => data.taskTrend.some((i) => i.value > 0) || data.warningTrend.some((i) => i.value > 0))

const trendOption = computed(() => ({
  grid: { left: 36, right: 36, top: 28, bottom: 28 },
  tooltip: { trigger: 'axis', textStyle: { fontSize: 12 } },
  legend: { top: 0, right: 0, itemWidth: 10, itemHeight: 10, textStyle: { fontSize: 11, color: '#5b6672' } },
  xAxis: {
    type: 'category',
    data: data.taskTrend.map((i) => i.name),
    axisLine: { lineStyle: { color: '#e2e5e9' } },
    axisTick: { show: false },
    axisLabel: axisText
  },
  yAxis: [
    { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f4' } }, axisLabel: axisText },
    { type: 'value', minInterval: 1, splitLine: { show: false }, axisLabel: axisText }
  ],
  series: [
    {
      name: '检测任务',
      type: 'bar',
      barWidth: days.value > 30 ? 8 : 16,
      data: data.taskTrend.map((i) => i.value),
      itemStyle: { color: '#7ba7a3', borderRadius: [2, 2, 0, 0] }
    },
    {
      name: '预警数量',
      type: 'line',
      yAxisIndex: 1,
      smooth: false,
      symbolSize: 4,
      data: data.warningTrend.map((i) => i.value),
      lineStyle: { color: '#b23b3b', width: 1.6 },
      itemStyle: { color: '#b23b3b' }
    }
  ]
}))

const labelOption = computed(() => ({
  grid: { left: 54, right: 24, top: 10, bottom: 8 },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, textStyle: { fontSize: 12 } },
  xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f4' } }, axisLabel: axisText },
  yAxis: {
    type: 'category', inverse: true,
    data: data.labelDist.map((i) => i.name),
    axisLine: { show: false }, axisTick: { show: false },
    axisLabel: { color: '#5b6672', fontSize: 12 }
  },
  series: [{
    type: 'bar', barWidth: 13,
    data: data.labelDist.map((i) => i.value),
    itemStyle: { color: '#6f9d99', borderRadius: [0, 2, 2, 0] },
    label: { show: true, position: 'right', color: '#5b6672', fontSize: 11 }
  }]
}))

const levelOption = computed(() => ({
  tooltip: { trigger: 'item', textStyle: { fontSize: 12 } },
  legend: { bottom: 0, itemWidth: 10, itemHeight: 10, textStyle: { fontSize: 11, color: '#5b6672' } },
  series: [{
    type: 'pie',
    radius: ['46%', '68%'],
    center: ['50%', '44%'],
    data: data.levelDist.map((i) => ({
      name: levelName[i.name] || i.name,
      value: i.value,
      itemStyle: {
        color: i.name === 'HIGH' ? '#b23b3b' : (i.name === 'MEDIUM' ? '#c08a34' : '#5b8ec4')
      }
    })),
    label: { show: true, fontSize: 11, color: '#5b6672', formatter: '{b} {c}' },
    labelLine: { length: 8, length2: 6 }
  }]
}))

const typeOption = computed(() => ({
  grid: { left: 84, right: 24, top: 10, bottom: 8 },
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, textStyle: { fontSize: 12 } },
  xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f4' } }, axisLabel: axisText },
  yAxis: {
    type: 'category', inverse: true,
    data: data.typeDist.map((i) => typeName[i.name] || i.name),
    axisLine: { show: false }, axisTick: { show: false },
    axisLabel: { color: '#5b6672', fontSize: 11 }
  },
  series: [{
    type: 'bar', barWidth: 13,
    data: data.typeDist.map((i) => i.value),
    itemStyle: { color: '#8f9fae', borderRadius: [0, 2, 2, 0] },
    label: { show: true, position: 'right', color: '#5b6672', fontSize: 11 }
  }]
}))

async function load() {
  loading.value = true
  try {
    const res = await statApi.report(days.value)
    Object.assign(data, res)
  } finally {
    loading.value = false
  }
}

function changeDays(d) {
  days.value = d
  load()
}

onMounted(() => {
  load()
  loadForecast()
})
</script>

<style scoped>
.range { display: flex; gap: 8px; }
</style>
