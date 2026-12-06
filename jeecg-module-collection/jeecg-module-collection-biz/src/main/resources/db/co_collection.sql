-- 合集建表（模块启动自动执行；完整脚本见 db/mianshi/co_collection.sql）

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_collection` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `collection_type` varchar(16) NOT NULL COMMENT 'BLOG/VIDEO',
  `title` varchar(200) NOT NULL,
  `summary` varchar(1000) DEFAULT NULL,
  `cover_url` varchar(1024) DEFAULT NULL,
  `access_type` varchar(24) NOT NULL DEFAULT 'FREE',
  `single_buy_enabled` tinyint NOT NULL DEFAULT 0,
  `single_buy_price_fen` int DEFAULT NULL,
  `item_count` int NOT NULL DEFAULT 0,
  `sort_no` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0,
  `audit_status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `audit_version` int NOT NULL DEFAULT 0,
  `reject_reason` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `publish_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_collection_space` (`space_id`, `collection_type`, `status`),
  KEY `idx_co_collection_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容合集';

CREATE TABLE IF NOT EXISTS `co_collection_item` (
  `id` varchar(32) NOT NULL,
  `collection_id` varchar(32) NOT NULL,
  `content_type` varchar(16) NOT NULL COMMENT 'BLOG/VIDEO',
  `content_id` varchar(64) NOT NULL,
  `sort_no` int NOT NULL DEFAULT 0,
  `unlock_with_collection` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_ci_collection_content` (`collection_id`, `content_type`, `content_id`),
  KEY `idx_co_ci_content` (`content_type`, `content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='合集明细';
