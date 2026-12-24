-- ===========================================================
-- 电动车辅助驾驶感知与预警平台 数据库脚本（MySQL 8.0）
-- 执行方式：mysql -uroot -p < adap_mysql.sql
-- ===========================================================
DROP DATABASE IF EXISTS adap;
CREATE DATABASE adap DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE adap;

-- -----------------------------------------------------------
-- 1. 用户表
-- -----------------------------------------------------------
CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密后的密码',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '姓名',
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：ADMIN 管理员 / USER 操作员',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户表';

-- -----------------------------------------------------------
-- 2. 车辆表
-- -----------------------------------------------------------
CREATE TABLE vehicle (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    plate_no    VARCHAR(20) NOT NULL COMMENT '车牌号',
    model       VARCHAR(50) DEFAULT NULL COMMENT '车型',
    driver_name VARCHAR(50) DEFAULT NULL COMMENT '责任人',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 在用 / 0 停用',
    remark      VARCHAR(200) DEFAULT NULL COMMENT '备注',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '录入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_plate_no (plate_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '电动车档案表';

-- -----------------------------------------------------------
-- 3. 检测任务表
-- -----------------------------------------------------------
CREATE TABLE detection_task (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT       NOT NULL COMMENT '提交人',
    vehicle_id   BIGINT       DEFAULT NULL COMMENT '关联车辆',
    source_name  VARCHAR(200) NOT NULL COMMENT '原始文件名',
    image_path   VARCHAR(300) NOT NULL COMMENT '图片相对路径',
    image_width  INT          DEFAULT NULL COMMENT '图片宽',
    image_height INT          DEFAULT NULL COMMENT '图片高',
    own_speed    DECIMAL(5,1) DEFAULT 0 COMMENT '本车速度 km/h',
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/RUNNING/DONE/FAILED',
    object_count INT          NOT NULL DEFAULT 0 COMMENT '检出目标数',
    risk_level   VARCHAR(10)  DEFAULT NULL COMMENT '最高风险等级 HIGH/MEDIUM/LOW',
    max_score    DECIMAL(5,2) DEFAULT 0 COMMENT '最高风险分',
    cost_ms      INT          DEFAULT 0 COMMENT '推理耗时(毫秒)',
    error_msg    VARCHAR(500) DEFAULT NULL COMMENT '失败原因',
    media_type   VARCHAR(10)  NOT NULL DEFAULT 'IMAGE' COMMENT '素材类型：IMAGE 图片 / VIDEO 视频抽帧',
    frame_count  INT          NOT NULL DEFAULT 1 COMMENT '参与推理的帧数，图片任务为 1',
    duration_ms  INT          DEFAULT 0 COMMENT '视频总时长(毫秒)',
    worst_time_ms INT         DEFAULT 0 COMMENT '风险最高帧的时间点(毫秒)',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    PRIMARY KEY (id),
    KEY idx_task_user (user_id),
    KEY idx_task_time (create_time),
    KEY idx_task_risk (risk_level)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '目标检测任务表';

-- -----------------------------------------------------------
-- 4. 检测目标明细表
-- -----------------------------------------------------------
CREATE TABLE detection_object (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    task_id    BIGINT       NOT NULL COMMENT '所属任务',
    label      VARCHAR(30)  NOT NULL COMMENT '英文类别',
    label_cn   VARCHAR(30)  NOT NULL COMMENT '中文类别',
    class_id   INT          DEFAULT NULL COMMENT '模型类别编号',
    confidence DECIMAL(5,4) NOT NULL COMMENT '置信度 0-1',
    bbox_x     INT          NOT NULL COMMENT '左上角 x',
    bbox_y     INT          NOT NULL COMMENT '左上角 y',
    bbox_w     INT          NOT NULL COMMENT '宽',
    bbox_h     INT          NOT NULL COMMENT '高',
    distance_m DECIMAL(6,2) DEFAULT NULL COMMENT '估算距离(米)',
    risk_level VARCHAR(10)  DEFAULT NULL COMMENT '目标风险等级',
    risk_score DECIMAL(5,2) DEFAULT 0 COMMENT '目标风险分 0-100',
    PRIMARY KEY (id),
    KEY idx_obj_task (task_id),
    KEY idx_obj_label (label)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '检测目标明细表';

-- -----------------------------------------------------------
-- 5. 视频抽帧明细表（仅视频任务有数据，供风险时间轴使用）
-- -----------------------------------------------------------
CREATE TABLE detection_frame (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    task_id      BIGINT      NOT NULL COMMENT '所属任务',
    frame_index  INT         NOT NULL COMMENT '视频原始帧号',
    time_ms      INT         NOT NULL COMMENT '该帧时间点(毫秒)',
    object_count INT         NOT NULL DEFAULT 0 COMMENT '该帧目标数',
    risk_level   VARCHAR(10) DEFAULT NULL COMMENT '该帧最高风险等级',
    max_score    DECIMAL(5,2) DEFAULT 0 COMMENT '该帧最高风险分',
    PRIMARY KEY (id),
    KEY idx_frame_task (task_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '视频抽帧检测明细表';

-- -----------------------------------------------------------
-- 6. 车载设备表
-- -----------------------------------------------------------
CREATE TABLE device (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    device_no    VARCHAR(50) NOT NULL COMMENT '设备编号',
    name         VARCHAR(50) NOT NULL COMMENT '设备名称',
    type         VARCHAR(20) NOT NULL DEFAULT 'CAMERA' COMMENT '类型：CAMERA 摄像头 / TERMINAL 车载终端 / RADAR 雷达',
    vehicle_id   BIGINT      DEFAULT NULL COMMENT '绑定车辆',
    status       TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 在线 / 0 停用',
    install_date DATE        DEFAULT NULL COMMENT '安装日期',
    remark       VARCHAR(200) DEFAULT NULL COMMENT '备注',
    user_id      BIGINT      DEFAULT NULL COMMENT '归属人（登记该设备的用户）',
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '录入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_no (device_no),
    KEY idx_device_vehicle (vehicle_id),
    KEY idx_device_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '车载感知设备表';

-- -----------------------------------------------------------
-- 7. 预警记录表
-- -----------------------------------------------------------
CREATE TABLE warning_record (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    task_id       BIGINT       NOT NULL COMMENT '来源任务',
    vehicle_id    BIGINT       DEFAULT NULL COMMENT '关联车辆',
    plate_no      VARCHAR(20)  DEFAULT NULL COMMENT '车牌号（冗余便于查询）',
    warn_type     VARCHAR(30)  NOT NULL COMMENT '预警类型',
    level         VARCHAR(10)  NOT NULL COMMENT '等级 HIGH/MEDIUM/LOW',
    title         VARCHAR(100) NOT NULL COMMENT '预警标题',
    detail        VARCHAR(300) DEFAULT NULL COMMENT '预警说明',
    object_label  VARCHAR(30)  DEFAULT NULL COMMENT '触发目标类别',
    confidence    DECIMAL(5,4) DEFAULT NULL COMMENT '置信度',
    distance_m    DECIMAL(6,2) DEFAULT NULL COMMENT '触发距离',
    handled       TINYINT      NOT NULL DEFAULT 0 COMMENT '处理状态：0 未处理 / 1 已处理',
    handle_remark VARCHAR(200) DEFAULT NULL COMMENT '处置备注',
    handle_time   DATETIME     DEFAULT NULL COMMENT '处置时间',
    ai_suggestion VARCHAR(500) DEFAULT NULL COMMENT 'AI 处置建议',
    ai_suggestion_time DATETIME DEFAULT NULL COMMENT '建议生成时间',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '产生时间',
    PRIMARY KEY (id),
    KEY idx_warn_task (task_id),
    KEY idx_warn_level (level),
    KEY idx_warn_time (create_time),
    KEY idx_warn_handled (handled)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预警记录表';

-- -----------------------------------------------------------
-- 初始化数据
-- 说明：两个默认账号的密码均为 123456，
--      密码由后端 PasswordEncoder 以 BCrypt 生成，首次启动时若不存在会自动补建，
--      这里先写入占位记录，保证 SQL 脚本可独立导入后直接使用。
-- -----------------------------------------------------------
INSERT INTO sys_user (username, password, real_name, role, status)
VALUES ('admin', '{init}', '系统管理员', 'ADMIN', 1),
       ('a', '{init}', 'X', 'USER', 1);

INSERT INTO vehicle (plate_no, model, driver_name, status, remark)
VALUES ('豫A·D12345', '电动巡逻车 A2', '张工', 1, '园区东区日常巡检'),
       ('豫A·D23456', '电动观光车 T5', '李工', 1, '游客接驳'),
       ('豫A·D34567', '电动物流车 L3', '王工', 0, '维护中');

-- 车载设备初始数据：与上面三辆车对应，导入后设备管理页即有内容
INSERT INTO device (device_no, name, type, vehicle_id, status, install_date, remark, user_id)
VALUES ('DEV-001', '前视摄像头', 'CAMERA', 1, 1, '2026-03-12', '安装于前挡风玻璃上沿', 1),
       ('DEV-002', '车载终端 T-Box', 'TERMINAL', 1, 1, '2026-03-12', '负责定位与数据回传', 1),
       ('DEV-003', '前视摄像头', 'CAMERA', 2, 1, '2026-04-02', '观光车正面视角，操作员负责', 2),
       ('DEV-004', '毫米波雷达', 'RADAR', 3, 0, '2026-05-18', '随车辆一并维护，暂停使用', 1);
