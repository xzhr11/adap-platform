# 电动车辅助驾驶感知与预警平台

《智能系统开发》期末大作业 · 基于 YOLOv8 与单目测距的前方目标感知、碰撞分级预警与处置闭环系统。

Git 仓库：https://github.com/xzhr11/adap-platform

---

## 一、基本信息与开发模式申报

| 项目 | 内容 |
| --- | --- |
| 姓名 | 徐展荣 |
| 学号 | 241411040037 |
| 班级 | 24智能本02 |
| 作品名称 | 电动车辅助驾驶感知与预警平台 |
| 申报轨道 | **轨道 B：AI 辅助开发** |
| 后端技术栈 | Spring Boot 2.7.18 + Spring MVC + MyBatis 2.3.1 + MySQL 8 |
| 前端技术栈 | Vue 3 + Vue Router 4 + axios + ECharts 5 + Vite 5 |
| 感知能力 | Python Flask + Ultralytics YOLOv8n（PyTorch，支持 CUDA / Apple MPS） |
| 智能能力 | 智谱 GLM-4.5-Flash（OpenAI 兼容接口，免费档）+ 规则引擎兜底 |
| Git 仓库地址 | https://github.com/xzhr11/adap-platform |

**开发模式申报说明**：本作品的代码由 AI 辅助生成，本人负责需求定义、算法规则设计、风险阈值的反复调参、页面布局与文案打磨、联调排错与文档撰写。系统在数据库设计、测距与分级规则的合理性、预警去重策略、界面信息密度等方面均经过人工调整，不属于“一句提示词直出”的毛坯系统。大模型能力（智谱 GLM）的接口选型、提示词结构、关闭思考与限流重试、防止模型编造数字的方案也由本人设计并逐项联调。若有幸被抽查答辩，本人可以逐段讲解 `DetectionServiceImpl`、`RiskEngine`、`AiServiceImpl` 与前端 `Detect.vue` 的实现思路与调参依据。

---

## 二、系统概述与创意亮点

### 2.1 系统定位

园区、校园、厂区里大量使用电动巡逻车、观光车、低速物流车。这类车辆通常没有毫米波雷达或激光雷达，但车上往往已经装了行车记录仪。本系统要解决的问题是：**用一台普通摄像头拍到的单帧画面，判断前方有哪些目标、离本车大约多远、是否存在碰撞风险，并把预警变成可追踪、可处置、可统计的业务记录。**

系统不追求实车部署，而是把“感知—判定—处置—复盘”这条链路完整地做成一个可运行的后端业务系统，其中感知部分用独立的 Python 模型服务承担，业务部分全部落在 Java 侧。

### 2.2 核心业务流程

```
登录 → 车辆档案维护 → 提交检测（上传车载视角图片/视频 + 关联车辆 + 本车速度）
     → YOLOv8 识别目标（车辆 / 行人 / 非机动车 / 信号灯）；视频按间隔抽帧逐帧识别
     → 单目几何测距 → 类别阈值 + TTC 双通道分级 → 生成预警（去重、限流）
     → 视频任务额外汇总逐帧得分，绘制风险时间轴并定位最危险帧
     → 预警同时通过 WebSocket 实时推送到页面（顶部提示 + 监控页预警流）
     → 预警管理（筛选、查看依据、填写处置说明，形成闭环）
     → 工作台 / 统计报表（按天趋势、类别分布、风险等级分布、处置率）
```

### 2.3 主要亮点

1. **检测与业务解耦**。Python 服务只做“图 → 检测框”，不承担任何业务判断；测距、分级、预警文案、去重、限流全部由 Java 侧的 `RiskEngine` 与 `DetectionServiceImpl` 完成。好处是模型可以随时替换（YOLOv8n → YOLOv8s / 自训练模型），业务规则不受影响。
2. **可解释的风险模型，而不是黑盒打分**。先用针孔相机模型把检测框底边换算成纵向距离，再按目标类别走两套规则：弱势交通参与者（行人、非机动车、摩托车）以绝对距离分级；机动车在有本车速度时用 TTC（碰撞时间）分级，静止或低速时退化为距离分级。每条预警的 `detail` 字段直接写出“距离多少米、TTC 多少秒、为什么这样判”，处置人员看得懂依据。
3. **预警去重与限流**（真实业务里最容易被忽略的一环）。同一帧里常出现七八个同类目标，如果每个目标都生成一条预警，页面会被瞬间刷屏。系统用 `label + level` 作为池的 key，同类同级只保留距离最近的一条；再额外检测“多目标聚集”（中高风险目标 ≥ 3 个）合并成一条场景预警；最终按等级与距离排序，最多保留 6 条。
4. **业务闭环与可追溯**。每次检测都留存原图、目标明细（置信度、估算距离、风险分、检测框坐标）和耗时；预警可以标记处置并写下处置说明；报表按天汇总任务数、预警数、处置率与类别分布，全部来自数据库真实聚合，没有写死的假图表。
5. **权限与界面对齐**。JWT 无状态鉴权 + 拦截器统一校验；管理员看全量数据、可管理用户/车辆/全部设备，普通用户的检测任务、预警、设备、统计报表全部只覆盖本人，菜单里也不出现车辆档案与用户管理（直接输网址会被守卫拦回工作台）；越权访问统一返回 403 而不是静默返回空列表，前端补齐了 Loading、空状态、表单校验、失败提示和分页，接口异常时页面不会白屏。
6. **可复现的工程细节**。提供完整的 MySQL 8 建库建表脚本与初始化数据，一条命令导入即可复现整套环境；数据集里保留 3 台车辆、4 台设备、36 次检测任务、83 条预警、268 条目标明细与 72 帧视频时间轴，验收时打开就有真实数据可看。
7. **实时预警通道**。检测一完成，预警立刻经 WebSocket 推到所有在线页面：顶部弹出风险提示，实时监控页的预警流同步追加新条目。握手阶段用登录令牌鉴权，管理员接收全部预警、普通用户只接收自己任务的预警；客户端 25 秒心跳探测假连接，断线后按 3 秒起步退避重连。这条链路把“检测 → 预警 → 处置”从人工刷新页面变成事件驱动。
8. **视频抽帧检测与风险时间轴**。行车记录仪真正产出的是视频而不是单帧图片。系统支持直接上传 mp4/mov/avi（≤ 200MB），按设定的间隔（0.5/1/2 秒）在视频上均匀抽帧（上限 12 帧），一次请求批量送检；每帧都走与图片完全相同的测距与分级逻辑，逐帧得分连成一条风险时间轴，自动挑出风险最高的一帧作为任务封面与详情页主画面。这样“整段行程哪里最危险”是算出来的，不是靠人工逐张翻图。
9. **设备档案管理**。检测数据要能追溯到采集设备，因此单独维护设备台账（编号、名称、类型、绑定车辆、状态、安装日期、备注），支持编号/名称/车牌检索、类型与状态筛选、分页与增删改；设备编号全局唯一，删除仅限管理员。

---

## 三、技术架构与目录结构

### 3.1 整体架构

