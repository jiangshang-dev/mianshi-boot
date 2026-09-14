-- 码上 Offer 在线客服（会话 + 消息 + 管理菜单）
-- 可重复执行：建表 IF NOT EXISTS；菜单按 id 判断

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- 1. 客服会话
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `co_cs_session`;
CREATE TABLE IF NOT EXISTS `co_cs_session` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `user_id` bigint NOT NULL COMMENT 'App/PC 用户 fd_user.id',
  `user_nickname` varchar(64) DEFAULT NULL,
  `user_avatar` varchar(512) DEFAULT NULL,
  `client_source` varchar(32) DEFAULT NULL COMMENT 'pc/harmony/android/ios',
  `client_ip` varchar(64) DEFAULT NULL COMMENT '客户端 IP',
  `device_info` varchar(128) DEFAULT NULL COMMENT '设备信息',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0排队 1进行中 2已关闭',
  `agent_id` varchar(64) DEFAULT NULL COMMENT '接待客服 sys_user.id',
  `agent_name` varchar(64) DEFAULT NULL,
  `last_msg` varchar(500) DEFAULT NULL,
  `last_msg_time` datetime DEFAULT NULL,
  `unread_user` int NOT NULL DEFAULT 0 COMMENT '用户未读',
  `unread_agent` int NOT NULL DEFAULT 0 COMMENT '客服未读',
  PRIMARY KEY (`id`),
  KEY `idx_cs_session_user` (`user_id`, `status`),
  KEY `idx_cs_session_agent` (`agent_id`, `status`),
  KEY `idx_cs_session_last` (`status`, `last_msg_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='在线客服会话';

-- 已有库补字段（可重复执行）
SET @db := DATABASE();
SET @sql := (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE `co_cs_session` ADD COLUMN `client_ip` varchar(64) DEFAULT NULL COMMENT ''客户端 IP'' AFTER `client_source`',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'co_cs_session' AND COLUMN_NAME = 'client_ip'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE `co_cs_session` ADD COLUMN `device_info` varchar(128) DEFAULT NULL COMMENT ''设备信息'' AFTER `client_ip`',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'co_cs_session' AND COLUMN_NAME = 'device_info'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2. 客服消息
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `co_cs_message` (
  `id` varchar(36) NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `session_id` varchar(36) NOT NULL,
  `sender_type` varchar(16) NOT NULL COMMENT 'user/agent/system',
  `sender_id` varchar(64) DEFAULT NULL,
  `sender_name` varchar(64) DEFAULT NULL,
  `msg_type` varchar(16) NOT NULL DEFAULT 'text' COMMENT 'text',
  `content` text NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cs_msg_session` (`session_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='在线客服消息';

-- ---------------------------------------------------------------------------
-- 3. 管理后台菜单（挂在「用户运营」下）
-- ---------------------------------------------------------------------------
INSERT INTO `sys_permission` (
  `id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`,
  `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`,
  `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`,
  `del_flag`, `rule_flag`, `status`, `internal_or_external`
)
SELECT
  'co_menu_cs', 'co_menu_user', '在线客服', '/mianshi/csSession', 'mianshi/csSession/index', 1, NULL, NULL,
  1, NULL, '1', 6.00, 0, NULL, 1, 0,
  0, 0, 'WebSocket 在线客服接待', 'admin', NOW(), NULL, NULL,
  0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_cs');

INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', 'co_menu_cs', NULL, NOW(), '127.0.0.1'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `sys_role_permission`
  WHERE `role_id` = 'f6817f48af4fb3af11b9e8bf182f618b' AND `permission_id` = 'co_menu_cs'
);
