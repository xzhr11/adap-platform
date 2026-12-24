<template>
  <div class="landing">
    <!-- 顶部导航：只在首页出现，右侧为登录入口 -->
    <header class="topnav">
      <div class="nav-inner">
        <div class="brand">
          <div class="brand-mark">AD</div>
          <div class="brand-text">
            <div class="brand-title">辅助驾驶感知平台</div>
            <div class="brand-sub">电动车 · 目标感知与碰撞预警</div>
          </div>
        </div>

        <nav class="nav-links">
          <a href="#intro">系统简介</a>
          <a href="#scenes">运行场景</a>
          <a href="#feature">核心功能</a>
          <a href="#ai">智能能力</a>
          <a href="#flow">业务流程</a>
        </nav>

        <button class="btn btn-primary login-btn" @click="goLogin">登录</button>
      </div>
    </header>

    <!-- 首屏大图轮播 -->
    <section class="banner" @mouseenter="pause" @mouseleave="play">
      <div class="slides">
        <div v-for="(s, i) in slides" :key="i" class="slide" :class="{ active: i === cur }">
          <img :src="s.img" :alt="s.alt" />
          <div class="slide-mask"></div>
          <div class="slide-text">
            <div class="slide-kicker">{{ s.kicker }}</div>
            <h2>{{ s.title }}</h2>
            <p>{{ s.desc }}</p>
          </div>
        </div>
      </div>

      <button class="arrow prev" aria-label="上一张" @click="prev">‹</button>
      <button class="arrow next" aria-label="下一张" @click="next">›</button>

      <div class="dots">
        <button v-for="(s, i) in slides" :key="i" class="dot" :class="{ on: i === cur }"
                :aria-label="'第' + (i + 1) + '张'" @click="go(i)"></button>
      </div>

    </section>

    <!-- 系统简介 + 三项指标 -->
    <section class="intro" id="intro">
      <div class="wrap intro-inner reveal">
        <div class="intro-text">
          <h2>让一辆普通电动车，长出一双会看的眼睛</h2>
          <p>
            日常生活中，不论是市区、郊外还是校园里的电动车，速度都不算快，可前方随时会出现慢行的行人、
            突然停下的三轮车、并排骑行的外卖车。多数时候不是不想躲，而是没看见。这个系统做的
            就是补上“看见”这一环：把前方的距离和风险算出来，在还来得及的时候提醒一句，并把每次提醒记下来。
          </p>
        </div>
        <div class="intro-metrics">
          <div class="metric">
            <div class="metric-num">8 类</div>
            <div class="metric-label">车辆 · 行人 · 非机动车 · 信号灯</div>
          </div>
          <div class="metric">
            <div class="metric-num">三级</div>
            <div class="metric-label">按距离与碰撞时间划分高、中、低</div>
          </div>
          <div class="metric">
            <div class="metric-num">12 帧</div>
            <div class="metric-label">一段视频里的风险起伏</div>
          </div>
        </div>
      </div>
    </section>

    <!-- 运行场景：主题图来回滚动 -->
    <section class="scenes" id="scenes">
      <div class="wrap section-head reveal">
        <h2>这些就是我们每天要面对的路</h2>
        <p>校园主干道、园区小径、街口斑马线、夜里的非机动车道——系统在这些地方工作</p>
      </div>

      <div class="marquee-row reveal">
        <div class="track">
          <div v-for="(m, i) in rowA" :key="'a' + i" class="cell">
            <figure class="shot-card">
              <img :src="m.img" :alt="m.alt" />
              <figcaption>{{ m.cap }}</figcaption>
            </figure>
          </div>
        </div>
      </div>

      <div class="marquee-row reverse reveal">
        <div class="track">
          <div v-for="(m, i) in rowB" :key="'b' + i" class="cell">
            <figure class="shot-card">
              <img :src="m.img" :alt="m.alt" />
              <figcaption>{{ m.cap }}</figcaption>
            </figure>
          </div>
        </div>
      </div>
    </section>

    <!-- 核心功能：四张卡片，逐张浮现 -->
    <section class="section" id="feature">
      <div class="wrap">
        <div class="section-head reveal">
          <h2>核心功能</h2>
          <p>从一帧画面到一条可追溯的预警，中间这四件事都由系统替你做</p>
        </div>

        <div class="feature-grid">
          <article v-for="(f, i) in features" :key="f.title" class="feature-card reveal" :style="{ '--i': i }">
            <div class="feature-top">
              <span class="feature-no">{{ f.no }}</span>
              <span class="feature-tag">{{ f.tag }}</span>
            </div>
            <h3>{{ f.title }}</h3>
            <p>{{ f.desc }}</p>
            <ul>
              <li v-for="p in f.points" :key="p">{{ p }}</li>
            </ul>
          </article>
        </div>
      </div>
    </section>

    <!-- 智能能力：大模型 API 接入 -->
    <section class="section ai-sec" id="ai">
      <div class="wrap">
        <div class="section-head reveal">
          <div class="ai-badge"><span class="ai-dot"></span>已接入大模型 API · 智谱 GLM-4.5-Flash</div>
          <h2>规则负责定级，模型负责把话说清</h2>
          <p>
            距离与风险等级仍由写死的阈值判定，模型不参与定级。它只做四件规则做不好的事：把一条预警翻译成能直接执行的动作、把一句日常问法拆成一次数据库查询、按当前账号的状态给跟进提示、把最近三周的趋势往后推七天。每次调用都在界面上标出用的是哪个模型；模型限流或没有 Key 时自动退回规则模板，页面不会空着。
          </p>
        </div>

        <div class="ai-list">
          <article v-for="(a, i) in aiItems" :key="a.title" class="ai-item reveal" :style="{ '--i': i }">
            <div class="ai-item-head">
              <span class="ai-no">{{ a.no }}</span>
              <h3>{{ a.title }}</h3>
            </div>
            <p>{{ a.desc }}</p>
            <div class="ai-where">{{ a.where }}</div>
          </article>
        </div>
      </div>
    </section>

    <!-- 业务流程 -->
    <section class="section section-alt" id="flow">
      <div class="wrap">
        <div class="section-head reveal">
          <h2>业务流程</h2>
          <p>一次完整的检测只有四步，每一步都落在具体页面上，事后都能翻回来</p>
        </div>

        <ol class="flow">
          <li v-for="(s, i) in steps" :key="s.no" class="reveal" :style="{ '--i': i }">
            <div class="flow-no">{{ s.no }}</div>
            <h3>{{ s.title }}</h3>
            <p>{{ s.desc }}</p>
          </li>
        </ol>
      </div>
    </section>

    <!-- 结尾入口 -->
    <section class="cta">
      <div class="wrap cta-inner reveal">
        <h2>前方那一秒，值得提前看见</h2>
        <p>登录后即可上传图片或视频，看到系统给出的距离、等级与处置建议。</p>
        <button class="btn cta-btn" @click="goLogin">登录进入系统</button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

