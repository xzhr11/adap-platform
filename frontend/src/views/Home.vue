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
          <a href="#feature">核心功能</a>
          <a href="#flow">业务流程</a>
          <a href="#tech">技术构成</a>
        </nav>

        <button class="btn btn-primary login-btn" @click="goLogin">登录</button>
      </div>
    </header>

    <!-- 首屏 -->
    <section class="hero" id="intro">
      <div class="wrap hero-grid">
        <div class="hero-text">
          <div class="eyebrow">
            <span class="eyebrow-dot"></span>电动车 · 前视感知与碰撞预警
          </div>
          <h1>把前方的风险<br />提前一秒看见</h1>
          <p class="hero-desc">
            上传一段车载视角的图片或视频，系统自动识别前方车辆、行人、非机动车与交通信号灯，
            估算目标距离与碰撞时间，按高、中、低三级给出预警，并把预警处置过程完整记录下来。
          </p>
          <div class="hero-actions">
            <button class="btn btn-primary btn-lg" @click="goLogin">登录进入系统</button>
            <a class="btn btn-lg" href="#feature">查看核心功能</a>
          </div>
          <div class="hero-metrics">
            <div class="metric">
              <div class="metric-num">8 类</div>
              <div class="metric-label">道路目标识别</div>
            </div>
            <div class="metric">
              <div class="metric-num">三级</div>
              <div class="metric-label">碰撞风险分级</div>
            </div>
            <div class="metric">
              <div class="metric-num">12 帧</div>
              <div class="metric-label">视频抽帧分析</div>
            </div>
          </div>
        </div>

        <div class="hero-visual">
          <figure class="shot">
            <img src="/media/hero-detect.jpg" alt="系统对行车记录仪画面的目标检测结果" />
            <figcaption>
              <div class="cap-line">
                检测画面：多车目标框、置信度与估算距离均由系统实时输出
              </div>
              <div class="cap-warn">
                <span class="tag tag-high">高风险</span>
                <span>前方车辆距离不足：与前车约 3.8 米，按 40 公里／时行驶，碰撞时间约 0.3 秒</span>
              </div>
            </figcaption>
          </figure>
        </div>
      </div>
    </section>

    <!-- 核心功能：左右交替的图文行，不使用图标卡 -->
    <section class="section" id="feature">
      <div class="wrap">
        <div class="section-head">
          <h2>核心功能</h2>
          <p>从一张画面到一条可追溯的预警记录，中间的四件事都由系统完成</p>
        </div>

        <div class="feature-row">
          <figure class="shot">
            <img src="/media/detail.jpg" alt="检测详情页：任务信息、检测画面与关联预警" />
          </figure>
          <div class="feature-text">
            <div class="step-no">功能一</div>
            <h3>一帧画面，读出距离与风险</h3>
            <p>
              检测服务只负责把画面里的目标框出来，距离换算、风险打分、预警文案全部在 Java 后端完成：
              按针孔相机模型把检测框底边换算成纵向距离，再结合本车速度算碰撞时间，给每个目标打出风险分。
            </p>
            <ul class="points">
              <li>输出目标类别、置信度、估算距离、风险分与检测框坐标</li>
              <li>行人、非机动车按绝对距离分级；机动车按碰撞时间分级</li>
              <li>每张图都保留原图与目标明细，随时回看判定依据</li>
            </ul>
          </div>
        </div>

        <div class="feature-row reverse">
          <figure class="shot">
            <img src="/media/monitor.jpg" alt="实时监控页面与预警流" />
          </figure>
          <div class="feature-text">
            <div class="step-no">功能二</div>
            <h3>预警分级推送，不刷屏</h3>
            <p>
              同一帧里常出现七八个同类目标，如果每个都生成预警，页面会瞬间被刷满。系统按类别与等级合并，
              同类同级只保留距离最近的一条；中高风险目标达到三个时，合并为一条“多目标聚集”场景预警。
            </p>
            <ul class="points">
              <li>检测完成即通过实时通道推送，页面顶部弹出风险提示</li>
              <li>管理员接收全平台预警，操作员只接收自己任务的预警</li>
              <li>断线自动重连，连接状态在页面上一眼可见</li>
            </ul>
          </div>
        </div>

        <div class="feature-row">
          <figure class="shot">
            <img src="/media/video-result.jpg" alt="视频抽帧检测结果与风险时间轴" />
          </figure>
          <div class="feature-text">
            <div class="step-no">功能三</div>
            <h3>一段视频，看完整过程的风险曲线</h3>
            <p>
              行车记录仪真正产出的是视频。系统支持直接上传视频，按间隔均匀抽帧批量推理，
              逐帧风险连成一条时间轴，并自动挑出最危险的一帧作为任务封面与详情主画面。
            </p>
            <ul class="points">
              <li>按 0.5 秒、1 秒、2 秒间隔抽帧，最多 12 帧</li>
              <li>风险时间轴标出每一帧的等级与目标数量</li>
              <li>详情页主画面标注取自第几秒，与目标明细口径一致</li>
            </ul>
          </div>
        </div>

        <div class="feature-row reverse">
          <figure class="shot">
            <img src="/media/stats.jpg" alt="统计报表页面" />
          </figure>
          <div class="feature-text">
            <div class="step-no">功能四</div>
            <h3>从预警到处置，再到报表</h3>
            <p>
              预警可以标记处置并填写说明，处置率随任务、目标类别与风险等级一起进入报表；
              前端图表全部来自数据库聚合，没有写死的假数据。
            </p>
            <ul class="points">
              <li>按 7 天、30 天、90 天切换统计区间</li>
              <li>管理员看全平台数据，操作员只统计本人任务</li>
              <li>设备台账记录每条数据由哪台设备采集，可追溯到人</li>
            </ul>
          </div>
        </div>
      </div>
    </section>

    <!-- 业务流程 -->
    <section class="section section-alt" id="flow">
      <div class="wrap">
        <div class="section-head">
          <h2>业务流程</h2>
          <p>一次完整的检测只有四步，每步都有对应的页面和数据留痕</p>
        </div>
        <ol class="flow">
          <li>
            <div class="flow-no">01</div>
            <h3>上传素材</h3>
            <p>选择图片或视频，关联车辆并填写本车速度，用于碰撞时间计算。</p>
          </li>
          <li>
            <div class="flow-no">02</div>
            <h3>目标检测</h3>
            <p>检测服务识别车辆、行人、非机动车与信号灯，返回目标框与置信度。</p>
          </li>
          <li>
            <div class="flow-no">03</div>
            <h3>风险判定</h3>
            <p>换算距离、计算碰撞时间，按三级阈值打风险分并生成预警文案。</p>
          </li>
          <li>
            <div class="flow-no">04</div>
            <h3>预警处置</h3>
            <p>预警实时推送，处置结果与说明入库，统计报表实时更新。</p>
          </li>
        </ol>
      </div>
    </section>

    <!-- 系统简介与技术构成 -->
    <section class="section" id="tech">
      <div class="wrap about-grid">
        <div class="about-text">
          <h2>关于这个系统</h2>
          <p>
            校园与园区里的电动车、观光车行驶速度不高，但视野盲区大、驾驶员以非专业人员为主，
            前方突然出现的行人或静止车辆往往来不及反应。这个系统尝试用一台普通摄像头解决这件事：
            不做自动驾驶，只在风险出现时提前给出提醒，并把每一次提醒记录下来，供事后复盘。
          </p>
          <p>
            系统按职责拆成三段：前端负责操作与展示，后端负责业务规则与数据持久化，检测服务只做画面到目标框。
            好处是模型可以随时替换，测距与分级规则也不用跟着改；所有预警都能回答“距离多少、依据是什么”。
          </p>
          <p class="about-note">
            需要说明的是，单目测距假设地面平坦、目标接地点可见，对坡道与遮挡场景会有偏差；
            模型为通用预训练模型，未针对园区场景微调，夜间与雨雾条件下效果会下降。
          </p>
        </div>

        <div class="tech-card">
          <h3>技术构成</h3>
          <dl>
            <div class="tech-item">
              <dt>前端界面</dt>
              <dd>Vue 3 单页应用，Vite 构建</dd>
            </div>
            <div class="tech-item">
              <dt>后端服务</dt>
              <dd>Spring Boot + Spring MVC + MyBatis</dd>
            </div>
            <div class="tech-item">
              <dt>数据存储</dt>
              <dd>MySQL 关系库，另提供内存库演示配置</dd>
            </div>
            <div class="tech-item">
              <dt>检测服务</dt>
              <dd>Python + YOLOv8n，独立进程，只负责目标框</dd>
            </div>
            <div class="tech-item">
              <dt>实时通道</dt>
              <dd>原生 WebSocket 推送预警，登录令牌鉴权</dd>
            </div>
            <div class="tech-item">
              <dt>权限模型</dt>
              <dd>管理员看全量，操作员只看本人任务与设备</dd>
            </div>
          </dl>
        </div>
      </div>
    </section>

    <!-- 页脚 -->
    <footer class="footer">
      <div class="wrap footer-inner">
        <div class="brand">
          <div class="brand-mark">AD</div>
          <div class="brand-text">
            <div class="brand-title">辅助驾驶感知平台</div>
            <div class="brand-sub">目标检测 · 风险分级 · 预警处置</div>
          </div>
        </div>
        <div class="footer-right">
          <span class="muted">智能系统开发课程作品 · 2026</span>
          <button class="btn btn-sm" @click="goLogin">登录</button>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
