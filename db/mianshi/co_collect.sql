-- 智能采集任务 + 知识库素材
-- 库：mianshi（与 application-dev.yml 的 MYSQL_DB 一致）
-- 手动执行，启动类不再建表。
-- mysql -u root -p mianshi < db/mianshi/co_collect.sql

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
