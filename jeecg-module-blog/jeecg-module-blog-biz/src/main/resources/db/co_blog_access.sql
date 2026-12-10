-- 专栏付费/会员设置
-- 应用启动自动执行，可重复执行（重复 ALTER 报错会被忽略）

SET NAMES utf8mb4;

ALTER TABLE `co_blog_article` ADD COLUMN `access_type` VARCHAR(24) NOT NULL DEFAULT 'FREE' COMMENT 'FREE/PLATFORM_VIP/SPACE_VIP/PAID';
ALTER TABLE `co_blog_article` ADD COLUMN `pay_points` INT NOT NULL DEFAULT 0 COMMENT '付费阅读所需积分';
ALTER TABLE `co_blog_article` ADD COLUMN `space_plan_ids` VARCHAR(500) NOT NULL DEFAULT '' COMMENT 'SPACE_VIP 可阅读套餐ID，逗号分隔，空表示不限';

CREATE TABLE IF NOT EXISTS `co_blog_unlock` (
  `id` VARCHAR(32) NOT NULL,
  `article_id` VARCHAR(32) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `pay_points` INT NOT NULL DEFAULT 0,
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_blog_unlock_user` (`article_id`, `user_id`),
  KEY `idx_blog_unlock_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专栏积分解锁记录';
