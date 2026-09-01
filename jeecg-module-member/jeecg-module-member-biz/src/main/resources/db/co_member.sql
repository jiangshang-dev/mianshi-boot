-- 码上 Offer 会员 + AI 额度
-- 规划稿，可重复执行建表；菜单用 NOT EXISTS，不覆盖现有 co_menu_*
-- 支付订单见 co_pay.sql；co_user 已有 member_status / member_expire_time / member_plan_code，作当前权益缓存

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 会员套餐（后台动态配置；IAP 商品 ID 必须与 AGC 一致）
-- duration_days=0 表示永久；iap_type: auto_sub 自动续期 / nonrenew_sub 非续期订阅 / nonconsumable 非消耗（永久）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_member_plan` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `code` varchar(32) NOT NULL COMMENT 'month/quarter/year/lifetime 等，App 与订单用',
  `name` varchar(64) NOT NULL COMMENT '展示名：月会员',
  `subtitle` varchar(128) DEFAULT NULL COMMENT '权益说明短句',
  `duration_days` int NOT NULL DEFAULT 30 COMMENT '有效天数，0=永久',
  `price_fen` int NOT NULL DEFAULT 0 COMMENT '展示价，分',
  `original_price_fen` int DEFAULT NULL COMMENT '划线价，分',
  `iap_product_id` varchar(128) DEFAULT NULL COMMENT 'AGC 应用内商品 ID',
  `iap_type` varchar(32) NOT NULL DEFAULT 'nonrenew_sub' COMMENT 'auto_sub/nonrenew_sub/nonconsumable',
  `bonus_points` int NOT NULL DEFAULT 0 COMMENT '开通奖励积分',
  `sort_no` int DEFAULT 0,
  `status` tinyint(1) DEFAULT 1 COMMENT '1上架 0下架',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_member_plan_code` (`code`),
  KEY `idx_co_member_plan_status` (`status`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员套餐';

INSERT INTO `co_member_plan`
(`id`, `create_by`, `create_time`, `code`, `name`, `subtitle`, `duration_days`, `price_fen`, `original_price_fen`, `iap_product_id`, `iap_type`, `bonus_points`, `sort_no`, `status`)
SELECT * FROM (
  SELECT 'mpl_month' AS id, 'admin' AS create_by, NOW() AS create_time, 'month' AS code, '月会员' AS name, '解锁题目 AI 与模拟面试' AS subtitle, 30 AS duration_days, 1800 AS price_fen, 2500 AS original_price_fen, 'member_month' AS iap_product_id, 'nonrenew_sub' AS iap_type, 100 AS bonus_points, 10 AS sort_no, 1 AS status
  UNION ALL SELECT 'mpl_quarter', 'admin', NOW(), 'quarter', '季会员', '按季开通，更划算', 90, 4800, 7500, 'member_quarter', 'nonrenew_sub', 350, 20, 1
  UNION ALL SELECT 'mpl_year', 'admin', NOW(), 'year', '年会员', '一年畅用 AI', 365, 12800, 21600, 'member_year', 'nonrenew_sub', 1500, 30, 1
  UNION ALL SELECT 'mpl_lifetime', 'admin', NOW(), 'lifetime', '永久会员', '一次买断，不过期', 0, 29800, 39900, 'member_lifetime', 'nonconsumable', 5000, 40, 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_member_plan` LIMIT 1);

-- ---------------------------------------------------------------------------
-- 2. AI 次数规则（后台动态改；-1=不限；free_quota=0 即未开通会员不能用）
-- scene: question_ai 题目详情 / interview_ai 模拟面试
-- period_type: day 自然日 / month 自然月
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_ai_quota_rule` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `scene` varchar(32) NOT NULL COMMENT 'question_ai/interview_ai',
  `period_type` varchar(16) NOT NULL DEFAULT 'day' COMMENT 'day/month',
  `free_quota` int NOT NULL DEFAULT 0 COMMENT '未开通会员每周期次数，0=必须会员',
  `member_quota` int NOT NULL DEFAULT -1 COMMENT '会员每周期次数，-1不限',
  `status` tinyint(1) DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_ai_quota_scene` (`scene`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 次数规则';

INSERT INTO `co_ai_quota_rule`
(`id`, `create_by`, `create_time`, `scene`, `period_type`, `free_quota`, `member_quota`, `status`)
SELECT * FROM (
  SELECT 'aqr_question' AS id, 'admin' AS create_by, NOW() AS create_time, 'question_ai' AS scene, 'day' AS period_type, 3 AS free_quota, -1 AS member_quota, 1 AS status
  UNION ALL SELECT 'aqr_interview', 'admin', NOW(), 'interview_ai', 'day', 1, -1, 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `co_ai_quota_rule` LIMIT 1);

-- ---------------------------------------------------------------------------
-- 3. 用户周期用量（period_key=20260901 或 202609）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_ai_quota_usage` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL COMMENT 'co_user.id',
  `scene` varchar(32) NOT NULL,
  `period_key` varchar(16) NOT NULL,
  `used_count` int NOT NULL DEFAULT 0,
  `last_use_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_co_ai_quota_user_scene_period` (`user_id`, `scene`, `period_key`),
  KEY `idx_co_ai_quota_period` (`period_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 周期用量';

-- ---------------------------------------------------------------------------
-- 4. 开通流水（含后台赠送；当前有效权益仍写在 co_user.member_*）
-- source: iap / admin_gift / restore
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_member_record` (
  `id` varchar(36) NOT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL,
  `order_id` varchar(36) DEFAULT NULL,
  `plan_code` varchar(32) NOT NULL,
  `source` varchar(16) NOT NULL DEFAULT 'iap',
  `start_time` datetime NOT NULL,
  `end_time` datetime DEFAULT NULL COMMENT '空=永久',
  `remark` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_co_mrec_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会员开通流水';

-- ---------------------------------------------------------------------------
-- 管理端菜单：码上 Offer → 会员运营
-- ---------------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_member', 'co_menu_root', '会员运营', '/mianshi/member', 'layouts/default/index', 1, NULL, '/mianshi/memberPlan', 1, NULL, '1', 5.00, 0, 'ant-design:crown-outlined', 0, 0, 0, 0, '套餐、AI额度、开通记录', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_member');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_mplan', 'co_menu_member', '会员套餐', '/mianshi/memberPlan', 'mianshi/memberPlan/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, '月/季/年/永久，绑定 IAP 商品 ID', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_mplan');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_aquota', 'co_menu_member', 'AI额度', '/mianshi/aiQuota', 'mianshi/aiQuota/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, '免费次数与会员次数', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_aquota');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_mrec', 'co_menu_member', '开通记录', '/mianshi/memberRecord', 'mianshi/memberRecord/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '含后台赠送', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_mrec');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN ('co_menu_member', 'co_menu_mplan', 'co_menu_aquota', 'co_menu_mrec')
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` rp
    WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
  );