function goLogin() {
  router.push('/login')
}
</script>

<style scoped>
.landing {
  background: var(--bg);
  color: var(--text);
}
.wrap {
  max-width: 1160px;
  margin: 0 auto;
  padding: 0 32px;
}

/* 顶部导航 */
.topnav {
  position: sticky;
  top: 0;
  z-index: 30;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border);
}
.nav-inner {
  max-width: 1160px;
  margin: 0 auto;
  padding: 0 32px;
  height: 68px;
  display: flex;
  align-items: center;
  gap: 40px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: var(--primary);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.5px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.brand-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 1.2;
}
.brand-sub {
  font-size: 11px;
  color: var(--text-3);
  line-height: 1.4;
}
.nav-links {
  display: flex;
  gap: 28px;
  margin-left: 8px;
}
.nav-links a {
  font-size: 14px;
  color: var(--text-2);
  text-decoration: none;
  padding: 4px 0;
  border-bottom: 2px solid transparent;
  transition: color 0.15s, border-color 0.15s;
}
.nav-links a:hover {
  color: var(--primary);
  border-bottom-color: var(--primary);
}
.login-btn {
  margin-left: auto;
}

/* 首屏 */
.hero {
  background: var(--bg);
  border-bottom: 1px solid var(--border);
  padding: 72px 0 80px;
  scroll-margin-top: 68px;
}
.hero-grid {
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 56px;
  align-items: center;
}
.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--primary);
  background: var(--primary-soft);
  border-radius: 999px;
  padding: 5px 12px;
}
.eyebrow-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--primary);
}
.hero-text h1 {
  font-size: 44px;
  line-height: 1.28;
  letter-spacing: 0.5px;
  margin: 20px 0 18px;
  font-weight: 700;
}
.hero-desc {
  font-size: 15px;
  line-height: 1.85;
  color: var(--text-2);
  max-width: 500px;
}
.hero-actions {
  display: flex;
  gap: 12px;
  margin: 28px 0 36px;
}
.btn-lg {
  height: 42px;
  padding: 0 22px;
  font-size: 14px;
  border-radius: 8px;
}
.hero-metrics {
  display: flex;
  gap: 0;
  border-top: 1px solid var(--border);
  padding-top: 20px;
  max-width: 460px;
}
.metric {
  flex: 1;
  padding-right: 16px;
}
.metric + .metric {
  border-left: 1px solid var(--border);
  padding-left: 20px;
}
.metric-num {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0.5px;
}
.metric-label {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 2px;
}

