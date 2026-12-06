-- 视频点赞/点踩与多级评论
-- 应用启动时自动执行，可重复执行（重复的 ALTER 报错会被 continueOnError 忽略）

SET NAMES utf8mb4;

ALTER TABLE `co_video` ADD COLUMN `dislike_count` INT NOT NULL DEFAULT 0;
ALTER TABLE `co_video` ADD COLUMN `show_like_dislike` TINYINT NOT NULL DEFAULT 1 COMMENT '是否展示点赞点踩数：1展示 0隐藏';
ALTER TABLE `co_video` ADD COLUMN `favorite_count` INT NOT NULL DEFAULT 0;
ALTER TABLE `co_video` ADD COLUMN `tags` VARCHAR(500) NOT NULL DEFAULT '' COMMENT '标签，逗号分隔';

CREATE TABLE IF NOT EXISTS `co_video_favorite` (
  `id` VARCHAR(32) NOT NULL,
  `video_id` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_video_fav_user` (`video_id`, `user_id`),
  KEY `idx_video_fav_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频收藏';

CREATE TABLE IF NOT EXISTS `co_video_author_follow` (
  `id` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL COMMENT '关注者',
  `target_user_id` BIGINT NOT NULL COMMENT '被关注UP主',
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_video_follow_user_target` (`user_id`, `target_user_id`),
  KEY `idx_video_follow_target` (`target_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频UP主关注';

CREATE TABLE IF NOT EXISTS `co_video_like` (
  `id` VARCHAR(32) NOT NULL,
  `video_id` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `vote` TINYINT NOT NULL COMMENT '1赞 -1踩',
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_video_like_user` (`video_id`, `user_id`),
  KEY `idx_video_like_video` (`video_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频点赞点踩';

CREATE TABLE IF NOT EXISTS `co_video_comment` (
  `id` VARCHAR(32) NOT NULL,
  `video_id` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `parent_id` VARCHAR(32) DEFAULT NULL,
  `root_id` VARCHAR(32) DEFAULT NULL,
  `reply_to_user_id` BIGINT DEFAULT NULL,
  `reply_to_nickname` VARCHAR(64) DEFAULT NULL,
  `content` VARCHAR(1000) NOT NULL,
  `like_count` INT NOT NULL DEFAULT 0,
  `dislike_count` INT NOT NULL DEFAULT 0,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0隐藏',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_video_comment_video` (`video_id`),
  KEY `idx_video_comment_root` (`root_id`),
  KEY `idx_video_comment_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频评论（多级）';

CREATE TABLE IF NOT EXISTS `co_video_comment_vote` (
  `id` VARCHAR(32) NOT NULL,
  `comment_id` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `vote` TINYINT NOT NULL COMMENT '1赞 -1踩',
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_video_comment_vote_user` (`comment_id`, `user_id`),
  KEY `idx_video_comment_vote_comment` (`comment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频评论点赞点踩';
