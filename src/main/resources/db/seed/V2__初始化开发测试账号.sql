-- 仅用于本地开发联调的测试账号，密码均为 123456（BCrypt 加密）
INSERT INTO sys_user (username, password, name, avatar, role_code, status)
VALUES ('admin', '$2a$10$E2B5dzCifh30/6WgSgnpTuwvM3Z5La9lV7Ah3KK5fbem2EguOEed.', '管理员', NULL, 'ADMIN', 1),
       ('student', '$2a$10$E2B5dzCifh30/6WgSgnpTuwvM3Z5La9lV7Ah3KK5fbem2EguOEed.', '学生', NULL, 'STUDENT', 1);
