<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">用户管理</h2>
        <p class="page-desc">管理员可新增操作账号、启用停用账号并重置密码</p>
      </div>
      <button class="btn btn-primary" @click="openCreate">新增用户</button>
    </div>

    <div class="card">
      <div class="toolbar">
        <input v-model.trim="query.keyword" class="input" placeholder="账号 / 姓名" @keyup.enter="load(1)" />
        <button class="btn" @click="load(1)">查询</button>
        <span class="spacer"></span>
        <span class="muted" style="font-size: 12px">共 {{ total }} 个账号</span>
      </div>

      <div class="card-body tight">
        <div v-if="loading" class="loading">用户加载中…</div>
        <div v-else-if="!list.length" class="empty">没有匹配的账号</div>
        <table v-else class="data">
          <thead>
            <tr>
              <th>账号</th>
              <th>姓名</th>
              <th>角色</th>
              <th>状态</th>
              <th>创建时间</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="u in list" :key="u.id">
              <td class="mono">{{ u.username }}</td>
              <td>{{ u.realName || '-' }}</td>
              <td>
                <span class="tag" :class="u.role === 'ADMIN' ? 'tag-primary' : 'tag-gray'">
                  {{ u.role === 'ADMIN' ? '管理员' : '操作员' }}
                </span>
              </td>
              <td>
                <span class="tag" :class="u.status === 1 ? 'tag-ok' : 'tag-gray'">{{ u.status === 1 ? '启用' : '停用' }}</span>
              </td>
              <td class="muted">{{ u.createTime }}</td>
              <td class="right">
                <button class="btn btn-sm" style="margin-right: 6px" @click="openReset(u)">重置密码</button>
                <button class="btn btn-sm" :class="u.status === 1 ? 'btn-danger' : ''" @click="toggle(u)">
                  {{ u.status === 1 ? '停用' : '启用' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <Pagination v-if="list.length" :total="total" :page="query.page" :size="query.size" @update:page="load" />
    </div>

    <div v-if="showCreate" class="mask" @click.self="showCreate = false">
      <div class="dialog">
        <div class="dialog-head"><span>新增用户</span><button class="close-x" @click="showCreate = false">×</button></div>
        <div class="dialog-body">
          <div class="field">
            <label class="field-label">登录账号<i class="req">*</i></label>
            <input v-model.trim="form.username" class="input" :class="{ invalid: errors.username }" maxlength="50" placeholder="至少 3 个字符" />
            <div v-if="errors.username" class="field-error">{{ errors.username }}</div>
          </div>
          <div class="field">
            <label class="field-label">初始密码<i class="req">*</i></label>
            <input v-model="form.password" class="input" :class="{ invalid: errors.password }" maxlength="50" placeholder="至少 6 位" />
            <div v-if="errors.password" class="field-error">{{ errors.password }}</div>
          </div>
          <div class="field">
            <label class="field-label">姓名</label>
            <input v-model.trim="form.realName" class="input" maxlength="50" placeholder="用于任务记录展示" />
          </div>
          <div class="field" style="margin-bottom: 0">
            <label class="field-label">角色</label>
            <select v-model="form.role" class="select">
              <option value="USER">操作员（仅查看自己的任务）</option>
              <option value="ADMIN">管理员（可管理车辆与用户）</option>
            </select>
          </div>
        </div>
        <div class="dialog-foot">
          <button class="btn" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" :disabled="saving" @click="create">{{ saving ? '提交中…' : '创建' }}</button>
        </div>
      </div>
    </div>

    <div v-if="resetting" class="mask" @click.self="resetting = null">
      <div class="dialog" style="width: 400px">
        <div class="dialog-head"><span>重置密码</span><button class="close-x" @click="resetting = null">×</button></div>
        <div class="dialog-body">
          <p class="muted" style="font-size: 12.5px; margin-bottom: 12px">为账号「{{ resetting.username }}」设置新密码</p>
          <div class="field" style="margin-bottom: 0">
            <label class="field-label">新密码<i class="req">*</i></label>
            <input v-model="newPassword" class="input" :class="{ invalid: passwordError }" placeholder="至少 6 位" />
            <div v-if="passwordError" class="field-error">{{ passwordError }}</div>
          </div>
        </div>
        <div class="dialog-foot">
          <button class="btn" @click="resetting = null">取消</button>
          <button class="btn btn-primary" :disabled="saving" @click="resetPassword">确认重置</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Pagination from '../components/Pagination.vue'
import { userApi } from '../api'
import { toastSuccess } from '../utils/toast'

const query = reactive({ page: 1, size: 10, keyword: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)

const showCreate = ref(false)
const resetting = ref(null)
const newPassword = ref('')
const errors = reactive({ username: '', password: '' })
const form = reactive({ username: '', password: '', realName: '', role: 'USER' })

const passwordError = computed(() => (newPassword.value && newPassword.value.length < 6 ? '密码至少 6 位' : ''))

async function load(page = query.page) {
  query.page = page
  loading.value = true
  try {
    const res = await userApi.page({ page: query.page, size: query.size, keyword: query.keyword })
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { username: '', password: '', realName: '', role: 'USER' })
  errors.username = ''
  errors.password = ''
  showCreate.value = true
}

async function create() {
  errors.username = form.username.length >= 3 ? '' : '账号至少 3 个字符'
  errors.password = form.password.length >= 6 ? '' : '密码至少 6 位'
  if (errors.username || errors.password) return
  saving.value = true
  try {
    await userApi.create({ ...form })
    toastSuccess('账号已创建')
    showCreate.value = false
    load(1)
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function toggle(u) {
  try {
    await userApi.updateStatus(u.id, u.status === 1 ? 0 : 1)
    toastSuccess(u.status === 1 ? '账号已停用' : '账号已启用')
    load(query.page)
  } catch (e) {
    // 拦截器统一提示
  }
}

function openReset(u) {
  resetting.value = u
  newPassword.value = ''
}

async function resetPassword() {
  if (newPassword.value.length < 6) return
  saving.value = true
  try {
    await userApi.resetPassword(resetting.value.id, newPassword.value)
    toastSuccess('密码已重置')
    resetting.value = null
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.right { text-align: right; }
</style>
