-- 清理已废弃的书架表与多余分类（可重复执行）
-- 说明：App 首页/书库改为「分类入口 + 侧栏分类」，不再使用书架功能
-- 用法：在业务库执行本脚本（原 co_book_shelf.sql 建表脚本已废弃，改为此清理脚本）
SET NAMES utf8mb4;

DROP TABLE IF EXISTS `co_book_shelf`;

-- 下线旧种子分类（架构 / 计算机基础 / 面试通识）
UPDATE `co_book_category` SET `status` = 0, `update_time` = NOW()
WHERE `id` IN ('book_cat_arch', 'book_cat_cs', 'book_cat_iv');

-- 补充「移动端」分类（与 UI 八宫格对齐）
INSERT INTO `co_book_category` (`id`, `create_time`, `update_time`, `name`, `icon`, `sort_no`, `status`, `remark`)
SELECT 'book_cat_mobile', NOW(), NOW(), '移动端', '📱', 85, 1, 'iOS / Android 开发'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `co_book_category` WHERE `id` = 'book_cat_mobile');

UPDATE `co_book_category` SET `status` = 1, `name` = '移动端', `icon` = '📱', `sort_no` = 85,
  `remark` = 'iOS / Android 开发', `update_time` = NOW()
WHERE `id` = 'book_cat_mobile';

-- 对齐 UI 文案
UPDATE `co_book_category` SET `remark` = '企业级开发首选', `update_time` = NOW() WHERE `id` = 'book_cat_java';
UPDATE `co_book_category` SET `remark` = '数据存储与管理', `update_time` = NOW() WHERE `id` = 'book_cat_db';
UPDATE `co_book_category` SET `remark` = '分布式架构实践', `update_time` = NOW() WHERE `id` = 'book_cat_ms';
UPDATE `co_book_category` SET `remark` = '大模型与人工智能', `update_time` = NOW() WHERE `id` = 'book_cat_ai';
UPDATE `co_book_category` SET `remark` = '提升编程思维', `update_time` = NOW() WHERE `id` = 'book_cat_algo';
UPDATE `co_book_category` SET `remark` = '构建精美的用户界面', `update_time` = NOW() WHERE `id` = 'book_cat_fe';
UPDATE `co_book_category` SET `remark` = '从开发到交付', `update_time` = NOW() WHERE `id` = 'book_cat_ops';

-- 若仍有图书挂在已下线分类，迁移到相近分类（架构等 → 微服务）
UPDATE `co_book` SET `category_id` = 'book_cat_ms', `update_time` = NOW()
WHERE `category_id` IN ('book_cat_arch', 'book_cat_cs', 'book_cat_iv');