```
┌────────────────────────────┐
│  Vue 3 单页应用（:5173）    │
│  登录 / 工作台 / 检测中心   │
│  预警管理 / 车辆 / 设备     │
│  / 报表 / 用户管理          │
└─────────────┬──────────────┘
              │ axios（Bearer Token），Vite 代理 /api、/uploads
              │ WebSocket /ws/alerts（握手带令牌，服务端主动推送预警）
┌─────────────▼──────────────┐
│ Spring Boot 后端（:8080）   │        HTTP 多部分表单
│ Controller → Service       │            ┌────────────────────────┐
│   → Mapper(MyBatis)        │  ─────────▶│ Flask 检测服务（:5001）│
│   → MySQL 8（MyBatis）      │            │ /api/detect（单帧）     │
│   → 逐帧判定/时间轴汇总      │            │ /api/detect-video（抽帧）│
│ 拦截器 JWT 鉴权、统一返回   │            │ Ultralytics YOLOv8n    │
│ RiskEngine 测距与分级       │            │ PyTorch（MPS/CUDA/CPU）│
└────────────────────────────┘            └────────────────────────┘
```

图片与视频共用同一套业务判定：视频由检测服务按间隔抽帧批量推理，返回逐帧检测框；Java 侧对每一帧调用同一个 `processFrame()`，因此测距、分级、去重、预警文案在两种媒体上完全一致。

### 3.2 主要依赖

| 端 | 依赖 | 版本 | 用途 |
| --- | --- | --- | --- |
| 后端 | Spring Boot | 2.7.18 | Web 容器、自动配置 |
| 后端 | mybatis-spring-boot-starter | 2.3.1 | 持久层 |
| 后端 | mysql-connector-j | 随 Boot 管理 | MySQL 驱动 |
| 后端 | spring-security-crypto | 随 Boot 管理 | 仅用 BCrypt 做密码哈希 |
| 后端 | spring-boot-starter-validation | 随 Boot 管理 | 表单字段校验（`@NotBlank` / `@Size`） |
| 后端 | spring-boot-starter-websocket | 随 Boot 管理 | 实时预警推送（原生 WebSocket，未引入 STOMP） |
| 后端 | lombok | 随 Boot 管理 | 实体与 DTO 的 getter/setter 等样板代码 |
| 前端 | vue / vue-router | 3.4 / 4.4 | 页面与路由 |
| 前端 | axios | 1.7 | 接口请求与拦截器 |
| 前端 | echarts | 5.5 | 趋势、分布图表 |
| 前端 | vite | 5.4 | 开发服务器与构建 |
| 检测 | Flask | 3.x | 模型服务 |
| 检测 | ultralytics | 8.4 | YOLOv8 推理 |
| 检测 | torch | 2.16 | 推理后端（CUDA / MPS / CPU） |

JWT 没有引第三方库：`JwtUtil` 直接用 JDK 自带的 `Mac`（HmacSHA256）、`Base64` 与 Jackson 手写 HS256 令牌，少一个依赖，也便于在答辩时讲清签发与校验的每一步。

### 3.3 目录结构

```
电动车辅助驾驶感知与预警平台/
├── backend/                              # Spring Boot 后端（Maven 工程）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/adap/
│       │   ├── AdapApplication.java       # 启动类
│       │   ├── common/                    # Result / PageResult / 业务异常 / JWT / 当前用户
│       │   ├── config/                    # 配置类、拦截器注册、数据初始化
│       │   ├── interceptor/               # 登录拦截器
│       │   ├── ws/                        # 实时预警 WebSocket 端点
│       │   ├── entity/                    # User / Vehicle / DetectionTask / DetectionObject / DetectionFrame / Device / WarningRecord
│       │   ├── dto/                       # 请求与视图对象
│       │   ├── mapper/                    # MyBatis 接口
│       │   ├── service/                   # 业务接口、RiskEngine、DetectClient
│       │   │   └── impl/                  # 业务实现
│       │   └── controller/                # REST 接口
│       └── resources/
│           ├── application.yml            # 配置（MySQL 连接、相机标定、AI、检测服务地址）
│           └── mapper/*.xml               # MyBatis SQL
├── frontend/                             # Vue 3 前端
│   ├── vite.config.js                    # 开发代理：/api、/uploads → 8080
│   └── src/
│       ├── api/                          # axios 实例与接口封装
│       ├── router/                       # 路由与登录守卫
│       ├── components/                   # 图表、等级标签、分页
│       ├── utils/realtime.js             # 实时预警通道（重连、心跳、消息分发）
│       ├── utils/timeline.js             # 视频风险时间轴（ECharts 配置，两页面共用）
│       ├── styles/global.css             # 设计变量与全局样式
│       └── views/                        # 11 个业务页面 + 1 个 Layout（首页、登录、工作台、监控、检测、详情、预警、车辆、统计、用户、我的）
├── detect-service/                       # Python 检测服务
│   ├── app.py                            # /health、/api/detect、/api/detect-video
│   ├── requirements.txt
│   └── models/yolov8n.pt                 # 权重（不入库，按文档下载）
├── sql/adap_mysql.sql                    # MySQL 建库建表 + 初始化数据
├── tools/seed_data.py                    # 数据初始化脚本（调真实接口生成）
└── docs/
    └── screenshots/                      # 29 张运行截图（Word 版文档与项目同目录）
```

---

## 四、核心代码与设计说明

### 4.1 数据库设计（7 张表）

| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| `sys_user` | 系统用户 | `username`、`password`(BCrypt)、`role`（ADMIN/USER）、`status` |
| `vehicle` | 电动车档案 | `plate_no`、`model`、`driver_name`、`status` |
| `detection_task` | 一次检测任务 | `user_id`、`vehicle_id`、`source_name`、`image_path`、`own_speed`、`status`、`object_count`、`risk_level`、`max_score`、`cost_ms`、`error_msg`、`media_type`、`frame_count`、`duration_ms`、`worst_time_ms` |
| `detection_object` | 目标明细（一任务多条） | `task_id`、`label`、`label_cn`、`confidence`、`bbox_x/y/w/h`、`distance_m`、`risk_level`、`risk_score` |
| `detection_frame` | 视频逐帧时间轴（一视频任务多条） | `task_id`、`frame_index`、`time_ms`、`object_count`、`risk_level`、`max_score` |
| `warning_record` | 预警记录 | `task_id`、`vehicle_id`、`plate_no`、`warn_type`、`level`、`title`、`detail`、`object_label`、`distance_m`、`handled`、`handle_remark`、`handle_time`、`ai_suggestion`、`ai_suggestion_time` |
| `device` | 采集设备台账 | `device_no`(唯一)、`name`、`type`、`vehicle_id`、`status`、`install_date`、`remark`、`user_id`(归属人) |

设计上的三点取舍：

