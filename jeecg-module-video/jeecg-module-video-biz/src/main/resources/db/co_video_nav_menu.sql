-- 视频内容与导航网站后台菜单（归属「内容商业化」目录）
-- 应用启动时自动执行，可重复执行

SET NAMES utf8mb4;

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_biz', 'co_menu_root', '内容商业化', '/mianshi/biz', 'layouts/default/index', 1, NULL, '/mianshi/video', 1, NULL, '1', 5.00, 0, 'ant-design:shopping-cart-outlined', 0, 0, 0, 0, '空间会员/内容付费/资源/收益结算', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_biz');

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT * FROM (
  SELECT 'co_menu_video_content' AS id, 'co_menu_biz' AS parent_id, '视频内容' AS name, '/mianshi/video' AS url, 'mianshi/video/index' AS component, 1 AS is_route, NULL AS component_name, NULL AS redirect, 1 AS menu_type, NULL AS perms, '1' AS perms_type, 6.10 AS sort_no, 0 AS always_show, NULL AS icon, 1 AS is_leaf, 0 AS keep_alive, 0 AS hidden, 0 AS hide_tab, '视频上架、权限、播放地址' AS description, 'admin' AS create_by, NOW() AS create_time, NULL AS update_by, NULL AS update_time, 0 AS del_flag, 0 AS rule_flag, '1' AS status, 0 AS internal_or_external
  UNION ALL SELECT 'co_menu_nav_category', 'co_menu_biz', '导航分类', '/mianshi/navCategory', 'mianshi/navCategory/index', 1, NULL, NULL, 1, NULL, '1', 6.20, 0, NULL, 1, 0, 0, 0, '首页导航网站分类', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
  UNION ALL SELECT 'co_menu_nav_site', 'co_menu_biz', '导航站点', '/mianshi/navSite', 'mianshi/navSite/index', 1, NULL, NULL, 1, NULL, '1', 6.30, 0, NULL, 1, 0, 0, 0, '导航站点名称、图标、链接', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_video_content');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id IN ('co_menu_biz', 'co_menu_video_content', 'co_menu_nav_category', 'co_menu_nav_site')
AND NOT EXISTS (
  SELECT 1 FROM `sys_role_permission` rp
  WHERE rp.role_id = 'f6817f48af4fb3af11b9e8bf182f618b' AND rp.permission_id = p.id
);

-- 后台直传视频无归属用户/时长，列允许为空，避免 INSERT 报 "Field 'user_id' doesn't have a default value"
ALTER TABLE `co_video` MODIFY COLUMN `user_id` BIGINT NULL DEFAULT NULL;
ALTER TABLE `co_video` MODIFY COLUMN `duration_sec` INT NULL DEFAULT 0;
