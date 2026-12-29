-- ============================================================
-- 在线考试系统菜单与按钮权限初始化（prd 参考实现）
-- 说明：
--   1. 菜单 ID 使用 7000~7099 段，可重复执行（先删后插）
--   2. 菜单结构：在线考试(目录) -> 题目列表 / 考试列表 / 成绩查询 / 我的考试 / 隐藏答题页与详情页
--   3. 角色授权：100 出题人、101 老师、102 学生；admin 超级管理员拥有全部菜单无需授权
-- ============================================================

USE `ry-cloud`;

DELETE FROM sys_role_menu WHERE menu_id BETWEEN 7000 AND 7099;
DELETE FROM sys_menu WHERE menu_id BETWEEN 7000 AND 7099;

-- 一级目录
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7000, '在线考试', 0, 4, 'exam', NULL, NULL, 1, 0, 'M', '0', '0', NULL, 'edit', 103, 1, NOW(), NULL, NULL, '在线考试系统目录');

-- 题目列表（出题人）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7010, '题目列表', 7000, 1, 'question', 'exam/question/index', NULL, 1, 0, 'C', '0', '0', 'exam:question:list', 'list', 103, 1, NOW(), NULL, NULL, '题库管理');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7011, '题目查询', 7010, 1, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:question:query', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7012, '题目新增', 7010, 2, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:question:add', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7013, '题目修改', 7010, 3, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:question:edit', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7014, '题目删除', 7010, 4, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:question:remove', '#', 103, 1, NOW(), NULL, NULL, '');

-- 考试列表（老师）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7020, '考试列表', 7000, 2, 'paper', 'exam/paper/index', NULL, 1, 0, 'C', '0', '0', 'exam:paper:list', 'form', 103, 1, NOW(), NULL, NULL, '考试管理');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7021, '考试查询', 7020, 1, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:paper:query', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7022, '考试新增', 7020, 2, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:paper:add', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7023, '考试修改', 7020, 3, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:paper:edit', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7024, '考试删除', 7020, 4, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:paper:remove', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7025, '考试发布', 7020, 5, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:paper:publish', '#', 103, 1, NOW(), NULL, NULL, '');

-- 成绩查询（老师）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7030, '成绩查询', 7000, 3, 'score', 'exam/score/index', NULL, 1, 0, 'C', '0', '0', 'exam:result:list', 'chart', 103, 1, NOW(), NULL, NULL, '教师成绩查询');

-- 我的考试（学生）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7040, '我的考试', 7000, 4, 'my', 'exam/my/index', NULL, 1, 0, 'C', '0', '0', 'exam:my:list', 'guide', 103, 1, NOW(), NULL, NULL, '学生考试列表');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7041, '开始考试', 7040, 1, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:my:start', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7042, '保存答案', 7040, 2, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:my:save', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7043, '交卷', 7040, 3, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:my:submit', '#', 103, 1, NOW(), NULL, NULL, '');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7044, '成绩详情', 7040, 4, '', NULL, NULL, 1, 0, 'F', '0', '0', 'exam:my:query', '#', 103, 1, NOW(), NULL, NULL, '');

-- 隐藏页面：答题页、成绩详情页
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7050, '答题页', 7000, 5, 'my/take', 'exam/my/take/index', NULL, 1, 0, 'C', '1', '0', NULL, '#', 103, 1, NOW(), NULL, NULL, '隐藏页面：学生答题');
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (7051, '成绩详情页', 7000, 6, 'my/detail', 'exam/my/detail/index', NULL, 1, 0, 'C', '1', '0', NULL, '#', 103, 1, NOW(), NULL, NULL, '隐藏页面：学生成绩详情');

-- 角色授权：100 出题人（题库）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(100, 7000), (100, 7010), (100, 7011), (100, 7012), (100, 7013), (100, 7014);

-- 角色授权：101 老师（组卷 + 成绩查询）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(101, 7000), (101, 7020), (101, 7021), (101, 7022), (101, 7023), (101, 7024), (101, 7025), (101, 7030);

-- 角色授权：102 学生（我的考试 + 答题/详情隐藏页）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(102, 7000), (102, 7040), (102, 7041), (102, 7042), (102, 7043), (102, 7044), (102, 7050), (102, 7051);