.hero,
.section {
  scroll-margin-top: 76px;
}

/* 图片卡片 */
.hero-visual {
  position: relative;
}
.shot {
  margin: 0;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 10px;
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(20, 40, 38, 0.08);
}
.shot img {
  display: block;
  width: 100%;
  height: auto;
}
.shot figcaption {
  font-size: 11px;
  color: var(--text-3);
  padding: 10px 12px;
  border-top: 1px solid var(--border);
  background: #fcfcfd;
}
.cap-line {
  padding-bottom: 8px;
}
.cap-warn {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  border-top: 1px dashed var(--border);
  padding-top: 8px;
  color: var(--text-2);
  line-height: 1.65;
}
.cap-warn .tag {
  flex: none;
}

/* 区块通用 */
.section {
  padding: 76px 0;
  scroll-margin-top: 68px;
}
.section-alt {
  background: #fff;
  border-top: 1px solid var(--border);
  border-bottom: 1px solid var(--border);
}
.section-head {
  margin-bottom: 44px;
}
.section-head h2 {
  font-size: 26px;
  letter-spacing: 0.5px;
}
.section-head p {
  margin-top: 10px;
  font-size: 14px;
  color: var(--text-2);
}

/* 核心功能 */
.feature-row {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 48px;
  align-items: center;
  padding: 34px 0;
}
.feature-row + .feature-row {
  border-top: 1px dashed var(--border);
}
.feature-row.reverse .shot {
  order: 2;
}
.step-no {
  display: inline-block;
  font-size: 12px;
  color: var(--primary);
  background: var(--primary-soft);
  border-radius: 4px;
  padding: 2px 8px;
  margin-bottom: 12px;
}
.feature-text h3 {
  font-size: 20px;
  margin-bottom: 12px;
  letter-spacing: 0.3px;
}
.feature-text p {
  font-size: 14px;
  line-height: 1.85;
  color: var(--text-2);
}
.points {
  margin: 16px 0 0;
  padding-left: 0;
  list-style: none;
}
.points li {
  position: relative;
  padding-left: 16px;
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.9;
}
.points li::before {
  content: '';
  position: absolute;
  left: 3px;
  top: 10px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--primary);
  opacity: 0.7;
}

