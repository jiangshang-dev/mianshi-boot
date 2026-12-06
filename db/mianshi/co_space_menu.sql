-- 双会员与内容付费 · 管理后台菜单
-- 归属「码上 Offer」根菜单，新增「内容商业化」二级目录
-- 可重复执行：菜单与角色授权均使用 NOT EXISTS
-- 建议权限编码：space:list / space:audit / space:memberPlan:* / space:member:* /
--   resource:* / content:grant:* / collection:* / earning:list / settlement:* /
--   share:config / share:manage / wallet:withdraw:audit / wallet:list / reward:rule:*

SET NAMES utf8mb4;

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_biz', 'co_menu_root', '内容商业化', '/mianshi/biz', 'layouts/default/index', 1, NULL, '/mianshi/space', 1, NULL, '1', 5.00, 0, 'ant-design:shopping-cart-outlined', 0, 0, 0, 0, '空间会员/内容付费/资源/收益结算', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_biz');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT * FROM (
  SELECT 'co_menu_space' AS id, 'co_menu_biz' AS parent_id, '空间管理' AS name, '/mianshi/space' AS url, 'mianshi/space/index' AS component, 1 AS is_route, NULL AS component_name, NULL AS redirect, 1 AS menu_type, NULL AS perms, '1' AS perms_type, 1.00 AS sort_no, 0 AS always_show, NULL AS icon, 1 AS is_leaf, 0 AS keep_alive, 0 AS hidden, 0 AS hide_tab, '空间资料与会员开通审核' AS description, 'admin' AS create_by, NOW() AS create_time, NULL AS update_by, NULL AS update_time, 0 AS del_flag, 0 AS rule_flag, '1' AS status, 0 AS internal_or_external
  UNION ALL SELECT 'co_menu_smplan', 'co_menu_biz', '空间会员套餐', '/mianshi/spaceMemberPlan', 'mianshi/spaceMemberPlan/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, '空间会员周期套餐', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_smmember', 'co_menu_biz', '空间会员订阅', '/mianshi/spaceMember', 'mianshi/spaceMember/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, '空间会员当前状态与撤销', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_smrecord', 'co_menu_biz', '空间会员流水', '/mianshi/spaceMemberRecord', 'mianshi/spaceMemberRecord/index', 1, NULL, NULL, 1, NULL, '1', 3.50, 0, NULL, 1, 0, 0, 0, '开通/续费/退款流水', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_grant', 'co_menu_biz', '内容授权', '/mianshi/contentGrant', 'mianshi/contentGrant/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '单独购买授权与撤销', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_collection', 'co_menu_biz', '合集管理', '/mianshi/collection', 'mianshi/collection/index', 1, NULL, NULL, 1, NULL, '1', 5.00, 0, NULL, 1, 0, 0, 0, '博客/视频合集与定价', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_resource', 'co_menu_biz', '资源管理', '/mianshi/resource', 'mianshi/resource/index', 1, NULL, NULL, 1, NULL, '1', 6.00, 0, NULL, 1, 0, 0, 0, '统一资源与网盘链接审核', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_rescat', 'co_menu_biz', '资源分类', '/mianshi/resourceCategory', 'mianshi/resourceCategory/index', 1, NULL, NULL, 1, NULL, '1', 7.00, 0, NULL, 1, 0, 0, 0, '资源两级分类', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_restag', 'co_menu_biz', '资源标签', '/mianshi/resourceTag', 'mianshi/resourceTag/index', 1, NULL, NULL, 1, NULL, '1', 8.00, 0, NULL, 1, 0, 0, 0, '资源标签', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_earning', 'co_menu_biz', '收益流水', '/mianshi/earningLedger', 'mianshi/earningLedger/index', 1, NULL, NULL, 1, NULL, '1', 9.00, 0, NULL, 1, 0, 0, 0, '创作者收益明细', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_settle', 'co_menu_biz', '结算单', '/mianshi/settlementRecord', 'mianshi/settlementRecord/index', 1, NULL, NULL, 1, NULL, '1', 9.50, 0, NULL, 1, 0, 0, 0, '结算确认与打款', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_shareconfig', 'co_menu_biz', '分成规则', '/mianshi/shareRule', 'mianshi/shareRule/index', 1, NULL, NULL, 1, NULL, '1', 10.00, 0, NULL, 1, 0, 0, 0, '平台会员/广告收入池与权重', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_sharerecord', 'co_menu_biz', '分摊记录', '/mianshi/shareRecord', 'mianshi/shareRecord/index', 1, NULL, NULL, 1, NULL, '1', 11.00, 0, NULL, 1, 0, 0, 0, '月度分成生成/确认/撤销', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_withdraw', 'co_menu_biz', '提现审核', '/mianshi/withdrawApply', 'mianshi/withdrawApply/index', 1, NULL, NULL, 1, NULL, '1', 12.00, 0, NULL, 1, 0, 0, 0, '支付宝人工转账与凭证', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_wallet', 'co_menu_biz', '用户钱包', '/mianshi/wallet', 'mianshi/wallet/index', 1, NULL, NULL, 1, NULL, '1', 13.00, 0, NULL, 1, 0, 0, 0, '钱包余额与人工调整', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_rewardrule', 'co_menu_biz', '奖励规则', '/mianshi/creatorRewardRule', 'mianshi/creatorRewardRule/index', 1, NULL, NULL, 1, NULL, '1', 14.00, 0, NULL, 1, 0, 0, 0, '推荐/阅读达标奖励与每月上限', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_space');

-- 授权给管理员角色（沿用现有角色 ID）
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN (
  'co_menu_biz', 'co_menu_space', 'co_menu_smplan', 'co_menu_smmember', 'co_menu_smrecord',
  'co_menu_grant', 'co_menu_collection', 'co_menu_resource', 'co_menu_rescat', 'co_menu_restag',
  'co_menu_earning', 'co_menu_settle', 'co_menu_shareconfig', 'co_menu_sharerecord',
  'co_menu_withdraw', 'co_menu_wallet', 'co_menu_rewardrule'
)
AND NOT EXISTS (
  SELECT 1 FROM `sys_role_permission` rp
  WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
);
