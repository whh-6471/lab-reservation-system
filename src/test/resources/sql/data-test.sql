-- 权限集成测试数据：学生 A（101）、学生 B（102）、管理员（103）
INSERT INTO sys_user (id, username, password, real_name, role, student_no, department, status) VALUES
(101, 'student_a', 'not-used-in-integration-test', '学生A', 'STUDENT', '9000001', '计算机学院', 1),
(102, 'student_b', 'not-used-in-integration-test', '学生B', 'STUDENT', '9000002', '计算机学院', 1),
(103, 'test_admin', 'not-used-in-integration-test', '测试管理员', 'ADMIN', 'A9001', '实验室管理中心', 1);

-- 页面级权限测试所需的最小实验室与预约规则
INSERT INTO lab_info (id, code, name, location, capacity, open_start, open_end, description, status) VALUES
(1, 'TEST-LAB-01', '测试实验室', '测试楼 1 层', 30, '08:00:00', '20:00:00', '安全测试用实验室', 'AVAILABLE');

INSERT INTO system_config (id, max_duration_hours, advance_days, booking_rules) VALUES
(1, 4, 7, '测试预约规则');

-- 学生 B 的预约，用于学生 A 越权取消 / 查看详情
INSERT INTO reservation (
    id, lab_id, applicant_id, applicant_name, applicant_role,
    reservation_date, start_time, end_time, title, purpose,
    participant_count, status
) VALUES (
    1, 1, 102, '学生B', 'STUDENT',
    DATEADD('DAY', 1, CURRENT_DATE), '10:00:00', '11:00:00', '权限测试预约', '验证数据归属校验',
    1, 'PENDING'
);
