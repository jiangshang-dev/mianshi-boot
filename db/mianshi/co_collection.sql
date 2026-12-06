-- 双会员与内容付费 · 合集
-- 博客与视频共用一套合集模型；内容可以不属于任何合集
-- 合集允许整合集定价售卖，合集内单篇可保留单独定价，已购单篇再买合集按补差价

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_collection` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `user_id` bigint NOT NULL COMMENT '创建者',
  `collection_type` varchar(16) NOT NULL COMMENT 'BLOG/VIDEO',
  `title` varchar(200) NOT NULL,
  `summary` varchar(1000) DEFAULT NULL,
  `cover_url` varchar(1024) DEFAULT NULL,
  `access_type` varchar(24) NOT NULL DEFAULT 'FREE' COMMENT '整集访问权限',
  `single_buy_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '允许整合集购买',
  `single_buy_price_fen` int DEFAULT NULL COMMENT '合集价格',
  `item_count` int NOT NULL DEFAULT 0,
  `sort_no` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待审/下架 1上架 2驳回',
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
  `unlock_with_collection` tinyint NOT NULL DEFAULT 1 COMMENT '1随合集解锁 0保持单篇权限',
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_ci_collection_content` (`collection_id`, `content_type`, `content_id`),
  KEY `idx_co_ci_content` (`content_type`, `content_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='合集明细';
