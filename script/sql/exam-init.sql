-- ============================================================
-- 考试系统初始化脚本（在 ry-cloud 初始化之后执行，可重复执行）
-- 用法：mysql -h127.0.0.1 -uroot -petoak --default-character-set=utf8mb4 < script/sql/exam-init.sql
-- 内容：
--   1. 初始化三个业务角色：出题人/老师/学生
--   2. 初始化各角色的演示账号（密码统一为 admin123）
--   3. 清理已裁剪模块（代码生成/工作流/演示/文件服务/SnailJob）的残留菜单
-- 说明：系统表与考试业务表统一在 ry-cloud 库中，考试业务表由学员按设计文档自行创建
-- ============================================================

USE `ry-cloud`;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 1. 业务角色
-- ------------------------------------------------------------
INSERT IGNORE INTO sys_role (role_id, tenant_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_dept, create_by, create_time, remark)
VALUES
(100, '000000', '出题人', 'setter',  10, '1', 1, 1, '0', '0', 103, 1, NOW(), '负责维护题库'),
(101, '000000', '老师',   'teacher', 11, '1', 1, 1, '0', '0', 103, 1, NOW(), '负责组卷与考试管理'),
(102, '000000', '学生',   'student', 12, '5', 1, 1, '0', '0', 103, 1, NOW(), '参加考试并查看成绩');

-- ------------------------------------------------------------
-- 2. 演示账号（密码统一为 admin123）
-- ------------------------------------------------------------
INSERT IGNORE INTO sys_user (user_id, tenant_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, login_ip, login_date, create_dept, create_by, create_time, remark)
VALUES
(100, '000000', 103, 'setter01',  '出题人01', 'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), '演示账号-出题人'),
(101, '000000', 103, 'teacher01', '老师01',   'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), '演示账号-老师'),
(102, '000000', 103, 'student01', '学生01',   'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), '演示账号-学生'),
(103, '000000', 103, 'student02', '学生02',   'sys_user', '', '', '0', NULL, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '', NULL, 103, 1, NOW(), '演示账号-学生');

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
(100, 100),
(101, 101),
(102, 102),
(103, 102);

-- ------------------------------------------------------------
-- 3. 清理已裁剪模块的菜单（代码生成/演示/工作流/文件服务/SnailJob/Admin监控）
-- ------------------------------------------------------------
WITH RECURSIVE menu_tree AS (
    SELECT menu_id FROM sys_menu WHERE menu_id IN (3, 5, 110, 113, 118, 133, 11616, 11618)
    UNION ALL
    SELECT m.menu_id FROM sys_menu m INNER JOIN menu_tree t ON m.parent_id = t.menu_id
)
DELETE m FROM sys_menu m INNER JOIN menu_tree t ON m.menu_id = t.menu_id;

DELETE FROM sys_role_menu WHERE menu_id NOT IN (SELECT menu_id FROM sys_menu);

-- Nacos 控制台地址指向本机 Nacos 控制台端口
UPDATE sys_menu SET path = 'http://localhost:18080' WHERE menu_id = 112;