- **不把目标框塞进 JSON 字段**，而是单独建 `detection_object` 表，方便按类别做统计（报表里的“目标类别分布”就是直接 `GROUP BY label`）。
- **预警与目标分离**。一条预警可能来自单个目标（跟车距离不足），也可能来自整帧场景（多目标聚集），所以 `warning_record` 不设外键强制指向某个目标，只保留 `object_label` 与 `distance_m` 作为依据快照。
- **时间轴单独建表**。视频每一帧的目标框数量太多（12 帧 × 多目标），全部落 `detection_object` 会让报表统计失真，因此 `detection_frame` 只存“第几帧、第几毫秒、目标数、该帧风险等级与最高分”这类一帧一行的汇总，前端画时间轴只查这张表；`detection_object` 则只保留最危险那一帧的目标明细与坐标。

### 4.2 后端调用链：一次图片检测的完整流程

`DetectionController#upload` → `DetectionService#detect`：

1. 校验文件类型（jpg/png/webp/bmp）与大小（≤ 10MB），按 `yyyyMMdd/UUID.ext` 落盘到 `uploads/`。
2. 插入 `detection_task`（状态 `PENDING`），并解析关联车辆车牌，供预警记录落库。
3. 置 `RUNNING`，`DetectClient` 以多部分表单把图片字节流 POST 到检测服务，超时 30s。
4. 遍历检测结果：先写 `DetectionObject`，再交给 `RiskEngine.assess()` 算距离与等级，得到风险分的统一对象。
5. 按 `label + level` 去重入池（保留距离最近的一条），补一条“多目标聚集”场景预警，排序后截断到 6 条。
6. 批量写入目标与预警，回写任务结果（宽高、目标数、最高等级、最高分、耗时），返回 `TaskDetailVO` 给前端。

失败路径同样完整：检测服务不可用时任务置 `FAILED` 并写入 `error_msg`，接口返回“检测服务未启动…”，前端用红字提示，不会留下半截数据。

### 4.3 单目测距与风险分级（`RiskEngine`）

测距用针孔相机模型，把检测框底边当作目标接地点：

```
f  = focal_px × imageWidth / refWidth
d  = f × camera_height / (y_bottom − y_horizon)
```

其中 `y_bottom = bboxY + bboxH`，`y_horizon = imageHeight × horizonRatio`。`camera_height`、`focal_px`、`refWidth`、`horizonRatio` 全部在 `application.yml` 的 `app.camera` 下，可按车型重新标定。当分母 ≤ 2 像素（目标贴地平线）或结果超出 0.3–200m 时返回空，避免给出荒谬距离。

分级规则（两套并行）：

| 目标类型 | 判定依据 | 高风险 | 中风险 | 低风险 |
| --- | --- | --- | --- | --- |
| 行人 / 非机动车 / 摩托车 | 绝对距离 | ≤ 10m | 10–20m | 20–35m |
| 机动车（本车速度 ≥ 1 时） | TTC = d / v | < 1.5s | 1.5–3s | 3–6s |
| 机动车（静止 / 低速） | 绝对距离 | < 5m | 5–12m | 12–25m |
| 信号灯 / 停止标志 | 距离提示 | — | — | ≤ 25m |

阈值是两轮调参的结果：初版用 2/4/8s 的 TTC 阈值，导致几乎每张图都是清一色“高风险”，预警失去区分度；改为 1.5/3.0/6.0s 并配合去重后，同一张图才稳定输出“1 条高风险 + 1 条中风险场景预警”这种有层次的结论。

### 4.4 预警去重与限流

```java
// 同类同等级只保留距离最近的一条，避免同一帧里重复刷屏
Map<String, WarningRecord> warningPool = new LinkedHashMap<>();
String key = obj.getLabel() + "#" + warning.getLevel();
if (exist == null || closerThan(obj, exist)) {
    warningPool.put(key, warning);
}
```

之后再按 `等级降序 → 距离升序` 排序，截取前 6 条；若中高风险目标 ≥ 3 个且还没满 6 条，追加一条 `DENSE_SCENE` 场景预警。这一步决定了预警列表“人能看”，也是本系统与“模型跑通就交作业”的主要差别。

### 4.5 持久层

MyBatis 采用 XML 映射 + 接口注解参数，`map-underscore-to-camel-case` 打开后实体无需逐个写 `resultMap`（预警表因涉及统计复用保留了一份）。分页统一走 `LIMIT #{size} OFFSET #{offset}`，`size/offset` 在 `TaskQuery` 中由 `page` 换算，`count` 与 `page` 共用 `<sql id="listWhere">` 动态条件，避免两处 SQL 走偏：

```xml
<sql id="listWhere">
  <where>
    <if test="q.level != null and q.level != ''">AND level = #{q.level}</if>
    <if test="q.handled != null">AND handled = #{q.handled}</if>
    <if test="q.keywordLike != null">
      AND (title LIKE #{q.keywordLike} OR plate_no LIKE #{q.keywordLike}
           OR detail LIKE #{q.keywordLike})
    </if>
  </where>
</sql>
```

报表的“按天统计”不依赖数据库日期函数（`DATE_FORMAT` 在不同版本上的行为差异较大），而是在 `StatService` 里用 `DateUtil.daysAgoStart` 生成日期区间，把结果按 `yyyy-MM-dd` 分组补齐空白天，空区间显示 0 而不是断线。

### 4.6 鉴权

登录成功后 `JwtUtil` 用 `app.jwt-secret` 做 HMAC-SHA256 签名，签发有效期 12 小时（`app.jwt-expire-hours`）的 Token，载荷只放 `uid / username / role / exp`。`AuthInterceptor` 校验 `Authorization: Bearer xxx`，把 `LoginUser` 放进 `UserContext`（`ThreadLocal`），`afterCompletion` 里清理，避免线程复用串号。

**数据范围按角色收敛**，不是只在前端藏按钮：

| 模块 | 管理员 | 普通用户 |
| --- | --- | --- |
| 检测任务 | 全部任务、可看任意详情 | 仅本人任务（`detection_task.user_id`），看他人任务返回 403 |
| 预警管理 | 全量预警 | 仅本人任务产生的预警（`WarningQuery.onlyUserId` → `task_id IN (SELECT id FROM detection_task ...)`）；详情、处置再按归属二次校验，越权 403 |
| 统计报表 | 全平台聚合 | `StatServiceImpl` 用 `scope = 当前用户 id` 贯穿任务、预警、类别分布的每个统计方法 |
| 设备管理 | 全部设备，新增可指定归属人 | 仅本人名下设备，编辑/删除都校验归属，越权 403 |
| 车辆档案 | 增删改查 | 菜单不显示，路由 `meta.admin` 拦截 |
| 用户管理 | 增删改查、重置密码 | 不可见 |
| 我的（个人中心） | 菜单不显示，访问 `/profile` 被守卫拦回工作台 | 可改本人密码、看本人设备与本人统计 |

「我的」页的修改密码走 `PUT /api/auth/password`：`UserContext` 取当前登录人，先用 BCrypt 比对原密码，再校验新密码长度（≥6）且不与原密码相同，最后 `UserMapper.updatePassword` 落库；接口只作用于本人，不存在传别人 id 改别人密码的可能。

实现上统一用 `LoginUser.isAdmin()` 判断，管理员传 `null` 作为过滤条件、普通用户传自己的 `id`，同一套 Mapper 方法服务两种范围，避免维护两套 SQL；前端用同一份 `isAdmin` 计算属性决定菜单项、表格列与操作按钮，保证界面与后端权限一致。

