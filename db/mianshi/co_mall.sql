-- 码上 Offer 积分/现金商城
-- 可重复执行：建表 IF NOT EXISTS；菜单 NOT EXISTS，不覆盖已有 co_menu_*
-- 商品形态 goods_type：virtual 虚拟 / physical 实物 / pan 网盘链接（实物必须填收货地址）
-- 支付方式 pay_type：points 积分 / cash 现金 / both 积分或现金（下单时二选一）
-- 实物订单状态：pending_pay(仅现金) → paid → shipped → received；可 cancelled
-- 虚拟积分单：下单即扣积分并 completed(received)
-- 现金：先生成待支付订单，后台确认收款后再发货；虚拟现金可后续接华为 IAP
-- 金额一律库内存分；积分存整数

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 商品
-- stock=-1 不限库存；price_fen 现金价；points_price 积分价（按 pay_type 用其一）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_mall_product` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `name` varchar(128) NOT NULL COMMENT '商品名',
  `subtitle` varchar(255) DEFAULT NULL COMMENT '卖点',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '封面图',
  `images` varchar(2000) DEFAULT NULL COMMENT '详情图，逗号分隔',
  `detail` text COMMENT '图文说明',
  `goods_type` varchar(16) NOT NULL DEFAULT 'virtual' COMMENT 'virtual/physical/pan',
  `pay_type` varchar(16) NOT NULL DEFAULT 'points' COMMENT 'points/cash/both',
  `points_price` int NOT NULL DEFAULT 0 COMMENT '积分价',
  `price_fen` int NOT NULL DEFAULT 0 COMMENT '现金价，分',
  `original_price_fen` int DEFAULT NULL COMMENT '划线现金价，分',
  `freight_fen` int NOT NULL DEFAULT 0 COMMENT '运费，分；实物现金可用',
  `stock` int NOT NULL DEFAULT -1 COMMENT '库存，-1不限',
  `sold_count` int NOT NULL DEFAULT 0,
  `iap_product_id` varchar(128) DEFAULT NULL COMMENT '现金虚拟商品可绑 AGC 商品 ID',
  `virtual_hint` varchar(255) DEFAULT NULL COMMENT '虚拟到账说明',
  `member_days` int NOT NULL DEFAULT 0 COMMENT '虚拟商品兑换会员天数，0表示非会员商品',
  `vip_points_free` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1会员积分兑换免费',
  `vip_cash_type` varchar(16) NOT NULL DEFAULT 'none' COMMENT 'none原价/free免费/discount折扣',
  `vip_discount_pct` int NOT NULL DEFAULT 80 COMMENT '折后百分比，80=八折',
  `pan_url` varchar(512) DEFAULT NULL COMMENT '网盘链接，付款后下发',
  `pan_code` varchar(64) DEFAULT NULL COMMENT '网盘提取码',
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1 COMMENT '1上架 0下架',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_mall_prod_sale` (`status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商城商品';

INSERT INTO `co_mall_product`
(`id`, `create_by`, `create_time`, `name`, `subtitle`, `goods_type`, `pay_type`, `points_price`, `price_fen`, `original_price_fen`, `freight_fen`, `stock`, `sold_count`, `virtual_hint`, `sort_no`, `status`)
SELECT * FROM (
  SELECT 'mall_p_v_pts' AS id, 'admin' AS create_by, NOW() AS create_time, '面试加油包' AS name, '积分兑换虚拟资料' AS subtitle, 'virtual' AS goods_type, 'points' AS pay_type, 100 AS points_price, 0 AS price_fen, NULL AS original_price_fen, 0 AS freight_fen, -1 AS stock, 0 AS sold_count, '兑换后在「我的」查看说明' AS virtual_hint, 10 AS sort_no, 1 AS status
  UNION ALL SELECT 'mall_p_p_pts', 'admin', NOW(), '码上 Offer 贴纸', '积分兑实物周边', 'physical', 'points', 500, 0, NULL, 0, 50, 0, NULL, 20, 1
  UNION ALL SELECT 'mall_p_v_cash', 'admin', NOW(), '高频题精讲资料', '现金购买虚拟资料', 'virtual', 'cash', 0, 990, 1990, 0, -1, 0, '支付成功后发放下载说明', 30, 1
  UNION ALL SELECT 'mall_p_p_cash', 'admin', NOW(), '码上 Offer 周边 T 恤', '现金购买实物，需填收货地址', 'physical', 'cash', 0, 9900, 12900, 0, 20, 0, NULL, 40, 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_mall_product` LIMIT 1);

