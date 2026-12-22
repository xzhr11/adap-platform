<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">检测中心</h2>
        <p class="page-desc">
          {{ mode === 'image'
            ? '上传车载视角图片，系统调用 YOLOv8 识别前方目标并自动判定碰撞风险'
            : '上传一段车载视频，按固定间隔抽帧逐帧判定，输出整段过程的风险时间轴' }}
        </p>
      </div>
    </div>

    <div class="mode-tabs">
      <button class="mode-tab" :class="{ active: mode === 'image' }" @click="switchMode('image')">图片检测</button>
      <button class="mode-tab" :class="{ active: mode === 'video' }" @click="switchMode('video')">视频抽帧检测</button>
      <span class="mode-note">
        {{ mode === 'image' ? '单帧图片，秒级返回结果' : '间隔抽帧、最多 12 帧，看一段过程中的风险变化' }}
      </span>
    </div>

    <div class="grid detect-grid">
      <!-- 上传区 -->
      <div class="card">
        <div class="card-head">
          <div class="card-title">
            {{ mode === 'image' ? '图片检测' : '视频抽帧检测' }}
            <span class="card-sub">{{ mode === 'image' ? '支持 jpg / png / webp，10MB 以内' : '支持 mp4 / mov / avi，200MB 以内' }}</span>
          </div>
          <span v-if="activeTask" class="tag tag-gray">任务 #{{ activeTask.id }}</span>
        </div>
        <div class="card-body">
          <!-- 图片 -->
          <div v-if="mode === 'image'" class="upload-row">
            <label class="dropzone" :class="{ dragging: dragging, filled: !!previewUrl }"
                   @dragover.prevent="dragging = true"
                   @dragleave.prevent="dragging = false"
                   @drop.prevent="onDrop">
              <input type="file" accept="image/jpeg,image/png,image/webp,image/bmp" hidden @change="onPick" />
              <template v-if="!previewUrl">
                <div class="dz-title">点击选择或拖拽图片到此处</div>
                <div class="dz-sub">建议使用车载视角、前车清晰的道路图片</div>
              </template>
              <div v-else class="dz-filled">
                <img :src="previewUrl" alt="待检测图片" />
                <div class="dz-change">点击可重新选择图片</div>
              </div>
            </label>

            <div class="params">
              <div class="field">
                <label class="field-label">关联车辆</label>
                <select v-model="form.vehicleId" class="select">
                  <option :value="null">不关联</option>
                  <option v-for="v in vehicles" :key="v.id" :value="v.id">
                    {{ v.plateNo }} · {{ v.model || '未填写车型' }}
                  </option>
                </select>
              </div>
              <div class="field">
                <label class="field-label">本车速度（km/h）</label>
                <input v-model.number="form.ownSpeed" class="input" type="number" min="0" max="120" step="1" />
                <div class="form-hint">用于计算 TTC，0 表示静止</div>
                <div v-if="speedError" class="field-error">{{ speedError }}</div>
              </div>
              <button class="btn btn-primary btn-block" :disabled="submitting" @click="submit">
                {{ submitting ? '正在检测…' : '开始检测' }}
              </button>
            </div>
          </div>

          <!-- 视频 -->
          <div v-else class="upload-row">
            <label class="dropzone video-zone" :class="{ dragging: dragging, filled: !!videoUrl }"
                   @dragover.prevent="dragging = true"
                   @dragleave.prevent="dragging = false"
                   @drop.prevent="onDropVideo">
              <input type="file" accept="video/mp4,video/quicktime,video/x-msvideo,video/webm" hidden @change="onPickVideo" />
              <template v-if="!videoUrl">
                <div class="dz-title">点击选择或拖拽车载视频到此处</div>
                <div class="dz-sub">一段 10-60 秒的前视记录仪视频效果最好</div>
              </template>
              <div v-else class="dz-filled">
                <video :src="videoUrl" controls preload="metadata"></video>
                <div class="dz-change">点击可重新选择视频</div>
              </div>
            </label>

            <div class="params">
              <div class="field">
                <label class="field-label">关联车辆</label>
                <select v-model="videoForm.vehicleId" class="select">
                  <option :value="null">不关联</option>
                  <option v-for="v in vehicles" :key="v.id" :value="v.id">
                    {{ v.plateNo }} · {{ v.model || '未填写车型' }}
                  </option>
                </select>
              </div>
              <div class="field">
                <label class="field-label">本车速度（km/h）</label>
                <input v-model.number="videoForm.ownSpeed" class="input" type="number" min="0" max="120" step="1" />
                <div class="form-hint">整段视频按同一车速计算 TTC</div>
              </div>
              <div class="field-row">
                <div class="field">
                  <label class="field-label">抽帧间隔</label>
                  <select v-model.number="videoForm.interval" class="select">
                    <option :value="0.5">0.5 秒</option>
                    <option :value="1">1 秒</option>
                    <option :value="2">2 秒</option>
                  </select>
                </div>
                <div class="field">
                  <label class="field-label">最大帧数</label>
                  <select v-model.number="videoForm.frames" class="select">
                    <option :value="4">4 帧</option>
                    <option :value="8">8 帧</option>
                    <option :value="12">12 帧</option>
                  </select>
                </div>
              </div>
              <button class="btn btn-primary btn-block" :disabled="submitting" @click="submitVideo">
                {{ submitting ? '正在抽帧检测…' : '开始检测' }}
              </button>
              <div class="form-hint">抽帧越多越细，耗时也越长；帧数超限时后端会自动加大间隔</div>
            </div>
          </div>

          <div v-if="serviceOffline" class="offline-tip">
            检测服务未连接，请先在 detect-service 目录启动 Python 服务
          </div>

          <div v-if="submitting" class="progress">
            <div class="progress-bar"><span></span></div>
            <div class="progress-text">
              {{ mode === 'image' ? '图片已上传，正在执行目标检测与风险判定…' : '视频已上传，正在抽帧并逐帧推理，请稍候…' }}
            </div>
          </div>

          <div v-if="errorText" class="result-error">{{ errorText }}</div>
        </div>
      </div>

      <!-- 结果区 -->
      <div class="card" v-if="activeResult">
        <div class="card-head">
          <div class="card-title">{{ mode === 'image' ? '检测结果' : '视频检测结果' }}</div>
          <div class="legend">
            <span><i class="dot dot-high"></i>高风险</span>
            <span><i class="dot dot-medium"></i>中风险</span>
            <span><i class="dot dot-low"></i>低风险</span>
          </div>
        </div>
        <div class="card-body">
          <div class="meta-row">
            <template v-if="mode === 'image'">
              <div><span class="muted">检出目标</span><b>{{ activeTask.objectCount }}</b></div>
              <div><span class="muted">最高风险</span><LevelTag :level="activeTask.riskLevel" /></div>
              <div><span class="muted">推理耗时</span><b>{{ activeTask.costMs }} ms</b></div>
              <div><span class="muted">本车速度</span><b>{{ activeTask.ownSpeed }} km/h</b></div>
            </template>
            <template v-else>
              <div><span class="muted">视频时长</span><b>{{ (activeTask.durationMs / 1000).toFixed(1) }} s</b></div>
              <div><span class="muted">抽帧</span><b>{{ activeTask.frameCount }} 帧</b></div>
              <div><span class="muted">最危险时刻</span><b>{{ (activeTask.worstTimeMs / 1000).toFixed(1) }} s</b></div>
              <div><span class="muted">最高风险</span><LevelTag :level="activeTask.riskLevel" /></div>
            </template>
          </div>

          <div v-if="mode === 'video'" class="timeline">
            <div class="timeline-head">
              <span>风险时间轴</span>
              <span class="muted">纵轴为每帧最高风险分，85 分以上为高风险、60 分以上为中风险</span>
            </div>
            <Chart :option="timelineOption" :height="180" />
          </div>

          <div class="canvas-wrap">
            <img :src="'/uploads/' + activeTask.imagePath" :alt="mode === 'image' ? '检测图片' : '最危险帧'" />
            <div v-for="(obj, index) in activeObjects" :key="index" class="bbox"
                 :class="'bbox-' + (obj.riskLevel || 'none').toLowerCase()"
                 :style="boxStyle(obj)">
              <span class="bbox-label">{{ obj.labelCn }} {{ (obj.confidence * 100).toFixed(0) }}%<template v-if="obj.distanceM"> · {{ obj.distanceM }}m</template></span>
            </div>
          </div>
          <div v-if="mode === 'video'" class="frame-note">
            画面为风险最高的一帧（第 {{ (activeTask.worstTimeMs / 1000).toFixed(1) }} 秒），
            目标明细与预警均基于该帧生成；整段过程的风险变化看上方时间轴。
          </div>

          <div v-if="!activeResult.warnings.length" class="no-warn">
            本次检测未触发预警：所有目标均处于安全距离范围内
          </div>
          <ul v-else class="result-warn">
            <li v-for="w in activeResult.warnings" :key="w.id || w.title + w.detail">
              <LevelTag :level="w.level" />
              <div>
                <div class="rw-title">{{ w.title }}</div>
                <div class="rw-detail">{{ w.detail }}</div>
              </div>
            </li>
          </ul>
        </div>
      </div>

      <div class="card" v-else>
        <div class="card-head"><div class="card-title">检测结果</div></div>
        <div class="card-body">
          <div class="empty">
            <div class="empty-title">尚未执行检测</div>
            <div>{{ mode === 'image' ? '选择一张图片并点击「开始检测」，结果会显示在这里' : '选择一段车载视频并点击「开始检测」，抽帧结果会显示在这里' }}</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 目标明细 -->
    <div class="card" v-if="activeResult && activeObjects.length" style="margin-top: 16px">
      <div class="card-head">
        <div class="card-title">
          目标明细
          <span class="card-sub">
            共 {{ activeObjects.length }} 个目标，按风险分排序{{ mode === 'video' ? '（最危险帧）' : '' }}
          </span>
        </div>
      </div>
      <div class="card-body tight">
        <table class="data">
          <thead>
            <tr>
              <th>类别</th>
              <th class="num">置信度</th>
              <th class="num">估算距离</th>
              <th class="num">风险分</th>
              <th>风险等级</th>
              <th>位置（x, y, w, h）</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(obj, index) in activeObjects" :key="index">
              <td>{{ obj.labelCn }} <span class="muted mono">{{ obj.label }}</span></td>
              <td class="num">{{ (obj.confidence * 100).toFixed(1) }}%</td>
              <td class="num">{{ obj.distanceM ? obj.distanceM + ' m' : '超出范围' }}</td>
              <td class="num">{{ obj.riskScore }}</td>
              <td><LevelTag :level="obj.riskLevel" /></td>
              <td class="mono muted">{{ obj.bboxX }}, {{ obj.bboxY }}, {{ obj.bboxW }}, {{ obj.bboxH }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 历史任务 -->
    <div class="card" style="margin-top: 16px">
      <div class="card-head">
        <div class="card-title">检测记录</div>
      </div>
      <div class="toolbar">
        <input v-model.trim="query.keyword" class="input" placeholder="按文件名 / 车牌搜索" @keyup.enter="loadTasks(1)" />
        <select v-model="query.status" class="select" @change="loadTasks(1)">
          <option value="">全部状态</option>
          <option value="DONE">已完成</option>
          <option value="FAILED">失败</option>
        </select>
        <select v-model="query.riskLevel" class="select" @change="loadTasks(1)">
          <option value="">全部风险</option>
          <option value="HIGH">高风险</option>
          <option value="MEDIUM">中风险</option>
          <option value="LOW">低风险</option>
        </select>
        <button class="btn" @click="loadTasks(1)">查询</button>
        <span class="spacer"></span>
        <button class="btn btn-ghost" @click="resetQuery">重置</button>
      </div>
      <div class="card-body tight">
        <div v-if="loadingTasks" class="loading">记录加载中…</div>
        <div v-else-if="!tasks.length" class="empty">
          <div class="empty-title">没有符合条件的检测记录</div>
          <div>调整筛选条件或先完成一次检测</div>
        </div>
        <table v-else class="data">
          <thead>
            <tr>
              <th>素材</th>
              <th>类型</th>
              <th>车辆</th>
              <th>状态</th>
              <th class="num">目标数</th>
              <th>最高风险</th>
              <th class="num">耗时</th>
              <th>提交人</th>
              <th>时间</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="task in tasks" :key="task.id">
              <td>
                <div class="file-cell">
                  <img v-if="task.imagePath" :src="'/uploads/' + task.imagePath" alt="" />
                  <span class="file-name">{{ task.sourceName }}</span>
                </div>
              </td>
              <td>
                <span class="tag" :class="task.mediaType === 'VIDEO' ? 'tag-primary' : 'tag-gray'">
                  {{ task.mediaType === 'VIDEO' ? '视频' : '图片' }}
                </span>
              </td>
              <td>{{ task.plateNo || '未关联' }}</td>
              <td>
                <span class="tag" :class="task.status === 'DONE' ? 'tag-ok' : (task.status === 'FAILED' ? 'tag-high' : 'tag-gray')">
                  {{ statusText(task.status) }}
                </span>
              </td>
              <td class="num">{{ task.objectCount }}</td>
              <td><LevelTag :level="task.riskLevel" /></td>
              <td class="num">{{ task.costMs }}ms</td>
              <td>{{ task.userName || '-' }}</td>
              <td class="muted">{{ task.createTime }}</td>
              <td class="right">
                <router-link :to="{ name: 'taskDetail', params: { id: task.id } }" class="link-sm">查看</router-link>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <Pagination v-if="tasks.length" :total="total" :page="query.page" :size="query.size"
                  @update:page="loadTasks" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import LevelTag from '../components/LevelTag.vue'
import Pagination from '../components/Pagination.vue'
import Chart from '../components/Chart.vue'
import { detectionApi, vehicleApi } from '../api'
import { toast, toastSuccess } from '../utils/toast'
import { riskTimelineOption } from '../utils/timeline'

const mode = ref('image')

const vehicles = ref([])
const previewUrl = ref('')
const selectedFile = ref(null)
const dragging = ref(false)
const submitting = ref(false)
const errorText = ref('')
const serviceOffline = ref(false)

const result = ref(null)

const form = reactive({ vehicleId: null, ownSpeed: 30 })

const videoUrl = ref('')
const videoFile = ref(null)
const videoResult = ref(null)
const videoForm = reactive({ vehicleId: null, ownSpeed: 30, interval: 1, frames: 8 })

const query = reactive({ page: 1, size: 8, keyword: '', status: '', riskLevel: '' })
const tasks = ref([])
const total = ref(0)
const loadingTasks = ref(false)

const activeResult = computed(() => (mode.value === 'image' ? result.value : videoResult.value))
const activeTask = computed(() => activeResult.value?.task || null)
const activeObjects = computed(() => activeResult.value?.objects || [])

const speedError = computed(() => {
  const v = mode.value === 'image' ? form.ownSpeed : videoForm.ownSpeed
  if (v === null || v === undefined || v === '') return '请填写本车速度，静止时填 0'
  if (Number(v) < 0 || Number(v) > 120) return '速度需在 0-120 km/h 之间'
  return ''
})

const timelineOption = computed(() => riskTimelineOption(videoResult.value?.frames || []))

function statusText(status) {
  return { DONE: '已完成', FAILED: '失败', RUNNING: '检测中', PENDING: '排队中' }[status] || status
}

function switchMode(next) {
  if (mode.value === next) return
  mode.value = next
  errorText.value = ''
}

function boxStyle(obj) {
  const width = activeTask.value?.imageWidth || 1
  const height = activeTask.value?.imageHeight || 1
  return {
    left: (obj.bboxX / width) * 100 + '%',
    top: (obj.bboxY / height) * 100 + '%',
    width: (obj.bboxW / width) * 100 + '%',
    height: (obj.bboxH / height) * 100 + '%'
  }
}

function pickFile(file) {
  if (!file) return
  if (!/^image\//.test(file.type)) {
    toast('请选择图片文件')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    toast('图片不能超过 10MB')
    return
  }
  selectedFile.value = file
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = URL.createObjectURL(file)
  errorText.value = ''
}

function pickVideo(file) {
  if (!file) return
  if (!/^video\//.test(file.type)) {
    toast('请选择视频文件')
    return
  }
  if (file.size > 200 * 1024 * 1024) {
    toast('视频不能超过 200MB')
    return
  }
  videoFile.value = file
  if (videoUrl.value) URL.revokeObjectURL(videoUrl.value)
  videoUrl.value = URL.createObjectURL(file)
  errorText.value = ''
}

function onPick(event) {
  pickFile(event.target.files[0])
  event.target.value = ''
}

function onPickVideo(event) {
  pickVideo(event.target.files[0])
  event.target.value = ''
}

function onDrop(event) {
  dragging.value = false
  pickFile(event.dataTransfer.files[0])
}

function onDropVideo(event) {
  dragging.value = false
  pickVideo(event.dataTransfer.files[0])
}

async function submit() {
  errorText.value = ''
  if (!selectedFile.value) {
    toast('请先选择一张图片')
    return
  }
  if (speedError.value) {
    toast(speedError.value)
    return
  }
  submitting.value = true
  try {
    const formData = new FormData()
    formData.append('file', selectedFile.value)
    if (form.vehicleId) formData.append('vehicleId', form.vehicleId)
    formData.append('ownSpeed', form.ownSpeed ?? 0)
    const data = await detectionApi.upload(formData)
    result.value = data
    toastSuccess(`检测完成，识别到 ${data.task.objectCount} 个目标`)
    loadTasks(1)
  } catch (e) {
    errorText.value = e.message || '检测失败'
    toast(errorText.value)
  } finally {
    submitting.value = false
  }
}

async function submitVideo() {
  errorText.value = ''
  if (!videoFile.value) {
    toast('请先选择一段车载视频')
    return
  }
  if (speedError.value) {
    toast(speedError.value)
    return
  }
  submitting.value = true
  try {
    const formData = new FormData()
    formData.append('file', videoFile.value)
    if (videoForm.vehicleId) formData.append('vehicleId', videoForm.vehicleId)
    formData.append('ownSpeed', videoForm.ownSpeed ?? 0)
    formData.append('frames', videoForm.frames)
    formData.append('interval', videoForm.interval)
    const data = await detectionApi.video(formData)
    videoResult.value = data
    toastSuccess(`抽帧 ${data.task.frameCount} 帧完成，最高风险出现在第 ${(data.task.worstTimeMs / 1000).toFixed(1)} 秒`)
    loadTasks(1)
  } catch (e) {
    errorText.value = e.message || '视频检测失败'
    toast(errorText.value)
  } finally {
    submitting.value = false
  }
}

async function loadTasks(page = query.page) {
  query.page = page
  loadingTasks.value = true
  try {
    const res = await detectionApi.tasks(query)
    tasks.value = res.list
    total.value = res.total
  } finally {
    loadingTasks.value = false
  }
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  query.riskLevel = ''
  loadTasks(1)
}

onMounted(async () => {
  loadTasks(1)
  try {
    vehicles.value = await vehicleApi.all()
  } catch (e) {
    vehicles.value = []
  }
  try {
    const health = await detectionApi.health()
    serviceOffline.value = !health.available
  } catch (e) {
    serviceOffline.value = true
  }
})
</script>

<style scoped>
.mode-tabs {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}
.mode-tab {
  padding: 6px 14px;
  font-size: 13px;
  color: var(--text-2);
  background: #fff;
  border: 1px solid var(--border);
  border-radius: var(--radius);
  cursor: pointer;
}
.mode-tab.active {
  color: #fff;
  background: var(--primary);
  border-color: var(--primary);
}
.mode-note { font-size: 12px; color: var(--text-3); }

.detect-grid { grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr); }
@media (max-width: 1200px) { .detect-grid { grid-template-columns: minmax(0, 1fr); } }