/* ---------- 首屏轮播 ---------- */
const slides = [
  {
    img: '/media/theme/b1.jpg',
    alt: '清晨城市道路上骑行电动自行车的人',
    kicker: '清晨 · 城市道路',
    title: '前方突然出现的，往往来不及刹车',
    desc: '电动车速度不高，可留给人的反应时间常常不到一秒。系统用一台普通摄像头，把这段路重新看一遍。',
  },
  {
    img: '/media/theme/b2.jpg',
    alt: '车载视角：前方车流与斑马线上的行人',
    kicker: '行车视角 · 车流与行人',
    title: '一台摄像头，替你一直盯着前面',
    desc: '识别车辆、行人、非机动车与信号灯，估算距离与碰撞时间，把风险等级标在画面上。',
  },
  {
    img: '/media/theme/b3.jpg',
    alt: '傍晚路口等待信号灯的电动车骑行者',
    kicker: '傍晚 · 路口等待',
    title: '每一次提醒，都留成能翻回来的记录',
    desc: '谁在什么时候开的哪台车、前方多远有风险、后来怎么处理，都能一条条翻回来。',
  },
]
const cur = ref(0)
let timer = null

function go(i) {
  cur.value = (i + slides.length) % slides.length
}
function next() {
  go(cur.value + 1)
}
function prev() {
  go(cur.value - 1)
}
function play() {
  pause()
  timer = setInterval(next, 5200)
}
function pause() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

