<template>
  <div class="page">
    <div class="profile-layout">
      <div class="col-main">
        <!-- 身份卡 -->
        <div class="card id-card">
          <div class="avatar">{{ initial }}</div>
          <div class="id-main">
            <div class="id-name">
              <span>{{ displayName }}</span>
              <span class="tag" :class="isAdmin ? 'tag-primary' : 'tag-gray'">{{ roleText }}</span>
            </div>
            <div class="id-sub">账号 {{ user?.username }}</div>
            <div class="id-sub">
              {{ isAdmin ? '可查看全平台数据，可管理用户、车辆与全部设备' : '只看得到自己提交的检测、自己任务产生的预警、自己名下的设备' }}
            </div>
          </div>
          <button class="btn" @click="logout">退出登录</button>
        </div>

        <!-- 我的数据 -->
        <div class="grid grid-4" style="margin-bottom: 16px">
          <div class="card kpi">
            <div class="kpi-label">{{ isAdmin ? '平台检测任务' : '我的检测任务' }}</div>
            <div class="kpi-value">{{ loadingStat ? '—' : stat.totalTasks }}<span class="kpi-unit">次</span></div>
            <div class="kpi-foot">{{ isAdmin ? '近 90 天全平台提交的检测' : '近 90 天本人提交的检测' }}</div>
          </div>
          <div class="card kpi">
            <div class="kpi-label">{{ isAdmin ? '平台预警' : '我的预警' }}</div>
            <div class="kpi-value" :class="{ danger: stat.totalWarnings > 0 }">{{ loadingStat ? '—' : stat.totalWarnings }}<span class="kpi-unit">条</span></div>
            <div class="kpi-foot">{{ isAdmin ? '全平台任务触发的风险' : '本人任务触发的风险' }}</div>
          </div>
          <div class="card kpi">
            <div class="kpi-label">已处置</div>
            <div class="kpi-value">{{ loadingStat ? '—' : stat.handledWarnings }}<span class="kpi-unit">条</span></div>
            <div class="kpi-foot">填写了处置说明的预警</div>
          </div>
          <div class="card kpi">
            <div class="kpi-label">处置率</div>
            <div class="kpi-value">{{ loadingStat ? '—' : stat.handledRate }}<span class="kpi-unit">%</span></div>
            <div class="kpi-foot">
              <router-link :to="{ name: 'stats' }">查看统计报表</router-link>
            </div>
          </div>
        </div>

        <!-- 最近检测 -->
        <div class="card">
          <div class="card-head">
            <div class="card-title">我的最近检测</div>
            <router-link :to="{ name: 'detect' }" class="link-sm">去检测中心</router-link>
          </div>
          <div class="card-body tight">
            <div v-if="loadingTask" class="loading">数据加载中…</div>
            <div v-else-if="!tasks.length" class="empty">
              <div class="empty-title">还没有检测记录</div>
              <div>上传一张车载视角图片，系统会给出目标与风险</div>
            </div>
            <div v-else class="table-wrap">
            <table class="data">
              <thead>
                <tr>
                  <th>图片</th>
                  <th>车辆</th>
                  <th class="num">目标数</th>
                  <th>风险</th>
                  <th>提交时间</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="t in tasks" :key="t.id">
                  <td>
                    <div class="file-cell">
                      <img v-if="t.imagePath" :src="'/uploads/' + t.imagePath" alt="" />
                      <span class="file-name">{{ t.sourceName }}</span>
                    </div>
                  </td>
                  <td class="nowrap">{{ t.plateNo || '未关联' }}</td>
                  <td class="num">{{ t.objectCount }}</td>
                  <td><LevelTag :level="t.riskLevel" /></td>
                  <td class="muted nowrap">{{ t.createTime }}</td>
                  <td class="right">
                    <router-link :to="{ name: 'taskDetail', params: { id: t.id } }" class="link-sm">详情</router-link>
                  </td>
                </tr>
              </tbody>
            </table>
            </div>
          </div>
        </div>

        <!-- 数据范围 -->
        <div class="card" style="margin-bottom: 16px">
          <div class="card-head">
            <div class="card-title">这个账号能看到什么</div>
          </div>
          <div class="card-body">
            <ul class="scope-list">
              <li>
                <span class="scope-key">检测与预警</span>
                <span class="scope-val">{{ isAdmin ? '全平台所有检测任务与预警' : '只覆盖本人提交的检测、本人任务产生的预警' }}</span>
              </li>
              <li>
                <span class="scope-key">设备台账</span>
                <span class="scope-val">{{ isAdmin ? '全部设备，可指定归属人' : '只列登记在本人名下的设备' }}</span>
              </li>
              <li>
                <span class="scope-key">统计报表</span>
                <span class="scope-val">{{ isAdmin ? '全平台任务量、预警量与处置率' : '本人任务量、本人预警与处置率' }}</span>
              </li>
              <li>
                <span class="scope-key">菜单入口</span>
                <span class="scope-val">{{ isAdmin ? '含车辆档案、用户管理' : '不含车辆档案与用户管理，直接输网址会被拦回工作台' }}</span>
              </li>
            </ul>
          </div>
        </div>
      </div>

      <div class="col-side">
        <!-- 修改密码 -->
        <div class="card" style="margin-bottom: 16px">
          <div class="card-head">
            <div class="card-title">修改密码<span class="card-sub">改完用新密码登录</span></div>
          </div>
          <div class="card-body">
            <form @submit.prevent="submitPassword">
              <div class="field">
                <label class="field-label">原密码</label>
                <input v-model="pwd.oldPassword" type="password" class="input" autocomplete="current-password"
                       placeholder="请输入当前密码" :class="{ invalid: pwdError.oldPassword }" />
                <div v-if="pwdError.oldPassword" class="field-error">{{ pwdError.oldPassword }}</div>
              </div>
              <div class="field">
                <label class="field-label">新密码</label>
                <input v-model="pwd.newPassword" type="password" class="input" autocomplete="new-password"
                       placeholder="至少 6 位" :class="{ invalid: pwdError.newPassword }" />
                <div v-if="pwdError.newPassword" class="field-error">{{ pwdError.newPassword }}</div>
              </div>
              <div class="field">
                <label class="field-label">确认新密码</label>
                <input v-model="pwd.confirm" type="password" class="input" autocomplete="new-password"
                       placeholder="再输入一次" :class="{ invalid: pwdError.confirm }" />
                <div v-if="pwdError.confirm" class="field-error">{{ pwdError.confirm }}</div>
              </div>
              <button class="btn btn-primary btn-block" type="submit" :disabled="savingPwd">
                {{ savingPwd ? '正在保存…' : '保存新密码' }}
              </button>
            </form>
          </div>
        </div>

        <!-- 我的设备 -->
        <div class="card">
          <div class="card-head">
            <div class="card-title">我的设备<span class="card-sub">{{ isAdmin ? '本人登记的' : '登记在你名下的' }}</span></div>
            <router-link :to="{ name: 'devices' }" class="link-sm">全部</router-link>
          </div>
          <div class="card-body tight">
            <div v-if="loadingDevice" class="loading">设备加载中…</div>
            <div v-else-if="!devices.length" class="empty">
              <div class="empty-title">名下还没有设备</div>
              <div>在「设备管理」里登记一台摄像头或车载终端</div>
            </div>
            <ul v-else class="dev-list">
              <li v-for="d in devices" :key="d.id">
                <div class="dev-main">
                  <span class="dev-no mono">{{ d.deviceNo }}</span>
                  <span class="dev-name">{{ d.name }}</span>
                </div>
                <span class="tag" :class="d.status === 1 ? 'tag-ok' : 'tag-gray'">
                  {{ d.status === 1 ? '在线' : '停用' }}
                </span>
              </li>
            </ul>
          </div>
        </div>

        <!-- 系统信息 -->
        <div class="card" style="margin-top: 16px">
          <div class="card-head">
            <div class="card-title">系统运行信息</div>
          </div>
          <div class="card-body">
            <ul class="scope-list">
              <li>
                <span class="scope-key">平台版本</span>
                <span class="scope-val">1.0.0（课程作品）</span>
              </li>
              <li>
                <span class="scope-key">检测服务</span>
                <span class="scope-val">
                  <span class="tag" :class="service.online ? 'tag-ok' : 'tag-gray'">{{ service.online ? '已连接' : '未连接' }}</span>
                  <span class="service-note">{{ service.online ? service.model + ' · ' + service.device : '请启动 detect-service' }}</span>
                </span>
              </li>
              <li>
                <span class="scope-key">技术构成</span>
                <span class="scope-val">Vue 3 + Spring Boot + MyBatis + MySQL + YOLOv8n</span>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import LevelTag from '../components/LevelTag.vue'
