-- H2 演示数据：密码占位符 {init} 会由 DataInitializer 替换为 123456 的 BCrypt 密文
INSERT INTO sys_user (username, password, real_name, role, status)
VALUES ('admin', '{init}', '系统管理员', 'ADMIN', 1),
       ('operator', '{init}', '巡检员', 'USER', 1);

INSERT INTO vehicle (plate_no, model, driver_name, status, remark)
VALUES ('豫A·D12345', '电动巡逻车 A2', '张工', 1, '园区东区日常巡检'),
       ('豫A·D23456', '电动观光车 T5', '李工', 1, '游客接驳'),
       ('豫A·D34567', '电动物流车 L3', '王工', 0, '维护中');

INSERT INTO device (device_no, name, type, vehicle_id, status, install_date, remark, user_id)
VALUES ('DEV-001', '前视摄像头', 'CAMERA', 1, 1, '2026-03-12', '安装于前挡风玻璃上沿', 1),
       ('DEV-002', '车载终端 T-Box', 'TERMINAL', 1, 1, '2026-03-12', '负责定位与数据回传', 1),
       ('DEV-003', '前视摄像头', 'CAMERA', 2, 1, '2026-04-02', '观光车正面视角，操作员负责', 2),
       ('DEV-004', '毫米波雷达', 'RADAR', 3, 0, '2026-05-18', '随车辆一并维护，暂停使用', 1);