/* ---------- 场景图跑马灯 ---------- */
const shots = [
  { img: '/media/theme/m4.jpg', alt: '树荫下骑行电动自行车的背影', cap: '园区小径 · 骑行' },
  { img: '/media/theme/m2.jpg', alt: '斑马线上过街的行人', cap: '斑马线 · 行人过街' },
  { img: '/media/theme/m3.jpg', alt: '路口亮起的红色信号灯', cap: '路口 · 信号灯' },
  { img: '/media/theme/m6.jpg', alt: '俯视城市十字路口的车流与行人', cap: '十字路口 · 俯视' },
  { img: '/media/theme/m5.jpg', alt: '夜色中电动车与汽车的尾灯', cap: '夜间 · 尾灯与车流' },
  { img: '/media/theme/m1.jpg', alt: '骑行第一人称视角的车把与前方车流', cap: '非机动车道 · 第一人称' },
]
// 每行重复两遍，配合 -50% 位移实现无缝循环
const rowA = [...shots, ...shots]
const rowB = [...shots.slice().reverse(), ...shots.slice().reverse()]

/* ---------- 文案 ---------- */
const features = [
  {
    no: '01',
    tag: '一帧画面',
    title: '把距离和风险标在画面上',
    desc: '检测完不只是画个框：每个目标都带置信度、估算距离和风险分，高风险的红框一眼就能找到。',
    points: ['按针孔相机模型把框底换算成纵向距离', '行人、非机动车按绝对距离分级，机动车按碰撞时间分级', '原图与目标明细一起留档，判定依据可复查'],
  },
  {
    no: '02',
    tag: '分级推送',
    title: '预警不刷屏，只在该响的时候响',
    desc: '同一帧里出现七八个目标时，逐条推送只会让人关掉页面。系统按类别和等级合并，只留真正该看的那几条。',
    points: ['同类同级只保留距离最近的一条', '中高风险凑够三条，合并成一条“多目标聚集”', '检测完成即通过实时通道推送，断线自动重连'],
  },
  {
    no: '03',
    tag: '一段视频',
    title: '看完整段路的风险起伏',
    desc: '行车记录仪拍的是视频而不是照片。按秒抽帧逐帧判定，风险高低连成一条曲线，最危险的那一帧自动成为封面。',
    points: ['支持 0.5 秒、1 秒、2 秒间隔抽帧，最多 12 帧', '风险时间轴标出每一帧的等级与目标数量', '详情页写明“这一帧取自第几秒”，与明细对得上'],
  },
  {
    no: '04',
    tag: '闭环留痕',
    title: '从预警到处置，再到报表',
    desc: '预警可以标记处置并填写说明，处置结果随任务、类别、等级一起进入报表。图表全部来自数据库聚合，没有写死的假数据。',
    points: ['按 7 天、30 天、90 天切换统计区间', '管理员看全平台，普通用户只看本人任务', '设备台账记下每条数据由哪台设备采集'],
  },
]

/* ---------- 智能能力 ---------- */
const aiItems = [
  {
    no: '01',
    title: '把预警翻译成能直接做的三件事',
    desc: '打开一条预警点「生成建议」，模型读这条预警的类型、等级、判据、触发目标与本车距离，给出三条可执行动作——减速到多少、要不要保持车道、要不要准备刹车。结论写进这条预警，下次打开还在，处置时一键填入。',
    where: '出现在：预警处置弹窗',
  },
  {
    no: '02',
    title: '用日常说法问一句，数字从库里取',
    desc: '「最近 7 天哪种预警最多」「近 30 天处置率多少」这样问就行。模型只负责把问题拆成一个指标加一个时间范围，真正的统计全部交给数据库，回答下方同时列出这次用到的数据依据，避免模型编数字。',
    where: '出现在：工作台 · 自然语言问数',
  },
  {
    no: '03',
    title: '按这个账号的状态给跟进提示',
    desc: '还有多少条预警没处置、最近一次检测的是哪台车、近一个月哪类目标最容易触发预警——三条提示跟着账号的数据走，每条都能点进去；管理员看到的是管理视角，普通用户看到的是本人视角。',
    where: '出现在：工作台 · 个性化建议',
  },
  {
    no: '04',
    title: '把预警量的走势往后推七天',
    desc: '取最近三周的每日预警数拟合趋势，外推未来七天，并用残差算出 95% 的区间上下界。数值来自数据库真实聚合，用来判断接下来要不要加人巡检，而不是画一条好看的线。',
    where: '出现在：统计报表 · 预警量走势预测',
  },
]