### 4.7 前端页面与状态管理

版式上做了两条约定。其一是**顶部导航**：品牌、页面标题、检测服务状态与账号在第一行，功能菜单横排在第二行，普通用户与管理员共用同一套导航，只是菜单项按角色增减；不再使用左侧竖排侧栏，横向空间全部留给内容。其二是**页面名称只在顶栏显示一次**（19px 加粗），内容区不再重复标题与说明文字，页面右上角只保留该页真正独有的主操作（检测中心的上传、设备与用户页的新增、报表的时间范围切换等）；工作台这类纯展示页不再放“发起图片检测”这种与顶部导航重复的按钮，AI 区块直接从页面顶部开始。这样同一屏里不会出现“工作台 / 工作台”这种重复标题，也不会让按钮把内容整体下压。


| 页面 | 路由 | 说明 |
| --- | --- | --- |
| 首页（对外介绍页） | `/home` | 未登录时的落地页：三张实景图轮播、系统简介、场景图跑马灯、四项核心功能卡、四张大模型智能能力卡、四步业务流程与登录入口 |
| 登录 | `/login` | 左右双栏：左侧实景图与标语，右侧登录卡片（系统标识、账号表单、测试账号、返回首页） |
| 工作台 | `/dashboard` | 最上方是「AI 智能分析」区块：自然语言问数 + 个性化建议；其下是今日任务/预警/待处理/平均耗时四项指标、7 天趋势、类别分布、最近任务、待处理预警 |
| 实时监控 | `/monitor` | 实时预警流、等级分布、最近任务；连接状态与全屏；管理员/普通用户看到不同范围 |
| 检测中心 | `/detect` | 拖拽上传、关联车辆、本车速度、检测结果叠框、目标明细表、检测记录分页 |
| 检测详情 | `/tasks/:id` | 任务信息、检测画面叠框、关联预警、目标明细 |
| 预警管理 | `/warnings` | 按等级/状态/类型/关键词/日期筛选，处置弹窗；普通用户只见本人任务产生的预警 |
| 车辆档案 | `/vehicles` | 仅管理员可见；增删改查、启停用 |
| 统计报表 | `/stats` | 7/30/90 天切换，任务与预警趋势、预警量走势预测、类别与等级分布、处置率 |
| 用户管理 | `/users` | 仅管理员可见，新增、重置密码、启停用 |
| 我的 | `/profile` | 仅普通用户可见（管理员访问回工作台）：身份条 + 概览 / 账号管理（含改密） / 我的设备 / 数据范围 四个分块按钮 |

状态管理没有引入 Pinia：登录态只有“token + 用户信息”，放在 `localStorage` 并由 `router` 前置守卫读取即可；页面内数据用 `ref/reactive` 局部管理，配合 `api/index.js` 的接口封装，避免为一个课程项目引入过重的状态层。`api/request.js` 统一注入 Token、统一解包 `Result`、401 时清理登录态并跳回登录页。

### 4.8 实时预警通道

后端用原生 WebSocket（不引 STOMP，避免为一个通道额外引入消息中间件式的心智负担）：

```java
// 握手：/ws/alerts?token=xxx，令牌无效直接拒绝连接
Map<String, Object> payload = JwtUtil.parse(tokenOf(session), properties.getJwtSecret());
if (payload == null || isExpired(payload)) {
    close(session, CloseStatus.NOT_ACCEPTABLE.withReason("登录状态已失效"));
    return;
}

// 推送：管理员全收，普通用户只收自己任务产生的预警
clients.values().forEach(client -> {
    boolean admin = "ADMIN".equals(client.role);
    if (admin || (ownerUserId != null && ownerUserId.equals(client.userId))) {
        sendText(client.session, json);
    }
});
```

检测服务返回后，`DetectionServiceImpl` 在写库成功后取最紧急的 3 条预警调用 `alertHandler.push()`，因此页面看到的内容与数据库一致，不存在“推送一套、落库另一套”的问题。前端 `utils/realtime.js` 负责建连、心跳与退避重连，`Layout.vue` 统一订阅消息：非监控页只在顶部弹提示，监控页同时把预警插到流的最前面；未读数显示在顶部菜单“实时监控”上。

### 4.9 视频抽帧检测与风险时间轴

行车记录仪的实际素材是视频，这一节说明它如何复用第 4.2 节的单帧链路。整体分三段：**Python 抽帧 + 批量推理 → Java 逐帧判定 → 汇总时间轴与最危险帧**。

第一段在检测服务侧。`POST /api/detect-video` 接收 `file`、`frames`（最大帧数，上限 12）、`interval`（抽帧间隔秒数），把视频落到临时文件后交给 `cv2.VideoCapture` 解码，按“步长抽帧 + 总数压缩”取均匀采样点：

```python
def sample_indexes(total_frames, fps, interval_s, max_frames):
    step = max(1, int(round(fps * interval_s)))        # 1 秒间隔、30fps → 步长 30
    idx = list(range(0, total_frames, step))
    if len(idx) > max_frames:                           # 长视频超出上限时自动加大间隔
        keep = max(1, len(idx) // max_frames)
        idx = idx[::keep][:max_frames]
    return idx, step

# 一次 predict 批量推理，避免 12 次单帧推理的模型调用开销
results = MODEL.predict(images, conf=CONF, iou=IOU, verbose=False)
```

返回体里每帧带 `index / time_ms / width / height / objects`，并且把抽帧图压成宽度 ≤ 960 的 JPEG base64（`image` 字段），前端只用来画最危险帧预览，不落库、不占磁盘。抽帧是**等间隔采样**而不是“关键帧抽取”，因为关键帧在车辆静止时可能连续几秒完全一样，会让时间轴失真。

第二段在 Java 侧。`DetectionServiceImpl#detectVideo()` 复用了图片检测的业务内核——把原来写在 `detect()` 里的“目标 → 测距 → 分级 → 预警池 → 多目标聚集”整段抽成私有方法 `processFrame(task, items, width, height, speed, plateNo)`，单图调用一次，视频对每帧调用一次：

```java
// 视频：逐帧判定，记录时间轴，同时挑出最危险的一帧
DetectionFrame row = new DetectionFrame();
row.setFrameIndex(frame.getIndex());
row.setTimeMs(frame.getTimeMs());
FrameOutcome outcome = processFrame(task, frame.getObjects(), w, h, speed, plateNo);
row.setObjectCount(outcome.objects.size());
row.setRiskLevel(outcome.level);
row.setMaxScore(outcome.score);
timeline.add(row);

if (score > worstScore || (score == worstScore && levelRank(outcome.level) > levelRank(worstLevel))) {
    worstFrame = frame;              // 最危险帧：先比分数，同分再比等级
    worstTimeMs = frame.getTimeMs();
}
```

