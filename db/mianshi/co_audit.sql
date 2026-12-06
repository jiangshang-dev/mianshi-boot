-- 双会员与内容付费 · 内容审核
-- 全部 UGC 版本化送审；第三方异常转 MANUAL_REVIEW，禁止自动放行
-- 内容每次保存 audit_version + 1，并写一条审核任务；消费结果时比对版本号

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_content_audit` (
  `id` varchar(32) NOT NULL,
  `biz_type` varchar(24) NOT NULL COMMENT 'BLOG/FORUM/FORUM_REPLY/BLOG_COMMENT/VIDEO/RESOURCE/SPACE',
  `biz_id` varchar(64) NOT NULL,
  `version_no` int NOT NULL DEFAULT 0 COMMENT '内容版本号',
  `content_hash` char(64) DEFAULT NULL COMMENT '送审内容摘要',
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/APPROVED/REJECTED/MANUAL_REVIEW/FAILED',
  `provider` varchar(16) DEFAULT 'aliyun',
  `provider_request_id` varchar(128) DEFAULT NULL,
  `reason` varchar(512) DEFAULT NULL,
  `retry_count` int NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_audit_biz_ver` (`biz_type`, `biz_id`, `version_no`),
  KEY `idx_co_audit_status` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容审核任务';