.upload-row { display: flex; gap: 16px; }
@media (max-width: 720px) { .upload-row { flex-direction: column; } }

.dropzone {
  flex: 1;
  min-height: 250px;
  border: 1px dashed var(--border-strong);
  border-radius: var(--radius);
  background: #fafbfc;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 14px;
  transition: border-color 0.15s, background 0.15s;
}
.dropzone:hover, .dropzone.dragging { border-color: var(--primary); background: var(--primary-soft); }
.dropzone.filled { padding: 0; overflow: hidden; background: #0f1416; }
.dz-title { font-size: 14px; color: var(--text); }
.dz-sub { margin-top: 6px; font-size: 12px; color: var(--text-3); }
.dz-filled { width: 100%; height: 100%; display: flex; flex-direction: column; }
.dz-filled img { width: 100%; flex: 1; object-fit: contain; min-height: 0; }
.dz-filled video { width: 100%; flex: 1; min-height: 0; object-fit: contain; background: #000; }
.dz-change { padding: 6px; text-align: center; font-size: 12px; color: rgba(255, 255, 255, 0.75); }

.params { width: 260px; flex: 0 0 260px; }
@media (max-width: 720px) { .params { width: 100%; flex: none; } }
.field-row { display: flex; gap: 10px; }
.field-row .field { flex: 1; }

.offline-tip {
  margin-top: 10px;
  padding: 8px 10px;
  font-size: 12px;
  color: var(--medium);
  background: var(--medium-soft);
  border: 1px solid #f0e2c6;
  border-radius: var(--radius);
}

.progress { margin-top: 14px; }
.progress-bar { height: 4px; background: #eef0f2; border-radius: 2px; overflow: hidden; }
.progress-bar span {
  display: block;
  width: 40%;
  height: 100%;
  background: var(--primary);
  animation: move 1.1s linear infinite;
}
@keyframes move {
  0% { transform: translateX(-100%); }
  100% { transform: translateX(260%); }
}
.progress-text { margin-top: 8px; font-size: 12.5px; color: var(--text-2); }

.result-error {
  margin-top: 12px;
  padding: 10px 12px;
  font-size: 12.5px;
  color: var(--high);
  background: var(--high-soft);
  border: 1px solid #f0d7d7;
  border-radius: var(--radius);
}

.legend { display: flex; gap: 12px; font-size: 12px; color: var(--text-2); }
.legend span { display: inline-flex; align-items: center; gap: 5px; }
.dot { width: 8px; height: 8px; border-radius: 2px; display: inline-block; }
.dot-high { background: var(--high); }
.dot-medium { background: var(--medium); }
.dot-low { background: var(--low); }

.meta-row {
  display: flex;
  gap: 20px;
  font-size: 12.5px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f2f4;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
.meta-row > div { display: flex; align-items: center; gap: 6px; }
.meta-row b { font-weight: 600; }

.timeline { margin-bottom: 12px; }
.timeline-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  font-size: 12.5px;
  margin-bottom: 6px;
}
.timeline-head .muted { font-size: 11.5px; }

.canvas-wrap { position: relative; line-height: 0; background: #0f1416; border-radius: 4px; overflow: hidden; }
.canvas-wrap img { width: 100%; display: block; }
.bbox { position: absolute; border: 1.6px solid rgba(255, 255, 255, 0.55); box-sizing: border-box; }
.bbox-label {
  position: absolute;
  left: -1.6px;
  top: -19px;
  padding: 1px 5px;
  font-size: 11px;
  line-height: 16px;
  color: #fff;
  white-space: nowrap;
  background: rgba(24, 32, 38, 0.82);
  border-radius: 2px;
}
.bbox-high { border-color: #e05a5a; }
.bbox-high .bbox-label { background: rgba(178, 59, 59, 0.92); }
.bbox-medium { border-color: #d79a3a; }
.bbox-medium .bbox-label { background: rgba(168, 112, 28, 0.92); }
.bbox-low { border-color: #5b8ec4; }
.bbox-low .bbox-label { background: rgba(58, 110, 165, 0.92); }

.frame-note { margin-top: 8px; font-size: 12px; color: var(--text-3); line-height: 1.6; }

.no-warn {
  margin-top: 12px;
  padding: 10px 12px;
  font-size: 12.5px;
  color: var(--ok);
  background: var(--ok-soft);
  border: 1px solid #d2e8dc;
  border-radius: var(--radius);
}
.result-warn { list-style: none; margin: 12px 0 0; padding: 0; display: flex; flex-direction: column; gap: 8px; }
.result-warn li {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 8px 10px;
  background: #fafbfc;
  border: 1px solid var(--border);
  border-radius: var(--radius);
}
.rw-title { font-size: 12.5px; font-weight: 500; }
.rw-detail { font-size: 12px; color: var(--text-3); margin-top: 2px; line-height: 1.5; }

.file-cell { display: flex; align-items: center; gap: 8px; max-width: 200px; }
.file-cell img { width: 36px; height: 26px; object-fit: cover; border-radius: 3px; border: 1px solid var(--border); }
.file-name { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 12.5px; color: var(--text-2); }
.link-sm { font-size: 12.5px; }
.right { text-align: right; }
</style>
