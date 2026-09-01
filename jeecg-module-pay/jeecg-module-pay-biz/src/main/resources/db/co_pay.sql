-- 码上 Offer 支付订单（华为 IAP）
-- 可重复执行：建表 IF NOT EXISTS；菜单 NOT EXISTS
-- 会员验单只通过 IapPayFacade 写本表，不直接碰 IAP 客户端

SET NAMES utf8mb4;

-- status: created/paid/failed/refunded/closed
-- channel 首期只用 huawei_iap；商户 Petal Pay 不用于虚拟会员
CREATE TABLE IF NOT EXISTS `co_pay_order` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `order_no` varchar(64) NOT NULL COMMENT '我方订单号',
  `user_id` bigint NOT NULL,
  `plan_id` varchar(36) DEFAULT NULL,
  `plan_code` varchar(32) NOT NULL,
  `amount_fen` int NOT NULL DEFAULT 0,
  `channel` varchar(32) NOT NULL DEFAULT 'huawei_iap',
  `status` varchar(16) NOT NULL DEFAULT 'created',
  `iap_product_id` varchar(128) DEFAULT NULL,
  `purchase_token` varchar(512) DEFAULT NULL,
  `iap_order_id` varchar(128) DEFAULT NULL,
  `raw_payload` mediumtext COMMENT '验单/通知原文',
  `paid_time` datetime DEFAULT NULL,
  `fail_reason` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_pay_order_no` (`order_no`),
  UNIQUE KEY `uk_co_pay_purchase_token` (`purchase_token`),
  KEY `idx_co_pay_user` (`user_id`, `create_time`),
  KEY `idx_co_pay_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='IAP 支付订单';

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_porder', 'co_menu_member', '支付订单', '/mianshi/payOrder', 'mianshi/payOrder/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, 'IAP 验单与退款状态', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_porder');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN ('co_menu_porder')
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` rp
    WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
  );
