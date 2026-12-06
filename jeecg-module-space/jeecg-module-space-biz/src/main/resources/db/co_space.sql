-- 空间域建表（模块启动自动执行；只含 CREATE TABLE IF NOT EXISTS）
-- 完整迁移脚本（含菜单）见 db/mianshi/co_space.sql

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_space` (
  `id` varchar(32) NOT NULL COMMENT '空间ID',
  `user_id` bigint NOT NULL COMMENT '空间所有者用户ID',
  `name` varchar(64) NOT NULL COMMENT '空间名称，默认取昵称',
  `avatar` varchar(512) DEFAULT NULL COMMENT '空间头像',
  `cover_url` varchar(1024) DEFAULT NULL COMMENT '空间封面',
  `intro` varchar(500) DEFAULT NULL COMMENT '空间简介',
  `announcement` varchar(1000) DEFAULT NULL COMMENT '空间公告',
  `member_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '0未开通 1正常 2平台停用',
  `member_apply_status` tinyint NOT NULL DEFAULT 0 COMMENT '0未申请 1审核中 2通过 3驳回',
  `member_apply_reason` varchar(255) DEFAULT NULL COMMENT '申请说明',
  `member_audit_reason` varchar(255) DEFAULT NULL COMMENT '审核意见',
  `member_apply_time` datetime DEFAULT NULL,
  `member_audit_by` varchar(50) DEFAULT NULL,
  `member_audit_time` datetime DEFAULT NULL,
  `show_blog` tinyint NOT NULL DEFAULT 1,
  `show_forum` tinyint NOT NULL DEFAULT 1,
  `show_resource` tinyint NOT NULL DEFAULT 1,
  `show_video` tinyint NOT NULL DEFAULT 1,
  `show_column` tinyint NOT NULL DEFAULT 1,
  `follower_count` int NOT NULL DEFAULT 0,
  `blog_count` int NOT NULL DEFAULT 0,
  `post_count` int NOT NULL DEFAULT 0,
  `resource_count` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_space_user` (`user_id`),
  KEY `idx_co_space_member` (`member_enabled`, `member_apply_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='博主空间';

CREATE TABLE IF NOT EXISTS `co_space_member_plan` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) NOT NULL,
  `code` varchar(32) NOT NULL,
  `name` varchar(64) NOT NULL,
  `subtitle` varchar(255) DEFAULT NULL,
  `duration_days` int NOT NULL DEFAULT 30 COMMENT '有效天数，必须大于0',
  `price_fen` int NOT NULL DEFAULT 0,
  `original_price_fen` int DEFAULT NULL,
  `benefits` varchar(2000) DEFAULT NULL,
  `sort_no` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_smp_space_code` (`space_id`, `code`),
  KEY `idx_co_smp_space_status` (`space_id`, `status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='空间会员套餐';

CREATE TABLE IF NOT EXISTS `co_space_member` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `plan_id` varchar(32) DEFAULT NULL,
  `plan_code` varchar(32) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 1,
  `start_time` datetime DEFAULT NULL,
  `end_time` datetime DEFAULT NULL,
  `last_order_id` varchar(32) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_sm_space_user` (`space_id`, `user_id`),
  KEY `idx_co_sm_user` (`user_id`, `status`),
  KEY `idx_co_sm_space_end` (`space_id`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='空间会员当前状态';

CREATE TABLE IF NOT EXISTS `co_space_member_record` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `plan_id` varchar(32) DEFAULT NULL,
  `plan_code` varchar(32) DEFAULT NULL,
  `order_id` varchar(32) DEFAULT NULL,
  `source` varchar(32) NOT NULL,
  `start_time` datetime DEFAULT NULL,
  `end_time` datetime DEFAULT NULL,
  `amount_fen` int DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_smr_order` (`order_id`),
  KEY `idx_co_smr_space_user` (`space_id`, `user_id`, `create_time`),
  KEY `idx_co_smr_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='空间会员开通流水';

CREATE TABLE IF NOT EXISTS `co_user_follow` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `space_id` varchar(32) NOT NULL,
  `target_user_id` bigint NOT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_uf_user_space` (`user_id`, `space_id`),
  KEY `idx_co_uf_target` (`target_user_id`),
  KEY `idx_co_uf_space` (`space_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户关注博主';
