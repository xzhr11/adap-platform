<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">设备管理</h2>
        <p class="page-desc">{{ isAdmin
          ? '登记车载摄像头、终端与雷达，并绑定到具体车辆，便于说明每条检测数据由哪台设备采集'
          : '仅显示登记在你名下的设备，可自行维护名称、状态与备注' }}</p>
      </div>
      <button class="btn btn-primary" @click="openCreate">新增设备</button>
    </div>

    <div class="card">
      <div class="toolbar">
        <input v-model.trim="query.keyword" class="input" placeholder="设备编号 / 名称 / 车牌" @keyup.enter="load(1)" />
        <select v-model="query.type" class="select" @change="load(1)">
          <option value="">全部类型</option>
          <option value="CAMERA">摄像头</option>
          <option value="TERMINAL">车载终端</option>
          <option value="RADAR">毫米波雷达</option>
        </select>
        <select v-model="query.status" class="select" @change="load(1)">
          <option value="">全部状态</option>
          <option :value="1">在线</option>
          <option :value="0">停用</option>
        </select>
        <button class="btn" @click="load(1)">查询</button>
        <span class="spacer"></span>
        <span class="muted" style="font-size: 12px">共 {{ total }} 台</span>
      </div>

      <div class="card-body tight">
        <div v-if="loading" class="loading">设备加载中…</div>
        <div v-else-if="!list.length" class="empty">
          <div class="empty-title">没有符合条件的设备</div>
          <div>调整筛选条件，或点击右上角「新增设备」登记一台</div>
        </div>
        <table v-else class="data">
          <thead>
            <tr>
              <th>设备编号</th>
              <th>名称</th>
              <th>类型</th>
              <th>绑定车辆</th>
              <th v-if="isAdmin">归属人</th>
              <th>状态</th>
              <th>安装日期</th>
              <th>备注</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="d in list" :key="d.id">
              <td class="strong mono">{{ d.deviceNo }}</td>
              <td>{{ d.name }}</td>
              <td>{{ typeText(d.type) }}</td>
              <td>{{ d.plateNo || '未绑定' }}</td>
              <td v-if="isAdmin" class="muted">{{ d.ownerName || '未指定' }}</td>
              <td>
                <span class="tag" :class="d.status === 1 ? 'tag-ok' : 'tag-gray'">
                  {{ d.status === 1 ? '在线' : '停用' }}
                </span>
              </td>
              <td class="muted">{{ d.installDate || '-' }}</td>
              <td class="muted">{{ d.remark || '-' }}</td>
              <td class="right">
                <button class="btn btn-sm" style="margin-right: 6px" @click="openEdit(d)">编辑</button>
                <button v-if="canDelete(d)" class="btn btn-sm btn-danger" @click="askDelete(d)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <Pagination v-if="list.length" :total="total" :page="query.page" :size="query.size" @update:page="load" />
    </div>

    <div v-if="showForm" class="mask" @click.self="closeForm">
      <div class="dialog">
        <div class="dialog-head">
          <span>{{ form.id ? '编辑设备' : '新增设备' }}</span>
          <button class="close-x" @click="closeForm">×</button>
        </div>
        <div class="dialog-body">
          <div class="field">
            <label class="field-label">设备编号<i class="req">*</i></label>
            <input v-model.trim="form.deviceNo" class="input" :class="{ invalid: errors.deviceNo }"
                   placeholder="如：DEV-005" maxlength="50" />
            <div v-if="errors.deviceNo" class="field-error">{{ errors.deviceNo }}</div>
          </div>
          <div class="field">
            <label class="field-label">设备名称<i class="req">*</i></label>
            <input v-model.trim="form.name" class="input" :class="{ invalid: errors.name }"
                   placeholder="如：前视摄像头" maxlength="50" />
            <div v-if="errors.name" class="field-error">{{ errors.name }}</div>
          </div>
          <div class="field-row">
            <div class="field">
              <label class="field-label">设备类型<i class="req">*</i></label>
              <select v-model="form.type" class="select">
                <option value="CAMERA">摄像头</option>
                <option value="TERMINAL">车载终端</option>
                <option value="RADAR">毫米波雷达</option>
              </select>
            </div>
            <div class="field">
              <label class="field-label">状态</label>
              <select v-model.number="form.status" class="select">
                <option :value="1">在线</option>
                <option :value="0">停用</option>
              </select>
            </div>
          </div>
          <div class="field-row">
            <div class="field">
              <label class="field-label">绑定车辆</label>
              <select v-model="form.vehicleId" class="select">
                <option :value="null">暂不绑定</option>
                <option v-for="v in vehicles" :key="v.id" :value="v.id">{{ v.plateNo }}</option>
              </select>
            </div>
            <div class="field">
              <label class="field-label">安装日期</label>
              <input v-model="form.installDate" class="input" type="date" />
            </div>
          </div>
          <div v-if="isAdmin" class="field">
            <label class="field-label">归属人</label>
            <select v-model="form.ownerId" class="select">
              <option :value="null">默认登记为本人</option>
              <option v-for="u in owners" :key="u.id" :value="u.id">{{ u.realName || u.username }}</option>
            </select>
          </div>
          <div class="field" style="margin-bottom: 0">
            <label class="field-label">备注</label>
            <textarea v-model.trim="form.remark" class="textarea" maxlength="200"
                      placeholder="安装位置、维护情况等"></textarea>
          </div>
        </div>
        <div class="dialog-foot">
          <button class="btn" @click="closeForm">取消</button>
          <button class="btn btn-primary" :disabled="saving" @click="save">{{ saving ? '保存中…' : '保存' }}</button>
        </div>
      </div>
    </div>

    <div v-if="deleting" class="mask" @click.self="deleting = null">
      <div class="dialog" style="width: 400px">
        <div class="dialog-head"><span>删除设备</span><button class="close-x" @click="deleting = null">×</button></div>
        <div class="dialog-body">
          确认删除设备「{{ deleting.name }}（{{ deleting.deviceNo }}）」吗？删除后不可恢复。
        </div>
        <div class="dialog-foot">
          <button class="btn" @click="deleting = null">取消</button>
          <button class="btn btn-danger" :disabled="saving" @click="remove">确认删除</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Pagination from '../components/Pagination.vue'