-- ---------------------------------------------------------------------------
-- 2. 收货地址（实物下单必填；可多条，一条默认）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_mall_address` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL COMMENT 'co_user.id',
  `receiver_name` varchar(32) NOT NULL,
  `receiver_phone` varchar(20) NOT NULL,
  `province` varchar(32) NOT NULL DEFAULT '',
  `city` varchar(32) NOT NULL DEFAULT '',
  `district` varchar(32) NOT NULL DEFAULT '',
  `detail` varchar(255) NOT NULL COMMENT '详细地址',
  `is_default` tinyint(1) NOT NULL DEFAULT 0 COMMENT '1默认',
  PRIMARY KEY (`id`),
  KEY `idx_co_mall_addr_user` (`user_id`, `is_default`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商城收货地址';

-- ---------------------------------------------------------------------------
-- 3. 商城订单（单商品一行；实物把地址快照写进订单）
-- status: pending_pay / paid / shipped / received / cancelled
-- pay_channel: points / manual / huawei_iap
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_mall_order` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `order_no` varchar(64) NOT NULL,
  `user_id` bigint NOT NULL,
  `product_id` varchar(36) NOT NULL,
  `product_name` varchar(128) NOT NULL,
  `cover_url` varchar(512) DEFAULT NULL,
  `goods_type` varchar(16) NOT NULL,
  `pay_type` varchar(16) NOT NULL,
  `quantity` int NOT NULL DEFAULT 1,
  `points_cost` int NOT NULL DEFAULT 0 COMMENT '实扣积分',
  `amount_fen` int NOT NULL DEFAULT 0 COMMENT '货款，分',
  `freight_fen` int NOT NULL DEFAULT 0 COMMENT '运费，分',
  `pay_amount_fen` int NOT NULL DEFAULT 0 COMMENT '实付现金=货款+运费',
  `status` varchar(16) NOT NULL DEFAULT 'pending_pay',
  `pay_channel` varchar(32) DEFAULT NULL,
  `receiver_name` varchar(32) DEFAULT NULL,
  `receiver_phone` varchar(20) DEFAULT NULL,
  `receiver_region` varchar(96) DEFAULT NULL COMMENT '省市区',
  `receiver_detail` varchar(255) DEFAULT NULL,
  `logistics_company` varchar(64) DEFAULT NULL,
  `logistics_no` varchar(64) DEFAULT NULL,
  `paid_time` datetime DEFAULT NULL,
  `ship_time` datetime DEFAULT NULL,
  `receive_time` datetime DEFAULT NULL,
  `cancel_time` datetime DEFAULT NULL,
  `buyer_remark` varchar(255) DEFAULT NULL,
  `admin_remark` varchar(255) DEFAULT NULL,
  `pan_url` varchar(512) DEFAULT NULL COMMENT '成交时快照的网盘链接',
  `pan_code` varchar(64) DEFAULT NULL COMMENT '成交时快照的提取码',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_mall_order_no` (`order_no`),
  KEY `idx_co_mall_order_user` (`user_id`, `create_time`),
  KEY `idx_co_mall_order_status` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商城订单';

-- ---------------------------------------------------------------------------
-- 4. 积分流水（扣减为负；后台调账可正可负）
-- biz_type: mall_pay / mall_refund / admin_adjust
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_points_ledger` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `change_amount` int NOT NULL COMMENT '正增加负扣减',
  `balance_after` int NOT NULL,
  `biz_type` varchar(32) NOT NULL,
  `biz_id` varchar(36) DEFAULT NULL COMMENT '关联订单等',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_pts_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分流水';

-- ---------------------------------------------------------------------------
-- 管理端菜单：码上 Offer → 积分商城
-- ---------------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_mall', 'co_menu_root', '积分商城', '/mianshi/mall', 'layouts/default/index', 1, NULL, '/mianshi/mallProduct', 1, NULL, '1', 6.00, 0, 'ant-design:shopping-outlined', 0, 0, 0, 0, '积分/现金，虚拟/实物', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_mall');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_mprod', 'co_menu_mall', '商品管理', '/mianshi/mallProduct', 'mianshi/mallProduct/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, '虚拟/实物，积分/现金', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_mprod');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_morder', 'co_menu_mall', '商城订单', '/mianshi/mallOrder', 'mianshi/mallOrder/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, '收款、发货、物流', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_morder');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_maddr', 'co_menu_mall', '收货地址', '/mianshi/mallAddress', 'mianshi/mallAddress/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, '用户收货地址', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_maddr');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_pledger', 'co_menu_mall', '积分流水', '/mianshi/pointsLedger', 'mianshi/pointsLedger/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '兑换与后台调账', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_pledger');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN ('co_menu_mall', 'co_menu_mprod', 'co_menu_morder', 'co_menu_maddr', 'co_menu_pledger')
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` rp
    WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
  );
