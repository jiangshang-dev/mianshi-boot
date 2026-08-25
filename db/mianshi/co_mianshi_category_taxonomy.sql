-- 分类类型对齐面试鸭：技能 / 公司 / 专项
-- 分类 ID 只用数字，禁止字母

ALTER TABLE `co_category`
  MODIFY COLUMN `id` varchar(64) NOT NULL COMMENT '分类ID，Hutool 雪花数字',
  MODIFY COLUMN `group_name` varchar(64) DEFAULT '技能' COMMENT '分类类型：技能/公司/专项';

UPDATE `co_category` SET `group_name` = '技能'
WHERE `group_name` IN ('技术方向', '面试题库') OR `group_name` IS NULL OR `group_name` = '';

UPDATE `co_category` SET `group_name` = '公司'
WHERE `group_name` = '大厂真题'
   OR `name` IN ('公司题库', '大厂真题', '阿里巴巴', '字节跳动', '腾讯', '美团');

UPDATE `co_category` SET `group_name` = '专项'
WHERE `group_name` = '高频精选'
   OR `name` IN ('高频精选', 'Java 高频 100 题', 'Redis 高频 50 题', '校招热题', '真实面经', '项目', 'HR面试', '考研');

UPDATE `co_category` SET `name` = '公司题库' WHERE `name` = '大厂真题';

-- 技能
INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000001', 'system', NOW(), 'Python', '🐍', NULL, '技能', 'remote_api', '1900100000000000001', 9, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = 'Python' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000002', 'system', NOW(), 'Go', '🐹', NULL, '技能', 'remote_api', '1900100000000000002', 10, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = 'Go' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000003', 'system', NOW(), '后端', '🖥️', NULL, '技能', 'remote_api', '1900100000000000003', 11, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '后端' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000004', 'system', NOW(), '前端', '🎨', NULL, '技能', 'remote_api', '1900100000000000004', 12, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '前端' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000005', 'system', NOW(), '移动开发', '📱', NULL, '技能', 'remote_api', '1900100000000000005', 13, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '移动开发' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000006', 'system', NOW(), '计算机网络', '🌐', NULL, '技能', 'remote_api', '1900100000000000006', 14, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '计算机网络' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000007', 'system', NOW(), '算法', '🎯', NULL, '技能', 'remote_api', '1900100000000000007', 15, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '算法' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900100000000000008', 'system', NOW(), '大数据', '📊', NULL, '技能', 'remote_api', '1900100000000000008', 16, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '大数据' AND (`parent_id` IS NULL OR `parent_id` = ''));

-- 专项
INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900200000000000001', 'system', NOW(), '校招热题', '🎓', NULL, '专项', 'remote_api', '1900200000000000001', 3, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '校招热题' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900200000000000002', 'system', NOW(), '真实面经', '💬', NULL, '专项', 'remote_api', '1900200000000000002', 4, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '真实面经' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900200000000000003', 'system', NOW(), '项目', '📁', NULL, '专项', 'remote_api', '1900200000000000003', 5, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '项目' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900200000000000004', 'system', NOW(), 'HR面试', '🤝', NULL, '专项', 'remote_api', '1900200000000000004', 6, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = 'HR面试' AND (`parent_id` IS NULL OR `parent_id` = ''));

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `path`, `order_num`, `article_count`, `status`)
SELECT '1900200000000000005', 'system', NOW(), '考研', '📚', NULL, '专项', 'remote_api', '1900200000000000005', 7, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `name` = '考研' AND (`parent_id` IS NULL OR `parent_id` = ''));