import { authApi, detectionApi, deviceApi, statApi } from '../api'
import { clearToken, getUser } from '../api/request'
import { toast, toastSuccess } from '../utils/toast'

const router = useRouter()
const user = getUser()
const isAdmin = computed(() => user?.role === 'ADMIN')
const displayName = computed(() => user?.realName || user?.username || '—')
const roleText = computed(() => (isAdmin.value ? '管理员' : '普通用户'))
const initial = computed(() => (displayName.value || 'U').slice(0, 1).toUpperCase())

const loadingStat = ref(true)
const loadingTask = ref(true)
const loadingDevice = ref(true)

const stat = reactive({ totalTasks: 0, totalWarnings: 0, handledWarnings: 0, handledRate: 0 })
const tasks = ref([])
const devices = ref([])

const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const pwdError = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const savingPwd = ref(false)
const service = reactive({ online: false, model: '', device: '' })

async function loadStat() {
  try {
    // 报表接口本身按当前登录人隔离：管理员看全量，普通用户只看本人
    const data = await statApi.report(90)
    stat.totalTasks = data.totalTasks || 0
    stat.totalWarnings = data.totalWarnings || 0
    stat.handledWarnings = data.handledWarnings || 0
    stat.handledRate = data.handledRate || 0
  } catch (e) {
    // 静默：页面其他部分仍可用
  } finally {
    loadingStat.value = false
  }
}

