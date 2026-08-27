-- 智能采集任务 + 知识库素材（仅建表，不插菜单、不改任务状态）
-- 库：mianshi（与 application-dev.yml 的 MYSQL_DB 一致）
-- 本脚本不会被启动类执行。需要时自己在客户端跑。
-- 菜单请在「系统管理 → 菜单管理」自行新增；字段参考 db/mianshi/co_mianshi_admin_menu.sql
--   知识库：组件 mianshi/material/index ，路由 /mianshi/material
--   智能采集：组件 mianshi/collect/index ，路由 /mianshi/collect

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_collect_task` (
  `id` varchar(64) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `group_name` varchar(64) DEFAULT NULL,
  `category_id` varchar(64) DEFAULT NULL,
  `category_name` varchar(64) DEFAULT NULL,
  `sources` varchar(128) DEFAULT NULL,
  `keyword` varchar(128) DEFAULT NULL,
  `limit_num` int DEFAULT 30,
  `publish_status` tinyint(1) DEFAULT 0,
  `status` varchar(16) DEFAULT NULL,
  `raw_count` int DEFAULT 0,
  `inserted_count` int DEFAULT 0,
  `skipped_count` int DEFAULT 0,
  `message` varchar(1000) DEFAULT NULL,
  `started_at` datetime DEFAULT NULL,
  `finished_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_status_time` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题库智能采集任务';

CREATE TABLE IF NOT EXISTS `co_material` (
  `id` varchar(64) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(128) DEFAULT NULL,
  `file_url` varchar(512) DEFAULT NULL,
  `file_name` varchar(255) DEFAULT NULL,
  `file_type` varchar(16) DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_material_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题库知识库素材';
