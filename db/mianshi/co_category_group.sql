-- 题库分类分区（App 首页 技能 / 公司 / 专项）
CREATE TABLE IF NOT EXISTS `co_category_group` (
  `id` varchar(64) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(64) NOT NULL COMMENT '分区编码，对应 co_category.group_name',
  `title` varchar(64) DEFAULT NULL COMMENT 'App 展示标题',
  `bg_color` varchar(20) DEFAULT NULL COMMENT '标签底色',
  `text_color` varchar(20) DEFAULT NULL COMMENT '标签文字色',
  `order_num` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1,
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题库分类分区';

INSERT INTO `co_category_group`
(`id`, `create_by`, `create_time`, `name`, `title`, `bg_color`, `text_color`, `order_num`, `status`)
SELECT 'cg_skill', 'system', NOW(), '技能', '热门技能', '#FFEDD5', '#9A3412', 10, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category_group` WHERE `name` = '技能');

INSERT INTO `co_category_group`
(`id`, `create_by`, `create_time`, `name`, `title`, `bg_color`, `text_color`, `order_num`, `status`)
SELECT 'cg_company', 'system', NOW(), '公司', '公司题库', '#DBEAFE', '#1E40AF', 20, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category_group` WHERE `name` = '公司');

INSERT INTO `co_category_group`
(`id`, `create_by`, `create_time`, `name`, `title`, `bg_color`, `text_color`, `order_num`, `status`)
SELECT 'cg_special', 'system', NOW(), '专项', '专项', '#DCFCE7', '#166534', 30, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category_group` WHERE `name` = '专项');
