-- 内容权限域建表（模块启动自动执行；只含 CREATE TABLE IF NOT EXISTS）
-- 扩列与历史数据迁移见 db/mianshi/co_content_access.sql

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_content_grant` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `content_type` varchar(16) NOT NULL,
  `content_id` varchar(64) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `grant_type` varchar(16) NOT NULL,
  `order_id` varchar(32) DEFAULT NULL,
  `start_time` datetime DEFAULT NULL,
  `end_time` datetime DEFAULT NULL COMMENT 'NULL=永久',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1有效 2已撤销',
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_cg_order_content` (`order_id`, `content_type`, `content_id`),
  UNIQUE KEY `uk_co_cg_user_content` (`user_id`, `content_type`, `content_id`),
  KEY `idx_co_cg_user` (`user_id`, `status`),
  KEY `idx_co_cg_content` (`content_type`, `content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容授权/单独购买';

CREATE TABLE IF NOT EXISTS `co_video` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `category_id` varchar(32) DEFAULT NULL,
  `collection_id` varchar(32) DEFAULT NULL,
  `title` varchar(200) NOT NULL,
  `summary` varchar(500) DEFAULT NULL,
  `cover_url` varchar(1024) DEFAULT NULL,
  `storage_type` varchar(16) NOT NULL DEFAULT 'alioss',
  `vod_video_id` varchar(64) DEFAULT NULL COMMENT '历史阿里云 VOD 视频ID',
  `object_key` varchar(512) DEFAULT NULL,
  `video_url` varchar(1024) DEFAULT NULL,
  `duration_sec` int DEFAULT NULL,
  `preview_seconds` int DEFAULT NULL,
  `access_type` varchar(24) NOT NULL DEFAULT 'FREE',
  `protect_scope` varchar(16) NOT NULL DEFAULT 'FULL',
  `single_buy_enabled` tinyint NOT NULL DEFAULT 0,
  `single_buy_price_fen` int DEFAULT NULL,
  `audit_status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `audit_version` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0,
  `reject_reason` varchar(255) DEFAULT NULL,
  `view_count` int NOT NULL DEFAULT 0,
  `like_count` int NOT NULL DEFAULT 0,
  `comment_count` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `publish_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_video_space` (`space_id`, `status`, `publish_time`),
  KEY `idx_co_video_access` (`access_type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='视频';