第三段是汇总与落库。最危险帧的 base64 解码后按 `yyyyMMdd/UUID.jpg` 存成任务封面并回填 `image_path`（列表、详情、报表都能直接用一张图代表这次视频检测），再对这一帧跑一次 `processFrame()` 得到入库用的目标明细与预警，这样“详情页看到的框”和“任务的风险等级”来自同一帧，不会互相矛盾。最后批量写入 `detection_frame`（一帧一行，供时间轴）、`detection_object`、`warning_record`，并推送 WebSocket 预警。

前端 `utils/timeline.js` 把 `frames` 直接映射成 ECharts 折线：横轴是每个采样点的时刻，纵轴是该帧最高风险分，85 / 60 两条虚线对应高/中风险阈值，最高点用 `markPoint` 标出；检测中心与详情页共用这一份配置，因此两处的图形完全一致。抽帧上限与间隔暴露在界面上（0.5 / 1 / 2 秒，4 / 8 / 12 帧），并在卡片里写明“抽帧越多越细，耗时也越长；帧数超限时后台会自动加大间隔”，避免使用者误以为这是逐帧全量分析。

### 4.10 设备档案管理

检测记录要能回答“这条数据是哪台设备采的”，所以在车辆档案之外单独维护设备台账。

- **数据与校验**：`device_no` 建唯一索引，Service 层在新增/修改前先 `countByNo` 预检，命中重复直接抛 `BizException("设备编号已存在")`，前端在弹窗内红字提示，不依赖数据库报错文案。
- **列表查询**：`DeviceMapper.xml` 的 `page` 左连 `vehicle` 取 `plate_no` 作为展示字段（台账里同时能看到“绑定车辆”的车牌）；关键词在 Java 侧拼成 `%kw%` 后按编号、名称、车牌三列模糊匹配，另可按类型、状态筛选，`size` 上限 100。
- **归属与权限**：`device.user_id` 记录登记人，列表左连 `sys_user` 取 `real_name` 作为“归属人”。管理员看全部设备、新增时可指定归属人（留空即登记为自己）；普通用户的列表被强制加上 `user_id = 本人`，编辑与删除都做归属校验，动别人的设备直接 403（“只能维护/删除自己名下的设备”）。这条规则替代了早期“删除仅限管理员”的硬限制——更贴近真实运维：设备谁登记谁负责。
- **数据迁移**：`device` 表新增 `user_id` 后，历史数据按“管理员登记”回填，`sql/adap_mysql.sql` 已同步该字段与初始归属，重新导入脚本即可带正确归属。
- **日期类型**：`install_date` 用 `LocalDate`，请求体 `DeviceForm` 与响应都依赖 `JacksonConfig` 中注册的 `yyyy-MM-dd` 序列化/反序列化。这里踩过一次坑：`JacksonConfig` 原先只注册了 `LocalDateTime`，`GET /api/devices` 直接 500（`Java 8 date/time type java.time.LocalDate not supported`），页面显示“共 0 台”。补注册 `LocalDate` 的 `LocalDateSerializer / LocalDateDeserializer` 后才正常——凡是新增时序字段，都要同步检查这一处配置。

---

## 五、环境配置与运行指南

### 5.1 版本要求

| 组件 | 本项目实测版本 | 说明 |
| --- | --- | --- |
| JDK | 11.0.32 | Spring Boot 2.7 建议 8/11/17 |
| Maven | 3.10.3 | 构建后端 |
| MySQL | 9.6.0（本次实测通过），8.0 及以上均可 | 本项目唯一的数据库，脚本导入即可 |
| Node.js | 22.23.2 | 前端构建 |
| npm | 10.9.8 | 随 Node |
| Python | 3.13（3.9+ 均可） | 检测服务 |
| PyTorch | 2.x | 有 NVIDIA 显卡走 CUDA，Apple 芯片走 MPS，否则 CPU |

### 5.2 第一步：准备数据库

```bash
mysql -uroot -p < sql/adap_mysql.sql
```

脚本会创建 `adap` 库、7 张表与索引，并写入 2 个账号（密码为占位符 `{init}`，由 `DataInitializer` 首次启动时替换为 `123456` 的 BCrypt 值，避免在 SQL 里硬编码哈希）、3 台演示车辆与 4 台设备。

该脚本已在 MySQL 9.6.0 实例上实际导入验证：执行完成后 `show tables` 可见 `sys_user`、`vehicle`、`detection_task`、`detection_object`、`detection_frame`、`warning_record`、`device` 七张表，并带 3 台车辆、4 台设备的初始数据。**注意脚本开头是 `DROP DATABASE IF EXISTS adap`，重复执行会清空已有数据。**

`application.yml` 中的连接串与账号（`root / 123456`）需按本机实际配置修改，改完即可正常启动；本项目源码包内的配置就是本机实测通过的那一份。

### 5.3 第二步：启动后端

```bash
cd backend
# 按需修改 application.yml：数据库账号密码、app.camera 标定参数、检测服务地址
mvn spring-boot:run
# 或使用已构建的 jar
java -jar target/adap-platform-1.0.0.jar
```

启动后访问 `http://127.0.0.1:8080/api/health` 应返回 `{"code":0,"msg":"ok",...}`。

### 5.4 第三步：启动检测服务

```bash
cd detect-service
python -m venv .venv
source .venv/bin/activate          # Windows: .venv\Scripts\activate
pip install -r requirements.txt
# 首次运行需准备权重：放到 detect-service/models/yolov8n.pt
python app.py --port 5001
```

健康检查：`curl http://127.0.0.1:5001/health`，返回当前设备（`cuda` / `mps` / `cpu`）、权重路径与版本号。

### 5.5 第四步：启动前端

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

`vite.config.js` 已配置代理：`/api` 与 `/uploads` 转发到 `http://127.0.0.1:8080`，因此前端不需要处理跨域。

### 5.6 默认账号

| 账号 | 密码 | 角色 | 权限 |
| --- | --- | --- | --- |
| `admin` | `123456` | 管理员 | 全部功能：全量任务/预警/统计，车辆档案、用户管理、全部设备 |
| `a` | `123456` | 普通用户（姓名 X） | 检测、实时监控、本人预警处置、本人设备维护、本人统计、我的；无车辆档案与用户管理入口 |

### 5.7 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 上传后提示“检测服务未启动或调用失败” | 5001 端口未启动，或 `app.detect.url` 配置不一致 |
| 图片能上传但结果区一直空 | 检查 `uploads/` 目录是否可写；后端日志中查看 `调用检测服务失败` |
| 距离明显偏大/偏小 | `app.camera` 的 `height-m`、`focal-px`、`horizon-ratio` 是按记录仪视角标的，换成别的机位需重新标定 |
| 登录 401 后一直跳登录页 | Token 过期（默认 12 小时）或 `app.jwt-secret` 变更 |
| 端口被占用 | `lsof -ti:8080 \| xargs kill`，改 `server.port` 亦可 |
| 上传视频报 `ERR_CONNECTION_RESET` | 超出 multipart 限制。`application.yml` 已放宽到 `max-file-size: 200MB`、`max-request-size: 210MB`，并把 `server.tomcat.max-swallow-size` 设为 `-1`（不吞掉超限请求体，前端才能收到明确的错误响应而不是连接被重置） |
| 视频上传成功但提示“无法解码” | 浏览器能播不代表 OpenCV 能解。`cv2.VideoCapture` 依赖 FFmpeg，建议用 H.264 编码的 mp4；部分手机拍摄的 H.265 或 MOV 变体需要先转码 |
| 图片/缩略图 404、显示裂图 | `app.upload-dir` 是相对路径，随启动目录变化：在 `backend` 目录启动时读写 `backend/uploads`，在项目根启动时读写 `./uploads`。源码包已把演示图片放在 `backend/uploads`，按第 5.3 节在 `backend` 目录启动即可 |
| 设备管理显示“共 0 台” | 早期版本 `JacksonConfig` 只注册了 `LocalDateTime`，`LocalDate` 字段序列化失败导致接口 500。当前代码已同时注册 `LocalDate`，若自行改动过该配置需重新补齐 |