import { deviceApi, userApi, vehicleApi } from '../api'
import { getUser } from '../api/request'
import { toastSuccess } from '../utils/toast'

const user = getUser()
const isAdmin = computed(() => user?.role === 'ADMIN')
const owners = ref([])

// 管理员可删除任意设备，操作员只能删除自己名下的设备
function canDelete(d) {
  return isAdmin.value || d.userId === user?.id
}

const query = reactive({ page: 1, size: 10, keyword: '', type: '', status: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const vehicles = ref([])

const showForm = ref(false)
const saving = ref(false)
const deleting = ref(null)
const errors = reactive({ deviceNo: '', name: '' })

const form = reactive({
  id: null, deviceNo: '', name: '', type: 'CAMERA',
  vehicleId: null, status: 1, installDate: '', remark: '', ownerId: null
})

function typeText(type) {
  return { CAMERA: '摄像头', TERMINAL: '车载终端', RADAR: '毫米波雷达' }[type] || type
}

async function load(page = query.page) {
  query.page = page
  loading.value = true
  try {
    const params = { page: query.page, size: query.size, keyword: query.keyword }
    if (query.type) params.type = query.type
    if (query.status !== '') params.status = query.status
    const res = await deviceApi.page(params)
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, {
    id: null, deviceNo: '', name: '', type: 'CAMERA',
    vehicleId: null, status: 1, installDate: '', remark: '',
    ownerId: isAdmin.value ? null : user?.id
  })
  errors.deviceNo = ''
  errors.name = ''
  showForm.value = true
}

function openEdit(d) {
  Object.assign(form, {
    id: d.id, deviceNo: d.deviceNo, name: d.name, type: d.type,
    vehicleId: d.vehicleId, status: d.status, installDate: d.installDate || '',
    remark: d.remark || '', ownerId: d.userId || null
  })
  errors.deviceNo = ''
  errors.name = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
}

async function save() {
  errors.deviceNo = form.deviceNo ? '' : '请填写设备编号'
  errors.name = form.name ? '' : '请填写设备名称'
  if (errors.deviceNo || errors.name) return
  saving.value = true
  try {
    const payload = {
      ...form,
      vehicleId: form.vehicleId || null,
      installDate: form.installDate || null
    }
    if (form.id) {
      await deviceApi.update(payload)
      toastSuccess('设备信息已更新')
    } else {
      await deviceApi.create(payload)
      toastSuccess('设备已新增')
    }
    showForm.value = false
    load(form.id ? query.page : 1)
  } catch (e) {
    // 拦截器已统一提示错误
  } finally {
    saving.value = false
  }
}

function askDelete(d) {
  deleting.value = d
}

async function remove() {
  saving.value = true
  try {
    await deviceApi.remove(deleting.value.id)
    toastSuccess('设备已删除')
    deleting.value = null
    load(query.page)
  } catch (e) {
    // 拦截器已统一提示错误
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  load(1)
  try {
    vehicles.value = await vehicleApi.all()
  } catch (e) {
    vehicles.value = []
  }
  if (isAdmin.value) {
    try {
      const res = await userApi.page({ page: 1, size: 50 })
      owners.value = res.list
    } catch (e) {
      owners.value = []
    }
  }
})
</script>

<style scoped>
.right { text-align: right; }
.field-row { display: flex; gap: 12px; }
.field-row .field { flex: 1; }
</style>
