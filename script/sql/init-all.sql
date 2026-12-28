-- ============================================================
-- 在线考试系统 基础环境初始化 SQL（MySQL 客户端入口）
--
-- 用法（必须在项目根目录执行，因为 SOURCE 使用相对路径）：
--   mysql -h127.0.0.1 -P3306 -uroot -petoak --default-character-set=utf8mb4 < script/sql/init-all.sql
--
-- 说明：
--   1. 仅用于首次初始化；如果 ry-cloud 已存在，不要重复执行本文件
--      如需重装：先 DROP DATABASE `ry-cloud`; 再执行
--   2. 更推荐使用一键脚本，可自动判断是否已初始化并同时发布 Nacos 配置：
--        bash script/init-local.sh            # 首次初始化
--        bash script/init-local.sh --reset    # 删除重建 ry-cloud 后重新初始化
--   3. 本文件包含：统一库 ry-cloud(若依系统表 + 基础数据) + 考试角色/演示账号/清理残留菜单 + Nacos dev 命名空间
--   4. 系统表(sys_*)与考试业务表(exam_*)共用 ry-cloud 库；考试业务表不在本脚本内，由学员按 docs/设计文档.md 自行创建
-- ============================================================

SOURCE script/sql/ry-cloud.sql;
SOURCE script/sql/exam-init.sql;
SOURCE script/sql/nacos-namespace.sql;