---

## 六、功能截图

截图均为系统真实运行画面（Chromium 内核浏览器，1440×900 视口，2 倍像素密度），数据来自 MySQL 中真实写入的检测记录。

### 6.0 首页（对外介绍页）

![首页](docs/screenshots/00-首页.png)

未登录访问站点时先落在这一页：顶部导航只放五个中文锚点（系统简介、运行场景、核心功能、智能能力、业务流程）与右上角“登录”。首屏是三张实景大图自动轮播（清晨城市道路上的电动自行车、车载视角的车流与过街行人、傍晚路口等信号灯），左下方是该场景的一句说明，配圆点与左右箭头，鼠标悬停暂停自动切换。

![首页 · 场景与功能](docs/screenshots/00-首页-场景与功能.png)

继续向下滚动，区块随视口渐次浮现：系统简介与三项指标（8 类目标、三级风险、12 帧抽帧）；两行方向相反的场景图持续横向滚动，鼠标悬停即暂停；再往下是四张核心功能卡、四张智能能力卡与四步业务流程，最后以“登录进入系统”的入口收尾。

![首页 · 智能能力](docs/screenshots/00-首页-智能能力.png)

「智能能力」区块是首页上唯一直接讲大模型的部分：标题旁一枚「已接入大模型 API · 智谱 GLM-4.5-Flash」的状态胶囊，正文先把边界说清楚——距离与风险等级仍由写死的阈值判定，模型不参与定级，只负责四件规则做不好的事：把预警翻译成可执行动作、把日常问法拆成一次数据库查询、按账号状态给跟进提示、把最近三周的趋势外推七天。四张卡只讲各自解决什么问题。

登录后不再回到首页：`/home` 与 `/login` 对已登录用户会直接跳转工作台，业务功能也只对登录用户开放。

### 6.1 登录页

![登录页](docs/screenshots/01-登录页.png)

页面以一张傍晚路口等信号灯的实景照片作背景（缓慢放大，深色渐变遮罩保证文字可读）：左侧是“登录之后，前方那一秒才真正开始被看见”的标语与三条要点，右侧是白色登录卡片——顶部系统标识与副标题，中部为账号密码表单，下方灰底区块列出两个测试账号及各自权限，方便验收时直接进入；卡片底部可返回首页。窄屏下左侧文案自动收起，只保留居中的登录卡片。

### 6.2 工作台

![工作台](docs/screenshots/02-工作台.png)

页面最上方是「AI 智能分析」区块，标题右侧挂一枚模型状态徽标（如「智谱 GLM-4.5-Flash · 已接入」）标明这里接的是在线大模型，下方并排两块卡：左「自然语言问数」用一句话问出统计结论，右「个性化建议」按当前账号的数据给出可点击的建议。往下才是四项关键指标（今日任务、今日预警、待处理预警、平均推理耗时），数据实时聚合；中部是近 7 天预警趋势与目标类别分布；底部并排展示最近检测任务与待处理预警，可直接跳到详情或处理。模型不可用时徽标变成「规则兜底」，两块卡降级为关键词解析与固定模板，界面上的模型名始终与实际在跑的模型一致。页面右上角不再放“发起图片检测”按钮——检测入口统一在顶部导航的「检测中心」，避免同一页出现两个入口。

### 6.3 检测中心 · 上传

![检测中心上传](docs/screenshots/03-检测中心-上传前.png)

左侧选择图片并关联车辆、填写本车速度，右侧展示检测结果与目标明细，下方是带筛选的检测记录分页列表。

### 6.4 检测中心 · 检测结果

![检测结果](docs/screenshots/04-检测结果.png)

上传记录仪视角的道路图片后，检测框按风险等级着色叠加在原图上，标签同时给出置信度与估算距离；右侧列出分级预警，并给出“与前车距离约 3.8m，按 40km/h 行驶 TTC≈0.3s”的判定依据。

### 6.5 检测详情

![检测详情](docs/screenshots/05-检测详情.png)

单次任务的完整留痕：原始文件、关联车辆、提交人、本车速度、图像尺寸、推理耗时；下方是目标明细（置信度、估算距离、风险分、检测框坐标）与本次生成的预警。

### 6.6 预警管理

![预警管理](docs/screenshots/06-预警管理.png)

支持按等级、处置状态、预警类型、关键词（标题/车牌/说明）与日期区间筛选；每行给出目标类别与距离，已处置的显示“查看”，未处置的显示“处置”。

### 6.7 预警处置

![预警处置](docs/screenshots/07-预警处置弹窗.png)

弹窗展示预警的完整依据（等级、标题、判定依据、目标、距离、关联车辆、产生时间）；中间的「AI 处置建议」可一键生成三条可执行动作（减速到多少、保持车道、注意刹车灯），点「采用这条建议」直接填入处置说明；下方填写处置说明（限 200 字）后标记为已处置，处置人与时间一并留痕。

### 6.8 车辆档案（管理员）

![车辆档案](docs/screenshots/08-车辆档案.png)

维护车牌号、车型、责任人与状态；停用的车辆不会出现在检测页的下拉列表中。

### 6.9 统计报表

![统计报表](docs/screenshots/09-统计报表.png)

7/30/90 天切换；任务数与预警数双轴趋势、预警量走势预测（实际 + 未来 7 天预测 + 95% 区间）、目标类别分布、风险等级分布（环形图）、预警类型分布，以及处置率。所有数字来自数据库聚合，空区间会显示为 0 而不是编造数据。

### 6.10 实时监控

![实时监控](docs/screenshots/11-实时监控.png)

页面保持连接时，任何一次检测产生的预警都会实时进入左侧预警流（带“历史”标记的是进入页面前已产生的记录），右侧是等级分布与最近任务。顶部显示通道状态，可在汇报时直接全屏展示。

### 6.11 实时预警提示

![实时预警提示](docs/screenshots/12-实时预警提示.png)

在上传检测的同时截图：顶部连续弹出两条推送（高风险跟车距离不足、中风险多目标聚集），预警流新增 2 条并显示“新增 2”计数，不需要手动刷新页面。

### 6.12 用户管理

![用户管理](docs/screenshots/10-用户管理.png)

仅管理员可见：新增账号、重置密码、启停用；停用后立即无法登录（拦截器每次校验用户状态）。

### 6.13 检测中心 · 视频抽帧检测（上传前）

