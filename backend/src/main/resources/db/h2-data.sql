-- H2 演示数据：密码占位符 {init} 会由 DataInitializer 替换为 123456 的 BCrypt 密文
INSERT INTO sys_user (username, password, real_name, role, status)
VALUES ('admin', '{init}', '系统管理员', 'ADMIN', 1),
       ('operator', '{init}', '巡检员', 'USER', 1);

INSERT INTO vehicle (plate_no, model, driver_name, status, remark)
VALUES ('豫A·D12345', '电动巡逻车 A2', '张工', 1, '园区东区日常巡检'),
       ('豫A·D23456', '电动观光车 T5', '李工', 1, '游客接驳'),
       ('豫A·D34567', '电动物流车 L3', '王工', 0, '维护中');
