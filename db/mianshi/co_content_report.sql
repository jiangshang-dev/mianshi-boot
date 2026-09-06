-- 内容举报：表 + 管理端菜单。可重复执行。
-- App 提交：POST /api/content-reports
-- 管理端：用户运营 → 内容举报  /mianshi/contentReport → mianshi/contentReport/index

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `co_content_report` (
  `id` varchar(32) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` bigint DEFAULT NULL,
  `target_type` varchar(32) NOT NULL,
  `target_id` varchar(64) NOT NULL,
  `target_title` varchar(255) DEFAULT NULL,
  `report_type` varchar(32) DEFAULT NULL,
  `content` varchar(512) DEFAULT NULL,
  `ip_address` varchar(64) DEFAULT NULL,
  `status` int DEFAULT 0 COMMENT '0待处理 1已处理 2已忽略',
  PRIMARY KEY (`id`),
  KEY `idx_co_creport_target` (`target_type`, `target_id`),
  KEY `idx_co_creport_user` (`user_id`),
  KEY `idx_co_creport_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容举报';

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT 'co_menu_creport', 'co_menu_user', '内容举报', '/mianshi/contentReport', 'mianshi/contentReport/index', 1, NULL, NULL, 1, NULL, '1', 6.00, 0, NULL, 1, 0, 0, 0, 'App 帖子/评论举报', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_creport');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_creport', NULL, NOW(), '127.0.0.1'
FROM `sys_role_permission` rp
WHERE rp.permission_id = 'co_menu_appuser'
  AND NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` x
    WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_creport'
  );
