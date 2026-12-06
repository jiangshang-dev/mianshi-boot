-- 双会员与内容付费 · 内容权限域
-- 内容授权（单独购买）+ 博客/论坛扩列 + 视频表 + 历史 vip_only 数据迁移
-- 已有库执行一次；ALTER 列已存在会报错，忽略即可
-- 迁移原则：只加列不删列，vip_only / vip_preview 保留一个版本只读兼容

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 内容授权 / 单独购买
-- 同一用户同一内容只保留一条有效授权；退款置 status=2，不物理删除
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_content_grant` (
  `id` varchar(32) NOT NULL,
  `user_id` bigint NOT NULL,
  `content_type` varchar(16) NOT NULL COMMENT 'BLOG/FORUM/VIDEO/COLUMN/RESOURCE/COLLECTION',
  `content_id` varchar(64) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `grant_type` varchar(16) NOT NULL COMMENT 'SINGLE_BUY/ADMIN/SPACE_VIP/PLATFORM_VIP',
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

-- ---------------------------------------------------------------------------
-- 2. 专栏文章扩展（access_type 与 protect_scope 分离）
-- ---------------------------------------------------------------------------
ALTER TABLE `co_blog_article`
  ADD COLUMN `space_id` varchar(32) DEFAULT NULL COMMENT '所属空间' AFTER `category_id`,
  ADD COLUMN `collection_id` varchar(32) DEFAULT NULL COMMENT '所属合集，可空' AFTER `space_id`,
  ADD COLUMN `access_type` varchar(24) NOT NULL DEFAULT 'FREE' COMMENT '访问权限' AFTER `summary`,
  ADD COLUMN `protect_scope` varchar(16) NOT NULL DEFAULT 'FULL' COMMENT '保护范围' AFTER `access_type`,
  ADD COLUMN `single_buy_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '允许单独购买' AFTER `protect_scope`,
  ADD COLUMN `single_buy_price_fen` int DEFAULT NULL COMMENT '单独购买价格' AFTER `single_buy_enabled`,
  ADD COLUMN `paid_content` mediumtext COMMENT '付费正文，仅授权后返回' AFTER `content`,
  ADD COLUMN `audit_status` varchar(16) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态' AFTER `status`,
  ADD COLUMN `audit_version` int NOT NULL DEFAULT 0 COMMENT '内容版本号' AFTER `audit_status`,
  ADD KEY `idx_co_blog_art_space` (`space_id`, `status`, `create_time`),
  ADD KEY `idx_co_blog_art_access` (`access_type`, `status`);

-- ---------------------------------------------------------------------------
-- 3. 广场主帖扩展
-- ---------------------------------------------------------------------------
ALTER TABLE `co_forum_post`
  ADD COLUMN `space_id` varchar(32) DEFAULT NULL COMMENT '所属空间' AFTER `category_id`,
  ADD COLUMN `access_type` varchar(24) NOT NULL DEFAULT 'FREE' COMMENT '访问权限' AFTER `content`,
  ADD COLUMN `protect_scope` varchar(16) NOT NULL DEFAULT 'FULL' COMMENT '保护范围' AFTER `access_type`,
  ADD COLUMN `single_buy_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '允许单独购买' AFTER `protect_scope`,
  ADD COLUMN `single_buy_price_fen` int DEFAULT NULL COMMENT '单独购买价格' AFTER `single_buy_enabled`,
  ADD COLUMN `paid_content` text COMMENT '付费正文' AFTER `content`,
  ADD COLUMN `audit_status` varchar(16) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态' AFTER `status`,
  ADD COLUMN `audit_version` int NOT NULL DEFAULT 0 COMMENT '内容版本号' AFTER `audit_status`,
  ADD KEY `idx_co_forum_post_space` (`space_id`, `status`, `create_time`);

-- ---------------------------------------------------------------------------
-- 4. 视频表（storage_type 跟随 jeecg.uploadType；vod_video_id 仅兼容历史阿里云 VOD）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_video` (
  `id` varchar(32) NOT NULL,
  `space_id` varchar(32) DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `category_id` varchar(32) DEFAULT NULL,
  `collection_id` varchar(32) DEFAULT NULL COMMENT '所属合集，可空',
  `title` varchar(200) NOT NULL,
  `summary` varchar(500) DEFAULT NULL,
  `cover_url` varchar(1024) DEFAULT NULL,
  `storage_type` varchar(16) NOT NULL DEFAULT 'alioss' COMMENT 'local/minio/rustfs/alioss/s3',
  `vod_video_id` varchar(64) DEFAULT NULL COMMENT '历史阿里云 VOD 视频ID，仅兼容播放',
  `object_key` varchar(512) DEFAULT NULL COMMENT '对象存储 key',
  `video_url` varchar(1024) DEFAULT NULL COMMENT '播放地址',
  `duration_sec` int DEFAULT NULL,
  `preview_seconds` int DEFAULT NULL COMMENT '试看秒数',
  `access_type` varchar(24) NOT NULL DEFAULT 'FREE',
  `protect_scope` varchar(16) NOT NULL DEFAULT 'FULL',
  `single_buy_enabled` tinyint NOT NULL DEFAULT 0,
  `single_buy_price_fen` int DEFAULT NULL,
  `audit_status` varchar(16) NOT NULL DEFAULT 'PENDING',
  `audit_version` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待审/下架 1已上架 2驳回',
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

-- ---------------------------------------------------------------------------
-- 5. 历史会员文章一次性迁移
-- vip_only=1：正文搬入 paid_content，content 只保留预览；权限置为 PLATFORM_VIP + PARTIAL
-- 幂等：仅在 paid_content 为空时迁移，避免覆盖新发布内容
-- ---------------------------------------------------------------------------
UPDATE `co_blog_article`
SET `paid_content` = `content`,
    `content` = COALESCE(NULLIF(`vip_preview`, ''), LEFT(`content`, 400)),
    `access_type` = 'PLATFORM_VIP',
    `protect_scope` = 'PARTIAL',
    `audit_status` = 'APPROVED'
WHERE `vip_only` = 1
  AND (`paid_content` IS NULL OR `paid_content` = '');
