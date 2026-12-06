-- 双会员与内容付费 · 大文件分片上传
-- 分片明细优先使用存储侧 Multipart（S3/RustFS）或临时目录 + Redis 位图
-- 仅需要审计时落 co_file_upload_part，避免大表

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_file_upload` (
  `id` varchar(32) NOT NULL COMMENT 'uploadId',
  `user_id` bigint DEFAULT NULL,
  `file_name` varchar(255) NOT NULL,
  `file_size` bigint NOT NULL,
  `sha256` char(64) DEFAULT NULL,
  `chunk_size` int NOT NULL,
  `chunk_total` int NOT NULL,
  `uploaded_count` int NOT NULL DEFAULT 0,
  `biz` varchar(64) DEFAULT NULL,
  `storage_type` varchar(16) NOT NULL COMMENT 'local/minio/rustfs/alioss/s3',
  `object_key` varchar(512) DEFAULT NULL,
  `s3_upload_id` varchar(255) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0上传中 1合并中 2完成 3失败 4已取消',
  `file_url` varchar(1024) DEFAULT NULL,
  `expire_time` datetime DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_fu_sha` (`sha256`, `file_size`),
  KEY `idx_co_fu_user` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分片上传任务';

CREATE TABLE IF NOT EXISTS `co_file_upload_part` (
  `id` varchar(32) NOT NULL,
  `upload_id` varchar(32) NOT NULL,
  `part_no` int NOT NULL COMMENT '分片序号，从1开始',
  `etag` varchar(128) DEFAULT NULL,
  `size` bigint NOT NULL DEFAULT 0,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_fup_upload_part` (`upload_id`, `part_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分片上传明细';
