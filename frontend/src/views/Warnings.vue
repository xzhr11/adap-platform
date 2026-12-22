<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">预警管理</h2>
        <p class="page-desc">{{ isAdmin
          ? '按风险等级与处置状态筛选预警，记录处置结果形成闭环'
          : '仅显示本人检测任务产生的预警，处置结果同步记录' }}</p>
      </div>
    </div>

    <div class="card">
      <div class="toolbar">
        <select v-model="query.level" class="select" @change="load(1)">
          <option value="">全部等级</option>
          <option value="HIGH">高风险</option>
          <option value="MEDIUM">中风险</option>
          <option value="LOW">低风险</option>
        </select>
        <select v-model="query.handled" class="select" @change="load(1)">
          <option value="">全部状态</option>
          <option :value="0">待处置</option>
          <option :value="1">已处置</option>
        </select>
        <select v-model="query.warnType" class="select" @change="load(1)">
          <option value="">全部类型</option>
          <option v-for="t in types" :key="t.value" :value="t.value">{{ t.label }}</option>
        </select>
        <input v-model.trim="query.keyword" class="input" placeholder="标题 / 车牌 / 说明" @keyup.enter="load(1)" />
        <input v-model="query.startDate" class="input" type="date" @change="load(1)" />
        <input v-model="query.endDate" class="input" type="date" @change="load(1)" />
        <button class="btn" @click="load(1)">查询</button>
        <span class="spacer"></span>
        <button class="btn btn-ghost" @click="reset">重置</button>
      </div>

      <div class="card-body tight">
        <div v-if="loading" class="loading">预警加载中…</div>
        <div v-else-if="!list.length" class="empty">
          <div class="empty-title">没有符合条件的预警</div>
          <div>完成图片检测后，触发阈值的风险会自动生成预警记录</div>
        </div>
        <table v-else class="data">
          <thead>
            <tr>
              <th>等级</th>
              <th>预警标题</th>
              <th>目标</th>
              <th class="num">距离</th>
              <th>车辆</th>
              <th>产生时间</th>
              <th>状态</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="w in list" :key="w.id">
              <td><LevelTag :level="w.level" /></td>
              <td>
                <div class="title-cell">{{ w.title }}</div>
                <div class="detail-cell">{{ w.detail }}</div>
              </td>
              <td>{{ w.objectLabel || '-' }}</td>
              <td class="num">{{ w.distanceM ? w.distanceM + ' m' : '-' }}</td>
              <td>{{ w.plateNo || '未关联' }}</td>
              <td class="muted">{{ w.createTime }}</td>
              <td>
                <span class="tag" :class="w.handled ? 'tag-ok' : 'tag-medium'">
                  {{ w.handled ? '已处置' : '待处置' }}
                </span>
              </td>
              <td class="right">
                <button class="btn btn-sm" @click="openDetail(w)">{{ w.handled ? '查看' : '处置' }}</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <Pagination v-if="list.length" :total="total" :page="query.page" :size="query.size" @update:page="load" />
    </div>

    <div v-if="current" class="mask" @click.self="close">
      <div class="dialog">
        <div class="dialog-head">
          <span>预警详情</span>
          <button class="close-x" @click="close">×</button>
        </div>
        <div class="dialog-body">
          <div class="d-row"><span>等级</span><LevelTag :level="current.level" /></div>
          <div class="d-row"><span>标题</span><b>{{ current.title }}</b></div>
          <div class="d-row"><span>判定依据</span><span>{{ current.detail }}</span></div>
          <div class="d-row"><span>目标 / 距离</span><span>{{ current.objectLabel || '-' }} · {{ current.distanceM ? current.distanceM + ' m' : '超出范围' }}</span></div>
          <div class="d-row"><span>关联车辆</span><span>{{ current.plateNo || '未关联' }}</span></div>
          <div class="d-row"><span>产生时间</span><span>{{ current.createTime }}</span></div>
          <div v-if="current.handled" class="d-row"><span>处置说明</span><span>{{ current.handleRemark || '-' }}（{{ current.handleTime }}）</span></div>

          <div v-if="!current.handled" class="field" style="margin: 16px 0 0">
            <label class="field-label">处置说明</label>
            <textarea v-model.trim="remark" class="textarea" maxlength="200"
                      placeholder="例如：已提醒驾驶员减速，现场确认无碰撞风险"></textarea>
            <div class="form-hint">最多 200 字，将随预警记录一并保存</div>
          </div>
        </div>
        <div class="dialog-foot">
          <button class="btn" @click="close">关闭</button>
          <button v-if="!current.handled" class="btn btn-primary" :disabled="handling" @click="handle">
            {{ handling ? '提交中…' : '标记为已处置' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { getUser } from '../api/request'
import { useRoute } from 'vue-router'
import LevelTag from '../components/LevelTag.vue'
import Pagination from '../components/Pagination.vue'
import { warningApi } from '../api'
import { toast, toastSuccess } from '../utils/toast'

const user = getUser()
const isAdmin = computed(() => user?.role === 'ADMIN')

const route = useRoute()

const types = [
  { value: 'VULNERABLE_USER', label: '弱势交通参与者' },
  { value: 'SAFE_DISTANCE', label: '跟车距离不足' },
  { value: 'SIGNAL_AHEAD', label: '前方交通设施' },
  { value: 'DENSE_SCENE', label: '多目标聚集' },
  { value: 'OTHER', label: '其他目标' }
]

const query = reactive({
  page: 1,
  size: 10,
  level: '',
  handled: '',
  warnType: '',
  keyword: '',
  startDate: '',
  endDate: ''
})

const list = ref([])
const total = ref(0)
const loading = ref(false)

const current = ref(null)
const remark = ref('')
const handling = ref(false)

async function load(page = query.page) {
  query.page = page
  loading.value = true
  try {
    const params = { ...query }
    // 空字符串会让后端当成“有值”，这里清掉
    Object.keys(params).forEach((k) => {
      if (params[k] === '') delete params[k]
    })
    const res = await warningApi.page(params)
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function reset() {
  Object.assign(query, { page: 1, level: '', handled: '', warnType: '', keyword: '', startDate: '', endDate: '' })
  load(1)
}

function openDetail(w) {
  current.value = w
  remark.value = ''
}

function close() {
  current.value = null
}

async function handle() {
  if (remark.value.length > 200) {
    toast('处置说明不能超过 200 字')
    return
  }
  handling.value = true
  try {
    await warningApi.handle(current.value.id, remark.value)
    toastSuccess('预警已标记为已处置')
    close()
    load(query.page)
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    handling.value = false
  }
}

onMounted(() => {
  if (route.query.handled !== undefined) {
    query.handled = Number(route.query.handled)
  }
  load(1)
})
</script>

<style scoped>
.title-cell { font-size: 13px; }
.detail-cell {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-3);
  max-width: 380px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.right { text-align: right; }
.d-row { display: flex; gap: 12px; padding: 6px 0; font-size: 13px; }
.d-row > span:first-child { width: 76px; flex: 0 0 76px; color: var(--text-3); }
</style>