![视频检测上传前](docs/screenshots/13-视频检测-上传前.png)

顶部“图片检测 / 视频抽帧检测”双模式切换。视频模式下上传区显示所选视频的首帧预览，右侧可设置关联车辆、本车速度、抽帧间隔（0.5 / 1 / 2 秒）与最大帧数（4 / 8 / 12），下方说明抽帧与耗时的关系。

### 6.14 检测中心 · 视频检测结果

![视频检测结果](docs/screenshots/14-视频检测结果.png)

35.7 秒的行车视频按 1 秒间隔抽出 12 帧。上方给出视频时长、抽帧数、最危险时刻（30.0s）与最高风险等级；中部是风险时间轴（前 7 秒画面空旷得 0 分，进入跟车段后连续高于 85 分，中段短暂回落后再冲高，最高点被红标标出）；下方是最危险帧的画面与叠加检测框，以及对应的目标明细与预警。底部检测记录的“类型”列区分图片与视频。

### 6.15 视频任务详情

![视频检测详情](docs/screenshots/15-视频检测详情.png)

视频任务的详情页在图片版的基础上增加“素材类型 / 视频时长 / 抽帧·最危险帧”三项信息，并把风险时间轴作为独立卡片展示；主画面标注为“画面取自视频第 30.0 秒”，下方目标明细与右侧预警都对应这一帧，两处口径一致。

### 6.16 设备管理

![设备管理](docs/screenshots/16-设备管理.png)

设备台账：编号、名称、类型（摄像头 / 车载终端 / 毫米波雷达）、绑定车辆车牌、归属人、在线状态、安装日期与备注，支持关键词与类型/状态筛选、分页，右上角为“新增设备”。DEV-003 归属普通用户 X，其余三台归属“系统管理员”。

### 6.17 设备新增弹窗

![设备新增弹窗](docs/screenshots/17-设备新增弹窗.png)

弹窗内为必填项标注红星（编号、名称、类型），设备编号在提交前先做唯一性校验，重复时在字段下方红字提示；安装日期用日期选择器，绑定车辆可从已有车辆中选择“暂不绑定”；管理员多一个“归属人”下拉，可把设备登记到普通用户名下（留空即登记为自己）。

### 6.18 普通用户视角 · 工作台

![普通用户工作台](docs/screenshots/18-普通用户工作台.png)

同一套页面换 `a` 登录：顶部菜单只剩工作台、实时监控、检测中心、预警管理、设备管理、统计报表、我的七项，没有车辆档案与用户管理；AI 智能分析里的自然语言问数、个性化建议，四个指标卡、7 天预警趋势、类别分布、最近任务与待处理预警全部只统计本人提交的检测（3 次任务、10 条预警），管理员侧则是 36 次任务、83 条预警，两边口径明显区分。

### 6.19 普通用户视角 · 预警管理

![普通用户预警管理](docs/screenshots/19-普通用户预警管理.png)

列表只有 10 条，全部来自本人提交的三次检测，车牌统一为本人关联的豫A-D23456；管理员侧同一页面是全平台全部预警。页面标题统一由顶栏承担，内容区不再重复一遍标题与说明。接口层同样生效：直接请求他人任务的预警详情或处置接口返回 403。

### 6.20 普通用户视角 · 设备管理

![普通用户设备管理](docs/screenshots/20-普通用户设备管理.png)

普通用户设备页只显示本人名下的 1 台设备（DEV-003 前视摄像头），不显示“归属人”列（对自己无意义），保留编辑与删除按钮；删除管理员名下的设备会被后端拒绝（“只能删除自己名下的设备”）。右上角“新增设备”仍可用，新增的设备自动登记到自己名下。

### 6.21 普通用户视角 · 统计报表

![普通用户统计报表](docs/screenshots/21-普通用户统计报表.png)

报表范围收敛为本人数据：近 7 天本人 3 次检测、10 条预警、0 条已处置、处置率 0%，类别分布只统计本人任务的小汽车 28 / 行人 17，不掺入管理员的演示数据。切换 7/30/90 天只改时间窗口，不会扩大数据范围。

### 6.22 权限拦截

![普通用户访问车辆档案被拦截](docs/screenshots/22-普通用户访问车辆档案被拦截.png)

普通用户手动输入 `/vehicles` 时，路由守卫（`meta.admin`）直接跳回工作台，不会出现“页面能打开但接口 403”的割裂感——界面与权限保持一致。

### 6.23 我的

![普通用户我的](docs/screenshots/23-普通用户我的.png)

顶部菜单最后一项是「我的」，把散落在各页的个人信息收拢到一页。页面顶部先是身份条（头像首字母、姓名、角色标签、登录账号），下方用四个分块按钮切换内容，不用一屏往下堆：**概览**、**账号管理**、**我的设备**、**数据范围**，当前块用深绿实心胶囊标出。

四个分块的内容分别是：

- **概览**：四张本人指标卡（近 90 天检测任务、预警、已处置、处置率，数字全部走 `/api/stats/report`，普通用户拿到的就是本人口径）+「我的最近检测」，直接复用检测任务表格（缩略图、车辆、目标数、风险等级、提交时间、详情入口）。
- **账号管理**：左卡是账号信息（登录账号、姓名、角色、登录状态、账号由谁维护），右卡是**修改密码**（原密码 + 新密码 + 确认，前端校验两次一致与长度，后端再验原密码并用 BCrypt 重存）。
- **我的设备**：表格列出登记在本人名下的设备——设备编号、名称、类型（摄像头 / 车载终端 / 毫米波雷达）、绑定车辆、安装日期、在线状态，右上角「去设备管理」直达台账。
- **数据范围**：左卡「账号内容」把检测与预警、设备台账、统计报表、菜单入口四条范围逐行写清楚；右卡「系统运行信息」显示平台版本（1.0.0）、检测服务是否连接（含模型与推理设备），以及技术构成——Vue 3 + Spring Boot + MyBatis + MySQL + YOLOv8n + 智谱 GLM-4.5-Flash。

![我的 · 账号内容](docs/screenshots/26-我的-账号内容.png)

这一页只属于普通用户：菜单里只有普通用户能看到「我的」，管理员登录后没有这一项，直接在地址栏输入 `/profile` 也会被路由守卫（`meta.userOnly`）跳回工作台——管理员改密码走「用户管理」里的重置密码，不需要个人中心。

### 6.24 智能能力

智能能力没有单独做一个聊天窗口，而是挂在三条既有业务流程上：处置预警时给动作建议、看数据时用一句话查、看趋势时给出预测。统一入口在 `AiController`，实现放在 `AiServiceImpl`。

![AI 处置建议](docs/screenshots/07-预警处置弹窗.png)

**一、预警处置建议。** 处置弹窗里点「生成建议」，后端把这条预警的类型、等级、判据、触发目标、距离、车牌拼成事实清单交给大模型（智谱 GLM-4.5-Flash），模型只输出 3 条可执行动作（减速到多少、保持车道、注意刹车灯），结果写入 `warning_record.ai_suggestion` 字段，下次打开直接显示，处置时可一键填入处置说明。

