-- ============================================================
-- 云文档管理后台菜单（Jeecg sys_permission）
-- 前端：jeecgboot-vue3/src/views/clouddocs/**
-- 执行后给 admin 角色授权（见文件末尾注释）
-- ============================================================

INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
VALUES ('3100100000000000001', '', '云文档运营', '/clouddocs', 'layouts/default/index', 1, NULL, '/clouddocs/space', 0, NULL, '0', 6.00, 0, 'ant-design:cloud-outlined', 0, 0, 0, 0, 'AI智能云文档运营后台', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO `sys_permission` VALUES ('3100100000000000011', '3100100000000000001', '空间管理', '/clouddocs/space', 'clouddocs/space/index', 1, NULL, NULL, 1, NULL, '0', 1.00, 0, 'ant-design:folder-outlined', 1, 1, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);
INSERT INTO `sys_permission` VALUES ('3100100000000000012', '3100100000000000011', '编辑空间', NULL, NULL, 0, NULL, NULL, 2, 'cd:space:edit', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);
INSERT INTO `sys_permission` VALUES ('3100100000000000013', '3100100000000000011', '删除空间', NULL, NULL, 0, NULL, NULL, 2, 'cd:space:delete', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO `sys_permission` VALUES ('3100100000000000021', '3100100000000000001', '文档节点', '/clouddocs/node', 'clouddocs/node/index', 1, NULL, NULL, 1, NULL, '0', 2.00, 0, 'ant-design:file-text-outlined', 1, 1, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);
INSERT INTO `sys_permission` VALUES ('3100100000000000022', '3100100000000000021', '删除文档', NULL, NULL, 0, NULL, NULL, 2, 'cd:node:delete', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO `sys_permission` VALUES ('3100100000000000031', '3100100000000000001', '导入导出任务', '/clouddocs/convert', 'clouddocs/convert/index', 1, NULL, NULL, 1, NULL, '0', 3.00, 0, 'ant-design:swap-outlined', 1, 1, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO `sys_permission` VALUES ('3100100000000000041', '3100100000000000001', '多维表格', '/clouddocs/bitable', 'clouddocs/bitable/index', 1, NULL, NULL, 1, NULL, '0', 4.00, 0, 'ant-design:table-outlined', 1, 1, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

INSERT INTO `sys_permission` VALUES ('3100100000000000051', '3100100000000000001', '模板管理', '/clouddocs/template', 'clouddocs/template/index', 1, NULL, NULL, 1, NULL, '0', 5.00, 0, 'ant-design:appstore-outlined', 1, 1, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

-- 给 admin 角色授权（角色ID请按环境替换）
-- INSERT INTO sys_role_permission (id, role_id, permission_id)
-- SELECT REPLACE(UUID(),'-',''), 'f6817f48af4fb3af11b9e8bf182f966b', id
-- FROM sys_permission WHERE id LIKE '3100100000000000%';