const steps = [
  { no: '01', title: '上传素材', desc: '图片或视频都行，选好关联车辆，填一个本车速度，用于后面的碰撞时间计算。' },
  { no: '02', title: '目标检测', desc: '模型只负责把画面里的目标框出来，返回类别、置信度与位置，不做业务判断。' },
  { no: '03', title: '风险判定', desc: '后端换算距离、算碰撞时间，按三级阈值打分，并生成一句人看得懂的预警文案。' },
  { no: '04', title: '预警处置', desc: '预警实时推到页面，处置说明入库，工作台与报表随之更新，形成可追溯的闭环。' },
]

function goLogin() {
  router.push({ name: 'login' })
}

/* ---------- 滚动浮现 ---------- */
let io = null

onMounted(() => {
  play()
  if (!('IntersectionObserver' in window)) {
    document.querySelectorAll('.reveal').forEach((el) => el.classList.add('in'))
    return
  }
  io = new IntersectionObserver(
    (entries) => {
      entries.forEach((e) => {
        if (e.isIntersecting) {
          e.target.classList.add('in')
          io.unobserve(e.target)
        }
      })
    },
    { threshold: 0.12, rootMargin: '0px 0px -60px 0px' }
  )
  document.querySelectorAll('.reveal').forEach((el) => io.observe(el))
})

onBeforeUnmount(() => {
  pause()
  if (io) io.disconnect()
})
</script>

<style scoped>
.landing {
  background: var(--bg);
  color: var(--text);
}

/* ---------- 顶部导航 ---------- */
.topnav {
  position: sticky;
  top: 0;
  z-index: 30;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: saturate(180%) blur(8px);
  border-bottom: 1px solid var(--border);
}
.nav-inner {
  max-width: 1200px;
  margin: 0 auto;
  height: 68px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  gap: 32px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}
.brand-mark {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: var(--primary);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.5px;
}
.brand-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 1.3;
}
.brand-sub {
  font-size: 11.5px;
  color: var(--text-3);
  margin-top: 1px;
}
.nav-links {
  display: flex;
  gap: 26px;
  margin-left: 12px;
}
.nav-links a {
  position: relative;
  font-size: 14px;
  color: var(--text-2);
  text-decoration: none;
  padding: 6px 0;
}
.nav-links a::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 2px;
  background: var(--primary);
  transform: scaleX(0);
  transition: transform 0.25s ease;
}
.nav-links a:hover {
  color: var(--primary);
}
.nav-links a:hover::after {
  transform: scaleX(1);
}
.login-btn {
  margin-left: auto;
  flex: none;
}

