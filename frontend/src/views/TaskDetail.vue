<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">检测详情<span v-if="task" class="muted" style="font-size: 13px; font-weight: 400"> #{{ task.id }}</span></h2>
        <p class="page-desc">记录本次检测的目标明细、风险判定依据与关联预警</p>
      </div>
      <div class="head-actions">
        <router-link :to="{ name: 'detect' }" class="btn">返回检测中心</router-link>
      </div>
    </div>

    <div v-if="loading" class="card"><div class="loading">加载中…</div></div>

    <div v-else-if="!task" class="card">
      <div class="empty">
        <div class="empty-title">任务不存在或无权查看</div>
        <div>普通操作员只能查看自己提交的检测任务</div>
      </div>
    </div>

    <template v-else>
      <div class="card" style="margin-bottom: 16px">
        <div class="card-body">
          <div class="meta-grid">
            <div><span>原始文件</span><b>{{ task.sourceName }}</b></div>
            <div><span>素材类型</span><b>{{ task.mediaType === 'VIDEO' ? '视频抽帧' : '单帧图片' }}</b></div>
            <div v-if="task.mediaType === 'VIDEO'"><span>视频时长</span><b>{{ (task.durationMs / 1000).toFixed(1) }} s</b></div>
            <div v-if="task.mediaType === 'VIDEO'"><span>抽帧 / 最危险帧</span><b>{{ task.frameCount }} 帧 / {{ (task.worstTimeMs / 1000).toFixed(1) }} s</b></div>
            <div><span>关联车辆</span><b>{{ task.plateNo || '未关联' }}</b></div>
            <div><span>提交人</span><b>{{ task.userName || '-' }}</b></div>
            <div><span>本车速度</span><b>{{ task.ownSpeed }} km/h</b></div>
            <div><span>图像尺寸</span><b>{{ task.imageWidth }} × {{ task.imageHeight }}</b></div>
            <div><span>推理耗时</span><b>{{ task.costMs }} ms</b></div>
            <div><span>检出目标</span><b>{{ task.objectCount }} 个</b></div>
            <div><span>最高风险</span><LevelTag :level="task.riskLevel" /></div>
            <div><span>提交时间</span><b>{{ task.createTime }}</b></div>
            <div><span>任务状态</span>
              <span class="tag" :class="task.status === 'DONE' ? 'tag-ok' : 'tag-high'">
                {{ task.status === 'DONE' ? '已完成' : '失败' }}
              </span>
            </div>
          </div>
          <div v-if="task.errorMsg" class="err-box">{{ task.errorMsg }}</div>
        </div>
      </div>

      <div v-if="frames.length" class="card" style="margin-bottom: 16px">
        <div class="card-head">
          <div class="card-title">
            风险时间轴
            <span class="card-sub">共 {{ frames.length }} 个抽样帧，标红点为风险最高的一帧</span>
          </div>
        </div>
        <div class="card-body">
          <Chart :option="timelineOption" :height="190" />
          <div class="hint">
            每点为该抽样帧的最高风险分：85 分以上为高风险、60-84 分为中风险、30-59 分为低风险。
            视频按上传时设定的间隔抽帧，帧数上限 12。
          </div>
        </div>
      </div>

      <div class="grid detail-grid">
        <div class="card">
          <div class="card-head">
            <div class="card-title">
              {{ task.mediaType === 'VIDEO' ? '最危险帧画面' : '检测画面' }}
            </div>
            <div class="legend">
              <span><i class="dot dot-high"></i>高风险</span>
              <span><i class="dot dot-medium"></i>中风险</span>
              <span><i class="dot dot-low"></i>低风险</span>
              <span><i class="dot dot-none"></i>未分级</span>
            </div>
          </div>
          <div class="card-body">
            <div class="canvas-wrap">
              <img :src="'/uploads/' + task.imagePath" alt="检测图片" />
              <div v-for="(obj, index) in objects" :key="index" class="bbox"
                   :class="'bbox-' + (obj.riskLevel || 'none').toLowerCase()"
                   :style="boxStyle(obj)">
                <span class="bbox-label">{{ obj.labelCn }} {{ (obj.confidence * 100).toFixed(0) }}%<template v-if="obj.distanceM"> · {{ obj.distanceM }}m</template></span>
              </div>
            </div>
            <div v-if="task.mediaType === 'VIDEO'" class="hint">
              画面取自视频第 {{ (task.worstTimeMs / 1000).toFixed(1) }} 秒，是本段视频中风险分最高的一帧；
              下方目标明细与右侧预警均对应这一帧。
            </div>
            <div class="hint">
              测距采用单目几何模型（焦距与相机高度可在 application.yml 中重新标定），
              对近距离、目标底边清晰的场景较准确，远距离与遮挡场景仅作风险参考。
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head">
            <div class="card-title">关联预警<span class="card-sub">{{ warnings.length }} 条</span></div>
          </div>
          <div class="card-body tight">
            <div v-if="!warnings.length" class="empty">
              <div class="empty-title">本次检测未触发预警</div>
              <div>所有目标均处于安全阈值之外</div>
            </div>
            <ul v-else class="warn-list">
              <li v-for="w in warnings" :key="w.id">
                <div class="warn-head">
                  <LevelTag :level="w.level" />
                  <span class="warn-title">{{ w.title }}</span>
                  <span class="tag" :class="w.handled ? 'tag-ok' : 'tag-gray'">{{ w.handled ? '已处置' : '待处置' }}</span>
                </div>
                <div class="warn-detail">{{ w.detail }}</div>
                <div class="warn-foot">
                  <span class="muted">{{ w.objectLabel }}<template v-if="w.distanceM"> · {{ w.distanceM }} m</template> · {{ w.createTime }}</span>
                </div>
              </li>
            </ul>
          </div>
        </div>
      </div>

      <div class="card" style="margin-top: 16px">
        <div class="card-head">
          <div class="card-title">目标明细<span class="card-sub">按风险分从高到低</span></div>
        </div>
        <div class="card-body tight">
          <div v-if="!objects.length" class="empty">本帧未检出道路相关目标</div>
          <table v-else class="data">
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
              <tr v-for="obj in objects" :key="obj.id">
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
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import LevelTag from '../components/LevelTag.vue'
import Chart from '../components/Chart.vue'
import { detectionApi } from '../api'
import { riskTimelineOption } from '../utils/timeline'