async function loadTasks() {
  try {
    const data = await detectionApi.tasks({ page: 1, size: 5 })
    tasks.value = data.list || data.records || []
  } catch (e) {
    tasks.value = []
  } finally {
    loadingTask.value = false
  }
}

async function loadDevices() {
  try {
    const data = await deviceApi.page({ page: 1, size: 5 })
    devices.value = data.list || data.records || []
  } catch (e) {
    devices.value = []
  } finally {
    loadingDevice.value = false
  }
}

async function submitPassword() {
  pwdError.oldPassword = pwd.oldPassword ? '' : '请输入原密码'
  pwdError.newPassword = !pwd.newPassword ? '请输入新密码' : (pwd.newPassword.length < 6 ? '新密码至少 6 位' : '')
  pwdError.confirm = pwd.confirm ? (pwd.confirm === pwd.newPassword ? '' : '两次输入不一致') : '请再输入一次'
  if (pwdError.oldPassword || pwdError.newPassword || pwdError.confirm) return

  savingPwd.value = true
  try {
    await authApi.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    toastSuccess('密码已更新，下次登录请使用新密码')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
  } catch (e) {
    toast(e.message || '修改失败', 'error')
  } finally {
    savingPwd.value = false
  }
}

function logout() {
  clearToken()
  router.replace({ name: 'login' })
}

async function loadService() {
  try {
    const data = await detectionApi.health()
    service.online = !!data.available
    service.model = data.model || 'YOLOv8n'
    service.device = data.device || 'cpu'
  } catch (e) {
    service.online = false
  }
}

onMounted(() => {
  loadStat()
  loadTasks()
  loadDevices()
  loadService()
})
</script>

<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 16px;
  align-items: start;
}
@media (max-width: 1180px) {
  .profile-layout {
    grid-template-columns: minmax(0, 1fr);
  }
}

.id-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px 20px;
  margin-bottom: 16px;
}
.avatar {
  width: 48px;
  height: 48px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 20px;
  font-weight: 600;
}
.id-main {
  min-width: 0;
  flex: 1;
}
.id-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}
.id-sub {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--text-3);
}

.file-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  max-width: 240px;
}
.file-cell img {
  width: 36px;
  height: 26px;
  object-fit: cover;
  border-radius: 3px;
  border: 1px solid var(--border);
}
.file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12.5px;
  color: var(--text-2);
}

.scope-list {
  list-style: none;
}
.scope-list li {
  display: flex;
  gap: 14px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--border);
  font-size: 12.5px;
}
.scope-list li:last-child {
  border-bottom: none;
}
.scope-key {
  flex: none;
  width: 84px;
  color: var(--text-3);
}
.scope-val {
  color: var(--text-2);
  line-height: 1.7;
}

.service-note {
  margin-left: 8px;
  color: var(--text-3);
}

.dev-list {
  list-style: none;
}
.dev-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 14px;
  border-bottom: 1px solid var(--border);
}
.dev-list li:last-child {
  border-bottom: none;
}
.dev-main {
  min-width: 0;
  display: flex;
  align-items: baseline;
  gap: 8px;
}
.dev-no {
  color: var(--text-3);
}
.dev-name {
  font-size: 13px;
  color: var(--text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
