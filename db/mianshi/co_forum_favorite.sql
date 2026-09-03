-- 广场主帖收藏。已有库手动执行。列已存在的 ALTER 报错可忽略。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_forum_favorite` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `post_id` varchar(36) NOT NULL,
  `user_id` bigint NOT NULL,
  `title` varchar(200) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_forum_fav` (`post_id`, `user_id`),
  KEY `idx_co_forum_fav_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广场主帖收藏';

ALTER TABLE `co_forum_post`
  ADD COLUMN `favorite_count` int NOT NULL DEFAULT 0 COMMENT '收藏数' AFTER `reply_count`;