const route = useRoute()
const loading = ref(true)
const task = ref(null)
const objects = ref([])
const warnings = ref([])
const frames = ref([])

const timelineOption = computed(() => riskTimelineOption(frames.value))

function boxStyle(obj) {
  const width = task.value.imageWidth || 1
  const height = task.value.imageHeight || 1
  return {
    left: (obj.bboxX / width) * 100 + '%',
    top: (obj.bboxY / height) * 100 + '%',
    width: (obj.bboxW / width) * 100 + '%',
    height: (obj.bboxH / height) * 100 + '%'
  }
}

onMounted(async () => {
  try {
    const data = await detectionApi.detail(route.params.id)
    task.value = data.task
    objects.value = data.objects
    warnings.value = data.warnings
    frames.value = data.frames || []
  } catch (e) {
    task.value = null
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.head-actions { display: flex; gap: 10px; }
.meta-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px 20px;
}
@media (max-width: 1180px) { .meta-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
.meta-grid > div { display: flex; flex-direction: column; gap: 4px; font-size: 12.5px; }
.meta-grid span { color: var(--text-3); }
.meta-grid b { font-weight: 500; font-size: 13px; }

.detail-grid { grid-template-columns: minmax(0, 1.25fr) minmax(0, 1fr); }
@media (max-width: 1100px) { .detail-grid { grid-template-columns: minmax(0, 1fr); } }

.canvas-wrap { position: relative; line-height: 0; background: #0f1416; border-radius: 4px; overflow: hidden; }
.canvas-wrap img { width: 100%; display: block; }
.bbox { position: absolute; border: 1.6px solid rgba(255, 255, 255, 0.5); box-sizing: border-box; }
.bbox-label {
  position: absolute; left: -1.6px; top: -19px;
  padding: 1px 5px; font-size: 11px; line-height: 16px;
  color: #fff; white-space: nowrap; border-radius: 2px;
  background: rgba(24, 32, 38, 0.82);
}
.bbox-high { border-color: #e05a5a; }
.bbox-high .bbox-label { background: rgba(178, 59, 59, 0.92); }
.bbox-medium { border-color: #d79a3a; }
.bbox-medium .bbox-label { background: rgba(168, 112, 28, 0.92); }
.bbox-low { border-color: #5b8ec4; }
.bbox-low .bbox-label { background: rgba(58, 110, 165, 0.92); }
.bbox-none { border-color: rgba(255, 255, 255, 0.45); }

.legend { display: flex; gap: 12px; font-size: 12px; color: var(--text-2); }
.legend span { display: inline-flex; align-items: center; gap: 5px; }
.dot { width: 8px; height: 8px; border-radius: 2px; display: inline-block; }
.dot-high { background: var(--high); }
.dot-medium { background: var(--medium); }
.dot-low { background: var(--low); }
.dot-none { background: #b9c0c7; }

.hint { margin-top: 10px; font-size: 12px; color: var(--text-3); line-height: 1.6; }
.err-box {
  margin-top: 12px; padding: 8px 10px; font-size: 12.5px;
  color: var(--high); background: var(--high-soft);
  border: 1px solid #f0d7d7; border-radius: var(--radius);
}

.warn-list { list-style: none; margin: 0; padding: 0; }
.warn-list li { padding: 12px 16px; border-bottom: 1px solid #f0f2f4; }
.warn-list li:last-child { border-bottom: none; }
.warn-head { display: flex; align-items: center; gap: 8px; }
.warn-title { font-size: 13px; font-weight: 500; flex: 1; }
.warn-detail { margin-top: 6px; font-size: 12.5px; color: var(--text-2); line-height: 1.6; }
.warn-foot { margin-top: 6px; font-size: 12px; }
</style>