/* ---------- 轮播 ---------- */
.banner {
  position: relative;
  height: 460px;
  overflow: hidden;
  background: #dde5e3;
}
.slides {
  position: absolute;
  inset: 0;
}
.slide {
  position: absolute;
  inset: 0;
  opacity: 0;
  transition: opacity 0.9s ease;
  pointer-events: none;
}
.slide.active {
  opacity: 1;
  pointer-events: auto;
}
.slide img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transform: scale(1.02);
  transition: transform 7s linear;
}
.slide.active img {
  transform: scale(1.08);
}
.slide-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(10, 30, 28, 0.82) 0%, rgba(10, 30, 28, 0.62) 40%, rgba(10, 30, 28, 0.22) 68%, rgba(10, 30, 28, 0.05) 88%),
    linear-gradient(0deg, rgba(8, 24, 22, 0.5) 0%, rgba(8, 24, 22, 0.12) 42%, rgba(8, 24, 22, 0) 62%);
}
.slide-text {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 74px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
  color: #fff;
}
.slide-kicker {
  display: inline-block;
  font-size: 12.5px;
  letter-spacing: 1px;
  color: #d7e7e4;
  border-left: 2px solid #7fb8b2;
  padding-left: 8px;
  margin-bottom: 14px;
}
.slide-text h2 {
  font-size: 34px;
  line-height: 1.35;
  font-weight: 600;
  margin-bottom: 12px;
  max-width: 600px;
  color: #fff;
  text-shadow: 0 2px 18px rgba(0, 0, 0, 0.4);
}
.slide-text p {
  font-size: 14.5px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.9);
  max-width: 570px;
  text-shadow: 0 1px 10px rgba(0, 0, 0, 0.35);
}
.arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 40px;
  height: 40px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  background: rgba(18, 40, 38, 0.25);
  color: #fff;
  border-radius: 50%;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.2s ease, border-color 0.2s ease;
}
.arrow:hover {
  background: rgba(18, 40, 38, 0.55);
  border-color: rgba(255, 255, 255, 0.7);
}
.arrow.prev {
  left: 28px;
}
.arrow.next {
  right: 28px;
}
.dots {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 26px;
  display: flex;
  justify-content: center;
  gap: 9px;
}
.dot {
  width: 8px;
  height: 8px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.45);
  cursor: pointer;
  transition: width 0.25s ease, background 0.25s ease;
}
.dot.on {
  width: 22px;
  border-radius: 4px;
  background: #fff;
}
/* ---------- 通用区块 ---------- */
.wrap {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}
.section {
  padding: 76px 0;
}
.section-alt {
  background: #eef1f3;
}
.section-head {
  margin-bottom: 40px;
}
.section-head h2 {
  font-size: 28px;
  margin-bottom: 12px;
}
.section-head p {
  font-size: 14px;
  color: var(--text-2);
  line-height: 1.85;
  max-width: 680px;
}

/* ---------- 简介 ---------- */
.intro {
  background: #fff;
  padding: 56px 0;
  border-bottom: 1px solid var(--border);
}
.intro-inner {
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 56px;
  align-items: center;
}
.intro-text h2 {
  font-size: 26px;
  line-height: 1.5;
  margin-bottom: 16px;
}
.intro-text p {
  font-size: 14px;
  line-height: 2;
  color: var(--text-2);
}
.intro-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}
.metric {
  padding: 18px 16px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: #fafbfb;
}
.metric-num {
  font-size: 22px;
  font-weight: 700;
  color: var(--primary);
}
.metric-label {
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-3);
}

