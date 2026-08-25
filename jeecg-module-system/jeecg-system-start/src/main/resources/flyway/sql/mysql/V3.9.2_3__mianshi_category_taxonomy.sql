-- 分类类型对齐面试鸭：技能 / 公司 / 专项，避免公司和技能堆在一起

ALTER TABLE `co_category`
  MODIFY COLUMN `group_name` varchar(64) DEFAULT '技能' COMMENT '分类类型：技能/公司/专项';

UPDATE `co_category` SET `group_name` = '技能'
WHERE `group_name` IN ('技术方向', '面试题库') OR `group_name` IS NULL OR `group_name` = '';

UPDATE `co_category` SET `group_name` = '公司'
WHERE `id` = 'api.company' OR `id` LIKE 'api.company.%' OR `group_name` = '大厂真题';

UPDATE `co_category` SET `group_name` = '专项'
WHERE `id` = 'api.hot' OR `id` LIKE 'api.hot.%' OR `group_name` = '高频精选';

UPDATE `co_category` SET `name` = '公司题库' WHERE `id` = 'api.company';

-- 技能：补齐面试鸭常见方向（已存在则跳过）
INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'python', 'system', NOW(), 'Python', '🐍', NULL, '技能', 'remote_api', 9, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'python');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'go', 'system', NOW(), 'Go', '🐹', NULL, '技能', 'remote_api', 10, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'go');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'backend', 'system', NOW(), '后端', '🖥️', NULL, '技能', 'remote_api', 11, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'backend');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'frontend', 'system', NOW(), '前端', '🎨', NULL, '技能', 'remote_api', 12, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'frontend');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'mobile', 'system', NOW(), '移动开发', '📱', NULL, '技能', 'remote_api', 13, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'mobile');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'network', 'system', NOW(), '计算机网络', '🌐', NULL, '技能', 'remote_api', 14, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'network');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'algorithm', 'system', NOW(), '算法', '🎯', NULL, '技能', 'remote_api', 15, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'algorithm');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'bigdata', 'system', NOW(), '大数据', '📊', NULL, '技能', 'remote_api', 16, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'bigdata');

-- 专项：校招 / 面经 / 项目 / HR / 考研
INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'campus', 'system', NOW(), '校招热题', '🎓', NULL, '专项', 'remote_api', 3, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'campus');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'experience', 'system', NOW(), '真实面经', '💬', NULL, '专项', 'remote_api', 4, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'experience');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'project', 'system', NOW(), '项目', '📁', NULL, '专项', 'remote_api', 5, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'project');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'hr', 'system', NOW(), 'HR面试', '🤝', NULL, '专项', 'remote_api', 6, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'hr');

INSERT INTO `co_category` (`id`, `create_by`, `create_time`, `name`, `icon`, `parent_id`, `group_name`, `source`, `order_num`, `article_count`, `status`)
SELECT 'postgraduate', 'system', NOW(), '考研', '📚', NULL, '专项', 'remote_api', 7, 0, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `co_category` WHERE `id` = 'postgraduate');
