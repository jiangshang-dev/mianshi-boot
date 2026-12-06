-- 双会员与内容付费 · 字典初始化
-- 后台下拉可选项：内容权限、保护范围、订单业务类型、审核状态、授权来源、分成类型、提现状态
-- 可重复执行：按 dict_code / item_value 幂等

SET NAMES utf8mb4;

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_accesstype00000000000001', '内容权限', 'co_access_type', 'FREE/LOGIN_REQUIRED/PLATFORM_VIP/SPACE_VIP/ANY_VIP/BOTH_VIP/PAID', 0, 'admin', NOW(), NULL, NULL, 0, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_access_type');

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_protect000000000000002', '保护范围', 'co_protect_scope', 'FULL/PARTIAL/RESOURCE', 0, 'admin', NOW(), NULL, NULL, 0, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_protect_scope');

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_biztype0000000000000003', '订单业务类型', 'co_biz_type', 'PLATFORM_MEMBERSHIP/SPACE_MEMBERSHIP/BLOG_PURCHASE/FORUM_PURCHASE/RESOURCE_PURCHASE/COLUMN_PURCHASE/VIDEO_PURCHASE', 0, 'admin', NOW(), NULL, NULL, 0, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_biz_type');

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_audit00000000000000004', '内容审核状态', 'co_audit_status', 'PENDING/PROCESSING/APPROVED/REJECTED/MANUAL_REVIEW/FAILED', 0, 'admin', NOW(), NULL, NULL, 0, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_audit_status');

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_granttype0000000000005', '授权来源', 'co_grant_type', 'SINGLE_BUY/ADMIN/SPACE_VIP/PLATFORM_VIP', 0, 'admin', NOW(), NULL, NULL, 0, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_grant_type');

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_sharetype00000000000006', '分成类型', 'co_share_type', 'PLATFORM_VIP/AD', 0, 'admin', NOW(), NULL, NULL, 0, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_share_type');

INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_code`, `description`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `type`, `tenant_id`, `low_app_id`)
SELECT 'co_dict_withdraw00000000000007', '提现状态', 'co_withdraw_status', '0待审核/1待打款/2已打款/3已驳回/4已撤销', 0, 'admin', NOW(), NULL, NULL, 1, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'co_withdraw_status');

-- 字典项
INSERT INTO `sys_dict_item` (`id`, `dict_id`, `item_text`, `item_value`, `item_color`, `description`, `sort_order`, `status`, `create_by`, `create_time`, `update_by`, `update_time`)
SELECT * FROM (
  SELECT 'co_di_access_01' AS id, 'co_dict_accesstype00000000000001' AS dict_id, '免费公开' AS item_text, 'FREE' AS item_value, NULL AS item_color, NULL AS description, 1 AS sort_order, 1 AS status, 'admin' AS create_by, NOW() AS create_time, NULL AS update_by, NULL AS update_time
  UNION ALL SELECT 'co_di_access_02', 'co_dict_accesstype00000000000001', '登录可见', 'LOGIN_REQUIRED', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_access_03', 'co_dict_accesstype00000000000001', '平台会员', 'PLATFORM_VIP', NULL, NULL, 3, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_access_04', 'co_dict_accesstype00000000000001', '空间会员', 'SPACE_VIP', NULL, NULL, 4, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_access_05', 'co_dict_accesstype00000000000001', '任一会员', 'ANY_VIP', NULL, NULL, 5, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_access_06', 'co_dict_accesstype00000000000001', '双会员', 'BOTH_VIP', NULL, '平台会员与空间会员同时满足', 6, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_access_07', 'co_dict_accesstype00000000000001', '单独付费', 'PAID', NULL, NULL, 7, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_protect_01', 'co_dict_protect000000000000002', '完整正文+资源', 'FULL', NULL, NULL, 1, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_protect_02', 'co_dict_protect000000000000002', '正文部分公开', 'PARTIAL', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_protect_03', 'co_dict_protect000000000000002', '仅资源受限', 'RESOURCE', NULL, NULL, 3, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_01', 'co_dict_biztype0000000000000003', '平台会员', 'PLATFORM_MEMBERSHIP', NULL, NULL, 1, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_02', 'co_dict_biztype0000000000000003', '空间会员', 'SPACE_MEMBERSHIP', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_03', 'co_dict_biztype0000000000000003', '博客购买', 'BLOG_PURCHASE', NULL, NULL, 3, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_04', 'co_dict_biztype0000000000000003', '论坛购买', 'FORUM_PURCHASE', NULL, NULL, 4, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_05', 'co_dict_biztype0000000000000003', '资源购买', 'RESOURCE_PURCHASE', NULL, NULL, 5, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_06', 'co_dict_biztype0000000000000003', '合集购买', 'COLUMN_PURCHASE', NULL, NULL, 6, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_biz_07', 'co_dict_biztype0000000000000003', '视频购买', 'VIDEO_PURCHASE', NULL, NULL, 7, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_audit_01', 'co_dict_audit00000000000000004', '待审核', 'PENDING', NULL, NULL, 1, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_audit_02', 'co_dict_audit00000000000000004', '审核中', 'PROCESSING', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_audit_03', 'co_dict_audit00000000000000004', '通过', 'APPROVED', NULL, NULL, 3, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_audit_04', 'co_dict_audit00000000000000004', '驳回', 'REJECTED', NULL, NULL, 4, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_audit_05', 'co_dict_audit00000000000000004', '人工复核', 'MANUAL_REVIEW', NULL, '第三方异常时转人工', 5, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_audit_06', 'co_dict_audit00000000000000004', '审核失败', 'FAILED', NULL, NULL, 6, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_grant_01', 'co_dict_granttype0000000000005', '单独购买', 'SINGLE_BUY', NULL, NULL, 1, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_grant_02', 'co_dict_granttype0000000000005', '后台授予', 'ADMIN', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_grant_03', 'co_dict_granttype0000000000005', '空间会员', 'SPACE_VIP', NULL, NULL, 3, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_grant_04', 'co_dict_granttype0000000000005', '平台会员', 'PLATFORM_VIP', NULL, NULL, 4, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_share_01', 'co_dict_sharetype00000000000006', '平台会员分成', 'PLATFORM_VIP', NULL, NULL, 1, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_share_02', 'co_dict_sharetype00000000000006', '广告分成', 'AD', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_wd_00', 'co_dict_withdraw00000000000007', '待审核', '0', NULL, NULL, 0, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_wd_01', 'co_dict_withdraw00000000000007', '审核通过待打款', '1', NULL, NULL, 1, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_wd_02', 'co_dict_withdraw00000000000007', '已打款', '2', NULL, NULL, 2, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_wd_03', 'co_dict_withdraw00000000000007', '已驳回', '3', NULL, NULL, 3, 1, 'admin', NOW(), NULL, NULL
  UNION ALL SELECT 'co_di_wd_04', 'co_dict_withdraw00000000000007', '已撤销', '4', NULL, NULL, 4, 1, 'admin', NOW(), NULL, NULL
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `id` = 'co_di_access_01');