/* 业务流程 */
.flow {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  counter-reset: none;
}
.flow li {
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 20px;
  box-shadow: 0 1px 2px rgba(21, 41, 40, 0.04);
}
.flow-no {
  font-size: 22px;
  font-weight: 700;
  color: var(--primary);
  opacity: 0.75;
  letter-spacing: 1px;
}
.flow h3 {
  font-size: 15px;
  margin: 10px 0 8px;
}
.flow p {
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.8;
}

/* 关于 */
.about-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 56px;
  align-items: start;
}
.about-text h2 {
  font-size: 26px;
  margin-bottom: 18px;
}
.about-text p {
  font-size: 14px;
  line-height: 1.95;
  color: var(--text-2);
  margin-bottom: 14px;
}
.about-note {
  font-size: 13px;
  color: var(--text-3);
  border-left: 3px solid var(--border-strong);
  padding-left: 12px;
  line-height: 1.85;
}
.tech-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 22px;
}
.tech-card h3 {
  font-size: 16px;
  margin-bottom: 14px;
}
.tech-card dl {
  margin: 0;
}
.tech-item {
  display: flex;
  gap: 16px;
  padding: 10px 0;
  border-top: 1px solid var(--border);
}
.tech-item:first-of-type {
  border-top: none;
}
.tech-item dt {
  width: 76px;
  flex: none;
  font-size: 13px;
  color: var(--text-3);
}
.tech-item dd {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
}

/* 页脚 */
.footer {
  background: #fff;
  border-top: 1px solid var(--border);
  padding: 26px 0;
}
.footer-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.footer-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

@media (max-width: 960px) {
  .nav-links { display: none; }
  .hero-grid,
  .feature-row,
  .about-grid {
    grid-template-columns: 1fr;
  }
  .feature-row.reverse .shot { order: 0; }
  .flow { grid-template-columns: repeat(2, 1fr); }
  .hero-text h1 { font-size: 32px; }
}
</style>
