<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">车辆档案</h2>
        <p class="page-desc">维护参与检测的电动车信息，检测任务可关联到具体车辆</p>
      </div>
      <button class="btn btn-primary" @click="openCreate">新增车辆</button>
    </div>

    <div class="card">
      <div class="toolbar">
        <input v-model.trim="query.keyword" class="input" placeholder="车牌 / 车型 / 责任人" @keyup.enter="load(1)" />
        <select v-model="query.status" class="select" @change="load(1)">
          <option value="">全部状态</option>
          <option :value="1">在用</option>
          <option :value="0">停用</option>
        </select>
        <button class="btn" @click="load(1)">查询</button>
        <span class="spacer"></span>
        <span class="muted" style="font-size: 12px">共 {{ total }} 辆</span>
      </div>

      <div class="card-body tight">
        <div v-if="loading" class="loading">车辆加载中…</div>
        <div v-else-if="!list.length" class="empty">
          <div class="empty-title">还没有车辆档案</div>
          <div>点击右上角「新增车辆」录入第一辆车</div>
        </div>
        <table v-else class="data">
          <thead>
            <tr>
              <th>车牌号</th>
              <th>车型</th>
              <th>责任人</th>
              <th>状态</th>
              <th>备注</th>
              <th>录入时间</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="v in list" :key="v.id">
              <td class="strong">{{ v.plateNo }}</td>
              <td>{{ v.model || '-' }}</td>
              <td>{{ v.driverName || '-' }}</td>
              <td>
                <span class="tag" :class="v.status === 1 ? 'tag-ok' : 'tag-gray'">{{ v.status === 1 ? '在用' : '停用' }}</span>
              </td>
              <td class="muted">{{ v.remark || '-' }}</td>
              <td class="muted">{{ v.createTime }}</td>
              <td class="right">
                <button class="btn btn-sm" style="margin-right: 6px" @click="openEdit(v)">编辑</button>
                <button class="btn btn-sm btn-danger" @click="askDelete(v)">删除</button>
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
          <span>{{ form.id ? '编辑车辆' : '新增车辆' }}</span>
          <button class="close-x" @click="closeForm">×</button>
        </div>
        <div class="dialog-body">
          <div class="field">
            <label class="field-label">车牌号<i class="req">*</i></label>
            <input v-model.trim="form.plateNo" class="input" :class="{ invalid: errors.plateNo }" placeholder="如：豫A·D12345" maxlength="20" />
            <div v-if="errors.plateNo" class="field-error">{{ errors.plateNo }}</div>
          </div>
          <div class="field">
            <label class="field-label">车型</label>
            <input v-model.trim="form.model" class="input" placeholder="如：电动巡逻车 A2" maxlength="50" />
          </div>
          <div class="field">
            <label class="field-label">责任人</label>
            <input v-model.trim="form.driverName" class="input" placeholder="日常巡检负责人" maxlength="50" />
          </div>
          <div class="field">
            <label class="field-label">状态</label>
            <select v-model.number="form.status" class="select">
              <option :value="1">在用</option>
              <option :value="0">停用</option>
            </select>
          </div>
          <div class="field" style="margin-bottom: 0">
            <label class="field-label">备注</label>
            <textarea v-model.trim="form.remark" class="textarea" maxlength="200" placeholder="使用区域、维护情况等"></textarea>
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
        <div class="dialog-head"><span>删除车辆</span><button class="close-x" @click="deleting = null">×</button></div>
        <div class="dialog-body">
          确认删除车辆「{{ deleting.plateNo }}」吗？删除后与该车辆关联的历史检测记录仍会保留车牌快照字段。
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
import { onMounted, reactive, ref } from 'vue'
import Pagination from '../components/Pagination.vue'
import { vehicleApi } from '../api'
import { toast, toastSuccess } from '../utils/toast'

const query = reactive({ page: 1, size: 10, keyword: '', status: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)

const showForm = ref(false)
const saving = ref(false)
const deleting = ref(null)
const errors = reactive({ plateNo: '' })

const form = reactive({ id: null, plateNo: '', model: '', driverName: '', status: 1, remark: '' })

async function load(page = query.page) {
  query.page = page
  loading.value = true
  try {
    const params = { page: query.page, size: query.size, keyword: query.keyword }
    if (query.status !== '') params.status = query.status
    const res = await vehicleApi.page(params)
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { id: null, plateNo: '', model: '', driverName: '', status: 1, remark: '' })
  errors.plateNo = ''
  showForm.value = true
}

function openEdit(v) {
  Object.assign(form, { ...v })
  errors.plateNo = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
}

async function save() {
  errors.plateNo = form.plateNo ? '' : '请填写车牌号'
  if (errors.plateNo) return
  saving.value = true
  try {
    if (form.id) {
      await vehicleApi.update({ ...form })
      toastSuccess('车辆信息已更新')
    } else {
      await vehicleApi.create({ ...form })
      toastSuccess('车辆已新增')
    }
    showForm.value = false
    load(form.id ? query.page : 1)
  } catch (e) {
    // 拦截器统一提示
  } finally {
    saving.value = false
  }
}

function askDelete(v) {
  deleting.value = v
}

async function remove() {
  saving.value = true
  try {
    await vehicleApi.remove(deleting.value.id)
    toastSuccess('车辆已删除')
    deleting.value = null
    load(query.page)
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
