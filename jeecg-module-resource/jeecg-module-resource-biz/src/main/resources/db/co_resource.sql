-- 资源域建表（模块启动自动执行；完整脚本含商城关联见 db/mianshi/co_resource.sql）

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_resource_category` (
  `id` varchar(32) NOT NULL,
  `parent_id` varchar(32) DEFAULT '0',
  `name` varchar(64) NOT NULL,
  `code` varchar(32) DEFAULT NULL,
  `icon` varchar(255) DEFAULT NULL,
  `sort_no` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_rc_code` (`code`),
  KEY `idx_co_rc_parent` (`parent_id`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源分类';

CREATE TABLE IF NOT EXISTS `co_resource_tag` (
  `id` varchar(32) NOT NULL,
  `name` varchar(32) NOT NULL,
  `use_count` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_rt_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源标签';

CREATE TABLE IF NOT EXISTS `co_resource` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `title` varchar(200) NOT NULL,
  `resource_type` varchar(16) NOT NULL DEFAULT 'PAN',
  `category_id` varchar(32) DEFAULT NULL,
  `pan_type` varchar(16) DEFAULT NULL,
  `pan_url_cipher` varchar(2048) DEFAULT NULL,
  `pan_code_cipher` varchar(512) DEFAULT NULL,
  `file_url` varchar(1024) DEFAULT NULL,
  `description` varchar(2000) DEFAULT NULL,
  `access_type` varchar(24) NOT NULL DEFAULT 'FREE',
  `single_buy_price_fen` int DEFAULT NULL,
  `audit_status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `audit_version` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0,
  `reject_reason` varchar(255) DEFAULT NULL,
  `view_count` int NOT NULL DEFAULT 0,
  `grant_count` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_resource_space` (`space_id`, `status`, `create_time`),
  KEY `idx_co_resource_access` (`access_type`, `status`),
  KEY `idx_co_resource_category` (`category_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一资源';

CREATE TABLE IF NOT EXISTS `co_resource_tag_rel` (
  `id` varchar(32) NOT NULL,
  `resource_id` varchar(32) NOT NULL,
  `tag_id` varchar(32) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_rtr` (`resource_id`, `tag_id`),
  KEY `idx_co_rtr_tag` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源标签关联';

CREATE TABLE IF NOT EXISTS `co_content_resource` (
  `id` varchar(32) NOT NULL,
  `content_type` varchar(16) NOT NULL,
  `content_id` varchar(64) NOT NULL,
  `resource_id` varchar(32) NOT NULL,
  `is_primary` tinyint NOT NULL DEFAULT 0,
  `sort_no` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_cr_content_res` (`content_type`, `content_id`, `resource_id`),
  KEY `idx_co_cr_resource` (`resource_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容关联资源';
