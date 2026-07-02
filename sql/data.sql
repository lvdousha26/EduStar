USE edu_star;

INSERT INTO sys_role (id, role_name) VALUES
(1, 'ADMIN'),
(2, 'TEACHER'),
(3, 'STUDENT');

INSERT INTO user (id, username, password, real_name, phone, email, avatar_url, status, last_login_time, create_time, update_time) VALUES
(1,  'admin',           '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统管理员',   '13800000001', 'admin@edustar.com',      NULL, 1, '2026-01-15 08:00:00', '2025-12-01 09:00:00', '2026-01-15 08:00:00'),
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
(1,  1,  1),   -- admin         → ADMIN
(2,  2,  2),   -- teacher_zhang → TEACHER
(3,  3,  2),   -- teacher_chen  → TEACHER
(4,  4,  2),   -- teacher_liu   → TEACHER
(5,  5,  3),   -- student_li    → STUDENT
(6,  6,  3),   -- student_wang  → STUDENT
(7,  7,  3),   -- student_zhao  → STUDENT
(8,  8,  3),   -- student_qian  → STUDENT
(9,  9,  3),   -- student_sun   → STUDENT（禁用）
(10, 10, 3);   -- student_zhou  → STUDENT
