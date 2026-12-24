-- H2（MySQL 兼容模式）建表脚本，仅用于演示 profile
DROP TABLE IF EXISTS warning_record;
DROP TABLE IF EXISTS detection_frame;
DROP TABLE IF EXISTS device;
DROP TABLE IF EXISTS detection_object;
DROP TABLE IF EXISTS detection_task;
DROP TABLE IF EXISTS vehicle;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(100) NOT NULL,
    real_name   VARCHAR(50),
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER',
    status      TINYINT      NOT NULL DEFAULT 1,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
CREATE UNIQUE INDEX uk_username ON sys_user (username);

CREATE TABLE vehicle (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    plate_no    VARCHAR(20) NOT NULL,
    model       VARCHAR(50),
    driver_name VARCHAR(50),
    status      TINYINT     NOT NULL DEFAULT 1,
    remark      VARCHAR(200),
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
CREATE UNIQUE INDEX uk_plate_no ON vehicle (plate_no);

CREATE TABLE detection_task (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    vehicle_id   BIGINT,
    source_name  VARCHAR(200) NOT NULL,
    image_path   VARCHAR(300) NOT NULL,
    image_width  INT,
    image_height INT,
    own_speed    DECIMAL(5,1) DEFAULT 0,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    object_count INT          NOT NULL DEFAULT 0,
    risk_level   VARCHAR(10),
    max_score    DECIMAL(5,2) DEFAULT 0,
    cost_ms      INT          DEFAULT 0,
    error_msg    VARCHAR(500),
    media_type   VARCHAR(10)  NOT NULL DEFAULT 'IMAGE',
    frame_count  INT          NOT NULL DEFAULT 1,
    duration_ms  INT          DEFAULT 0,
    worst_time_ms INT         DEFAULT 0,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE detection_object (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    task_id    BIGINT       NOT NULL,
    label      VARCHAR(30)  NOT NULL,
    label_cn   VARCHAR(30)  NOT NULL,
    class_id   INT,
    confidence DECIMAL(5,4) NOT NULL,
    bbox_x     INT          NOT NULL,
    bbox_y     INT          NOT NULL,
    bbox_w     INT          NOT NULL,
    bbox_h     INT          NOT NULL,
    distance_m DECIMAL(6,2),
    risk_level VARCHAR(10),
    risk_score DECIMAL(5,2) DEFAULT 0,
    PRIMARY KEY (id)
);
CREATE INDEX idx_obj_task ON detection_object (task_id);

CREATE TABLE warning_record (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    task_id       BIGINT       NOT NULL,
    vehicle_id    BIGINT,
    plate_no      VARCHAR(20),
    warn_type     VARCHAR(30)  NOT NULL,
    level         VARCHAR(10)  NOT NULL,
    title         VARCHAR(100) NOT NULL,
    detail        VARCHAR(300),
    object_label  VARCHAR(30),
    confidence    DECIMAL(5,4),
    distance_m    DECIMAL(6,2),
    handled       TINYINT      NOT NULL DEFAULT 0,
    handle_remark VARCHAR(200),
    handle_time   DATETIME,
    ai_suggestion VARCHAR(500),
    ai_suggestion_time DATETIME,
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
CREATE INDEX idx_warn_task ON warning_record (task_id);
CREATE INDEX idx_warn_level ON warning_record (level);

CREATE TABLE detection_frame (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    task_id      BIGINT      NOT NULL,
    frame_index  INT         NOT NULL,
    time_ms      INT         NOT NULL,
    object_count INT         NOT NULL DEFAULT 0,
    risk_level   VARCHAR(10),
    max_score    DECIMAL(5,2) DEFAULT 0,
    PRIMARY KEY (id)
);
CREATE INDEX idx_frame_task ON detection_frame (task_id);

CREATE TABLE device (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    device_no    VARCHAR(50) NOT NULL,
    name         VARCHAR(50) NOT NULL,
    type         VARCHAR(20) NOT NULL DEFAULT 'CAMERA',
    vehicle_id   BIGINT,
    status       TINYINT     NOT NULL DEFAULT 1,
    install_date DATE,
    remark       VARCHAR(200),
    user_id      BIGINT,
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
CREATE UNIQUE INDEX uk_device_no ON device (device_no);