/* ---------- 跑马灯 ---------- */
.scenes {
  padding: 76px 0 68px;
  overflow: hidden;
}
.marquee-row {
  margin-bottom: 16px;
  overflow: hidden;
  -webkit-mask-image: linear-gradient(90deg, transparent 0, #000 6%, #000 94%, transparent 100%);
  mask-image: linear-gradient(90deg, transparent 0, #000 6%, #000 94%, transparent 100%);
}
.track {
  display: flex;
  width: max-content;
  animation: slide-left 44s linear infinite;
  will-change: transform;
}
.marquee-row.reverse .track {
  animation: slide-left 54s linear infinite reverse;
}
.marquee-row:hover .track {
  animation-play-state: paused;
}
@keyframes slide-left {
  from {
    transform: translateX(0);
  }
  to {
    transform: translateX(-50%);
  }
}
.cell {
  padding-right: 16px;
  flex: none;
}
.shot-card {
  position: relative;
  width: 300px;
  height: 200px;
  margin: 0;
  border-radius: 10px;
  overflow: hidden;
  background: #dfe4e6;
}
.shot-card img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.6s ease;
}
.shot-card:hover img {
  transform: scale(1.06);
}
.shot-card figcaption {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 22px 12px 9px;
  font-size: 12px;
  color: #fff;
  background: linear-gradient(0deg, rgba(10, 26, 24, 0.72), rgba(10, 26, 24, 0));
}

/* ---------- 核心功能 ---------- */
/* 智能能力 */
.ai-sec {
  background: linear-gradient(180deg, rgba(31, 111, 107, 0.07), rgba(31, 111, 107, 0.015));
  border-top: 1px solid rgba(31, 111, 107, 0.16);
  border-bottom: 1px solid rgba(31, 111, 107, 0.16);
}
.ai-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 30px;
  padding: 0 14px;
  margin-bottom: 16px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid rgba(31, 111, 107, 0.3);
  color: var(--primary);
  font-size: 12.5px;
}
.ai-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--primary);
}
.ai-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 18px;
}
.ai-item {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 22px 24px 18px;
}
.ai-item-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 10px;
}
.ai-no {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary);
  letter-spacing: 0.5px;
}
.ai-item h3 {
  font-size: 16.5px;
  line-height: 1.45;
}
.ai-item p {
  font-size: 13.5px;
  color: var(--text-2);
  line-height: 1.85;
}
.ai-where {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  font-size: 12px;
  color: #8a949e;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}
.feature-card {
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 26px 26px 24px;
  transition: transform 0.35s ease, box-shadow 0.35s ease, border-color 0.35s ease;
}
.feature-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 28px rgba(20, 40, 38, 0.08);
  border-color: #cddad9;
}
.feature-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.feature-no {
  font-size: 13px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 1px;
}
.feature-tag {
  font-size: 11.5px;
  color: var(--primary);
  background: var(--primary-soft);
  border-radius: 4px;
  padding: 3px 8px;
}
.feature-card h3 {
  font-size: 18px;
  margin-bottom: 10px;
}
.feature-card > p {
  font-size: 13.5px;
  line-height: 1.9;
  color: var(--text-2);
  margin-bottom: 14px;
}
.feature-card ul {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 7px;
}
.feature-card li {
  position: relative;
  padding-left: 14px;
  font-size: 12.5px;
  color: var(--text-3);
  line-height: 1.7;
}
.feature-card li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 9px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--primary);
  opacity: 0.6;
}

/* ---------- 业务流程 ---------- */
.flow {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  counter-reset: none;
}
.flow li {
  position: relative;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 22px 20px;
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}
.flow li:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 24px rgba(20, 40, 38, 0.07);
}
.flow-no {
  font-size: 20px;
  font-weight: 700;
  color: var(--primary);
  letter-spacing: 1px;
}
.flow h3 {
  font-size: 15.5px;
  margin: 10px 0 8px;
}
.flow p {
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.85;
}

/* ---------- 结尾入口 ---------- */
.cta {
  background: #17544f;
  padding: 68px 0;
  text-align: center;
}
.cta-inner h2 {
  font-size: 28px;
  color: #fff;
  margin-bottom: 12px;
}
.cta-inner p {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.78);
  margin-bottom: 26px;
}
.cta-btn {
  background: #fff;
  color: #17544f;
  border-color: #fff;
  padding: 0 26px;
  height: 42px;
  font-weight: 600;
}
.cta-btn:hover {
  background: #eaf3f2;
  border-color: #eaf3f2;
  color: #17544f;
}

/* ---------- 滚动浮现 ---------- */
.reveal {
  opacity: 0;
  transform: translateY(26px);
  transition: opacity 0.7s ease, transform 0.7s cubic-bezier(0.22, 0.61, 0.36, 1);
  transition-delay: calc(var(--i, 0) * 90ms);
}
.reveal.in {
  opacity: 1;
  transform: none;
}

/* 锚点定位留出导航高度 */
.intro,
.scenes,
.section {
  scroll-margin-top: 74px;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1024px) {
  .intro-inner {
    grid-template-columns: 1fr;
    gap: 28px;
  }
  .feature-grid {
    grid-template-columns: 1fr;
  }
  .flow {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 900px) {
  .ai-list {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 720px) {
  .nav-links {
    display: none;
  }
  .banner {
    height: 400px;
  }
  .slide-text h2 {
    font-size: 24px;
  }
  .slide-text p {
    font-size: 13px;
  }
  .arrow {
    display: none;
  }
  .section,
  .scenes {
    padding: 52px 0;
  }
  .intro-metrics {
    grid-template-columns: 1fr;
  }
  .flow {
    grid-template-columns: 1fr;
  }
  .shot-card {
    width: 240px;
    height: 160px;
  }
  .cta-inner h2 {
    font-size: 22px;
  }
}
</style>
