-- 积分商城商品分类
-- 执行后：重新登录管理后台（或清菜单缓存）才能看到「商品分类」菜单
-- 列已存在时 ALTER 会报 Duplicate column，忽略即可

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 分类表
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_mall_category` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(64) NOT NULL COMMENT '分类名',
  `icon` varchar(32) DEFAULT NULL COMMENT '图标，可用 emoji',
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1 COMMENT '1上架 0下架',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_mall_cat_sale` (`status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商城商品分类';

-- ---------------------------------------------------------------------------
-- 2. 商品表增加分类字段
-- ---------------------------------------------------------------------------
ALTER TABLE `co_mall_product`
  ADD COLUMN `category_id` varchar(36) DEFAULT NULL COMMENT '商品分类ID' AFTER `detail`;

ALTER TABLE `co_mall_product`
  ADD KEY `idx_co_mall_prod_cat` (`category_id`);

-- ---------------------------------------------------------------------------
-- 3. 预置分类（后台可继续增删改）
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO `co_mall_category` (`id`, `create_time`, `update_time`, `name`, `icon`, `sort_no`, `status`, `remark`) VALUES
('mall_cat_member', NOW(), NOW(), '会员服务', '👑', 10, 1, '会员卡/体验会员'),
('mall_cat_interview', NOW(), NOW(), '面试服务', '🤖', 20, 1, '模拟面试、简历优化'),
('mall_cat_learn', NOW(), NOW(), '学习资料', '📁', 30, 1, '网盘资料、课程包'),
('mall_cat_tool', NOW(), NOW(), '实用工具', '🛠', 40, 1, '模板、插件等虚拟工具'),
('mall_cat_gift', NOW(), NOW(), '实物周边', '🎁', 50, 1, '贴纸、T恤等实物');

-- ---------------------------------------------------------------------------
-- 4. 已有商品按规则回填分类（仅空分类）
-- ---------------------------------------------------------------------------
UPDATE `co_mall_product`
SET `category_id` = 'mall_cat_member'
WHERE IFNULL(`category_id`, '') = '' AND IFNULL(`member_days`, 0) > 0;

UPDATE `co_mall_product`
SET `category_id` = 'mall_cat_gift'
WHERE IFNULL(`category_id`, '') = '' AND `goods_type` = 'physical';

UPDATE `co_mall_product`
SET `category_id` = 'mall_cat_learn'
WHERE IFNULL(`category_id`, '') = '' AND `goods_type` = 'pan';

UPDATE `co_mall_product`
SET `category_id` = 'mall_cat_interview'
WHERE IFNULL(`category_id`, '') = '' AND (`name` LIKE '%面试%' OR `name` LIKE '%简历%');

UPDATE `co_mall_product`
SET `category_id` = 'mall_cat_tool'
WHERE IFNULL(`category_id`, '') = '';

-- ---------------------------------------------------------------------------
-- 5. 管理后台菜单：积分商城 → 商品分类（排在商品管理前面）
-- ---------------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_mcat', 'co_menu_mall', '商品分类', '/mianshi/mallCategory', 'mianshi/mallCategory/index', 1, NULL, NULL, 1, NULL, '1', 0.50, 0, NULL, 1, 0, 0, 0, '积分商城商品分类', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_mcat');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', 'co_menu_mcat', NULL, NOW(), '127.0.0.1'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_role_permission`
  WHERE `role_id` = 'f6817f48af4fb3af11b9e8bf182f618b' AND `permission_id` = 'co_menu_mcat'
);
