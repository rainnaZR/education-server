-- 仅用于本地开发联调：将测试学生账号展示姓名更新为邹邓轩
UPDATE sys_user
SET name = '邹邓轩'
WHERE username = 'student'
  AND role_code = 'STUDENT';
