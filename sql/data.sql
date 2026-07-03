USE edu_star;

INSERT INTO sys_role (id, role_name) VALUES
(1, 'TEACHER'),
(2, 'STUDENT');

INSERT INTO user (id, username, password, real_name, phone, email, avatar_url, status, last_login_time, create_time, update_time) VALUES
(1,  'teacher_admin',   '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统教师',     '13800000001', 'admin@edustar.com',      NULL, 1, '2026-01-15 08:00:00', '2025-12-01 09:00:00', '2026-01-15 08:00:00'),
(2,  'teacher_zhang',   '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '张教授',       '13800000002', 'zhang@edustar.com',      NULL, 1, '2026-01-15 09:30:00', '2025-12-02 10:00:00', '2026-01-15 09:30:00'),
(3,  'teacher_chen',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '陈老师',       '13800000003', 'chen@edustar.com',       NULL, 1, '2026-01-14 16:45:00', '2025-12-03 08:30:00', '2026-01-14 16:45:00'),
(4,  'teacher_liu',     '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '刘老师',       '13800000004', 'liu@edustar.com',        NULL, 1, '2026-01-13 10:00:00', '2025-12-04 11:00:00', '2026-01-13 10:00:00'),
(5,  'student_li',      '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李同学',       '13800000005', 'li@edustar.com',         NULL, 1, '2026-01-15 10:15:00', '2025-12-05 13:00:00', '2026-01-15 10:15:00'),
(6,  'student_wang',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '王同学',       '13800000006', 'wang@edustar.com',       NULL, 1, '2026-01-14 14:00:00', '2025-12-06 14:00:00', '2026-01-14 14:00:00'),
(7,  'student_zhao',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '赵同学',       '13800000007', 'zhao@edustar.com',       NULL, 1, '2026-01-13 11:20:00', '2025-12-07 15:00:00', '2026-01-13 11:20:00'),
(8,  'student_qian',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '钱同学',       '13800000008', 'qian@edustar.com',       NULL, 1, '2026-01-12 09:00:00', '2025-12-08 16:00:00', '2026-01-12 09:00:00'),
(9,  'student_sun',     '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '孙同学',       '13800000009', 'sun@edustar.com',        NULL, 0, NULL,                    '2025-12-09 10:00:00', '2025-12-09 10:00:00'),
(10, 'student_zhou',    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '周同学',       '13800000010', 'zhou@edustar.com',       NULL, 1, '2026-01-10 15:30:00', '2025-12-10 09:00:00', '2026-01-10 15:30:00');

INSERT INTO user_role (id, user_id, role_id) VALUES
(1,  1,  1),   -- teacher_admin → TEACHER
(2,  2,  1),   -- teacher_zhang → TEACHER
(3,  3,  1),   -- teacher_chen  → TEACHER
(4,  4,  1),   -- teacher_liu   → TEACHER
(5,  5,  2),   -- student_li    → STUDENT
(6,  6,  2),   -- student_wang  → STUDENT
(7,  7,  2),   -- student_zhao  → STUDENT
(8,  8,  2),   -- student_qian  → STUDENT
(9,  9,  2),   -- student_sun   → STUDENT（禁用）
(10, 10, 2);   -- student_zhou  → STUDENT

INSERT INTO announcement (id, title, content, publisher_id, scope, class_id, status, create_time, update_time) VALUES
(1, '关于期末考试安排的通知', '各位同学：\n\n本学期期末考试将于2026年1月20日至1月25日进行，请同学们提前做好复习准备。\n\n具体考试安排如下：\n- 1月20日：数据结构\n- 1月22日：操作系统\n- 1月25日：计算机网络\n\n请携带学生证准时参加考试。\n\n教务处\n2026年1月10日', 2, 'ALL', NULL, 1, '2026-01-10 09:00:00', '2026-01-10 09:00:00'),
(2, '软件工程1班实验课调课通知', '软件工程1班的同学请注意：\n\n原定于1月16日（周四）下午的实验课因故调整至1月17日（周五）上午9:00-11:30，地点不变（实验楼A302）。\n\n请相互转告，按时参加。\n\n张教授\n2026年1月12日', 2, 'CLASS', 1, 1, '2026-01-12 14:00:00', '2026-01-12 14:00:00'),
(3, '寒假课程资源开放通知', '各位同学：\n\n寒假期间（1月27日-2月20日），平台所有课程资源将继续开放访问。\n\n推荐寒假学习计划：\n1. 回顾本学期薄弱知识点\n2. 预习下学期课程内容\n3. 参与闯关学习挑战，赢取金币奖励\n\n祝大家寒假愉快！\n\n计算机智慧教育平台\n2026年1月15日', 1, 'ALL', NULL, 1, '2026-01-15 08:00:00', '2026-01-15 08:00:00');

INSERT INTO file_metadata (id, original_name, stored_name, file_type, file_size, url, uploader_id, uploader_name, business_type, business_id, version, deleted, create_time, update_time) VALUES
(1, "Git代码管理规范.md","60691600b9fa499bb6b38bc284d3653d.md","text/markdown",6051,"/files/60691600b9fa499bb6b38bc284d3653d.md",5,"李同学","homework",12345,1,0,"2026-07-03 16:19:03","2026-07-03 16:19:03");

