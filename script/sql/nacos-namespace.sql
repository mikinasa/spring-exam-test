-- 在本机 Nacos(MySQL 持久化，库名 nacos) 中创建 dev 命名空间
-- 用法：mysql -h127.0.0.1 -uroot -petoak < script/sql/nacos-namespace.sql
USE `nacos`;
SET NAMES utf8mb4;

INSERT IGNORE INTO tenant_info (kp, tenant_id, tenant_name, tenant_desc, create_source, gmt_create, gmt_modified)
VALUES ('exam-dev', 'dev', 'dev', '考试系统开发环境', 'nacos', NOW(), NOW());