**二、自然语言问数。** 工作台顶部的「自然语言问数」卡支持「最近 7 天高风险预警有多少条」「最近 30 天处置率多少」「哪种预警最多」这类问题。实现上没有让模型写 SQL，而是让模型把问题解析成一个结构化指标（`metric` + `days`），真正的取数走 MyBatis，最后把数字交回模型组织成一句话；回答下方同时列出这次用到的数据依据，便于核对。这样既做到了"智能检索/问答"，又避免了模型编造数字。

![自然语言问数与个性化建议](docs/screenshots/24-自然语言问数与个性化建议.png)

**三、个性化推荐。** 工作台顶部右侧的「个性化建议」卡按当前登录人的最近行为给出三条提示：还有多少条预警未处置、最近检测的是哪辆车、近 30 天哪类目标触发预警最多，每条都可点击跳到对应页面。管理员看到的是管理视角，普通用户看到的是本人视角，数据范围与权限体系一致。

**四、趋势预测。** 统计报表页多了「预警量走势预测」：取最近 21 天的每日预警数，用最小二乘拟合线性趋势，外推未来 7 天，并用残差标准差画出 95% 预测区间（虚线为预测值，淡红点线为区间上下界）。

![预警量走势预测](docs/screenshots/25-预警量走势预测.png)

**降级设计。** `application.yml` 里 `app.ai.api-key` 留空时，`ArkClient.available()` 返回 false，四处能力自动改用规则模板：建议按预警类型给固定动作、问数用关键词解析、推荐用数据直出、预测不依赖模型。这样没有 Key 的机器也能完整演示，答辩现场即使断网也不影响流程。

**接的是智谱 GLM-4.5-Flash（免费档）。** 只用一个 Key、三个环境变量，代码里没有任何厂商专有逻辑：

```bash
export ARK_BASE_URL="https://open.bigmodel.cn/api/paas/v4/chat/completions"
export ARK_API_KEY="你的智谱 API Key"     # bigmodel.cn/usercenter/proj-mgmt/apikeys
export ARK_MODEL="glm-4.5-flash"
```

配置好后重启后端，接口返回里的 `engine` 会从 `rule` 变成 `llm`。换成智谱的其它模型或任何 OpenAI 兼容服务，只改这三个变量即可。

**针对免费档模型做的三处工程处理**（不是调通就完事）：一是 GLM 的 Flash 系列默认先输出几百 token 的思考过程，既慢又吃额度，请求里固定发 `thinking: {type: "disabled"}` 关掉思考，响应从 40 秒级降到 1 秒级；二是免费档有并发限制，遇到 HTTP 429 退避 1.2 秒自动重试一次，仍失败才降级规则模板，接口不会因为一次限流就整块报错。另外正文取不到时会回退读 `reasoning_content`，避免"模型其实答了但被判空"。

---

## 附录 A：接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 Token 与用户信息 |
| GET | `/api/auth/me` | 当前登录用户 |
| PUT | `/api/auth/password` | 修改本人密码（校验原密码，新密码 ≥6 位） |
| POST | `/api/auth/logout` | 退出登录（清理前端登录态） |
| POST | `/api/detection/upload` | 上传图片并执行检测（multipart：file、vehicleId、ownSpeed） |
| POST | `/api/detection/video` | 上传视频抽帧检测（multipart：file、vehicleId、ownSpeed、frames、interval） |
| GET | `/api/detection/tasks` | 检测任务分页（关键词、状态、风险等级、日期） |
| GET | `/api/detection/tasks/{id}` | 任务详情（含目标明细与预警） |
| GET | `/api/detection/health` | 检测服务可用性 |
| GET | `/api/warnings` | 预警分页（等级、类型、处置状态、关键词、日期） |
| GET | `/api/warnings/{id}` | 单条预警详情（含判定依据与 AI 建议，越权 403） |
| POST | `/api/warnings/{id}/handle` | 处置预警 |
| GET/POST/PUT/DELETE | `/api/vehicles` | 车辆档案增删改查 |
| GET | `/api/vehicles/all` | 下拉用车辆列表 |
| GET/POST/PUT/DELETE | `/api/devices` | 设备台账增删改查（删除仅 ADMIN） |
| GET | `/api/stats/dashboard` | 工作台指标 |
| GET | `/api/stats/report?days=7` | 报表数据 |
| GET/POST | `/api/users` | 用户列表与新增（管理员） |
| PUT | `/api/users/{id}/status`、`/api/users/{id}/password` | 启停用、重置密码 |
| POST | `/api/ai/warnings/{id}/suggest` | 为一条预警生成处置建议并落库 |
| POST | `/api/ai/ask` | 自然语言问数（先解析指标，再查库统计） |
| GET | `/api/ai/recommend` | 按当前登录人最近行为给出推荐 |
| GET | `/api/ai/forecast?days=7` | 预警量走势预测（线性趋势 + 95% 残差区间） |
| GET | `/api/health` | 后端健康检查 |
| WS | `/ws/alerts?token=登录令牌` | 实时预警推送（握手鉴权，服务端主动下发） |

## 附录 B：风险参数与局限性

- 相机标定参数见 `application.yml → app.camera`：`height-m: 1.35`（记录仪安装高度）、`focal-px: 900`（以 1280 宽为基准的焦距）、`ref-width: 1280`、`horizon-ratio: 0.42`（地平线位置比例）。
- 目标类别映射与中文名在 `RiskEngine.toChinese()`，覆盖 car / bus / truck / person / bicycle / motorcycle / traffic light / stop sign。
- 局限性如实说明：单目测距假设地面平坦、目标接地点可见，因此对坡道、俯拍、遮挡场景的估计会失真；TTC 只考虑本车速度，不考虑前车运动；模型为 COCO 预训练的 YOLOv8n，未针对园区电动车场景微调，夜间与雨雾条件效果下降。这些都在系统内以文字提示的方式告知使用者，而不是把指标包装成“高精度”。

## 附录 C：Git 提交规划

仓库按开发顺序分阶段提交，便于体现演进过程：

1. 初始化工程与目录说明（README、.gitignore）
2. 后端骨架：启动类、统一返回、异常处理、JWT 与拦截器
3. 数据库脚本与实体、Mapper
4. 后端业务：车辆、检测、预警、统计、用户
5. Python 检测服务与权重说明
6. 前端工程与登录、布局
7. 前端业务页面（工作台、检测、预警、车辆、报表、用户）
8. 演示数据脚本与联调修复
9. 实时预警通道（WebSocket 后端 + 监控页 + 顶部提示）
10. 文档与运行截图
11. 视频抽帧检测（检测服务 `/api/detect-video`、逐帧判定与时间轴）与设备管理模块
12. 权限与界面对齐（预警/设备/统计按人隔离、普通用户菜单与路由收敛、越权 403 校验）
13. 智能能力（接入智谱 GLM：AI 处置建议、自然语言问数、个性化推荐、预警量预测，无 Key 时规则兜底）
14. 界面与文档口径复核（AI 分析区块置顶并精简、去掉与导航重复的按钮、依赖清单与 JWT 实现、术语与截图逐一对照代码校正）
