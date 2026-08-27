-- 码上 Offer 管理后台菜单
-- 可重复执行：先删后插，并授权给管理员角色 admin

SET NAMES utf8mb4;

DELETE FROM `sys_role_permission` WHERE `permission_id` LIKE 'co_menu_%';
DELETE FROM `sys_permission` WHERE `id` LIKE 'co_menu_%';

-- 一级菜单
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
VALUES
('co_menu_root', '', '码上 Offer', '/mianshi', 'layouts/default/index', 1, NULL, '/mianshi/question', 0, NULL, '1', 2.00, 0, 'ant-design:book-outlined', 0, 0, 0, 0, '鸿蒙面试刷题运营后台', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

-- 二级目录
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
VALUES
('co_menu_content', 'co_menu_root', '内容管理', '/mianshi/content', 'layouts/default/index', 1, NULL, '/mianshi/category', 1, NULL, '1', 1.00, 0, 'ant-design:folder-outlined', 0, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_user', 'co_menu_root', '用户运营', '/mianshi/user', 'layouts/default/index', 1, NULL, '/mianshi/appUser', 1, NULL, '1', 2.00, 0, 'ant-design:user-outlined', 0, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_study', 'co_menu_root', '学习数据', '/mianshi/study', 'layouts/default/index', 1, NULL, '/mianshi/studyDaily', 1, NULL, '1', 3.00, 0, 'ant-design:bar-chart-outlined', 0, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_ops', 'co_menu_root', '面试运营', '/mianshi/ops', 'layouts/default/index', 1, NULL, '/mianshi/interviewSession', 1, NULL, '1', 4.00, 0, 'ant-design:audio-outlined', 0, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

-- 叶子菜单
INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
VALUES
('co_menu_catgroup', 'co_menu_content', '分类分区', '/mianshi/categoryGroup', 'mianshi/categoryGroup/index', 1, NULL, NULL, 1, NULL, '1', 0.50, 0, NULL, 1, 0, 0, 0, '首页分区与配色，动态驱动 App', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_category', 'co_menu_content', '分类管理', '/mianshi/category', 'mianshi/category/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_material', 'co_menu_content', '知识库', '/mianshi/material', 'mianshi/material/index', 1, NULL, NULL, 1, NULL, '1', 1.40, 0, NULL, 1, 0, 0, 0, '存放 PDF / 截图等出题素材', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_collect', 'co_menu_content', '智能采集', '/mianshi/collect', 'mianshi/collect/index', 1, NULL, NULL, 1, NULL, '1', 1.50, 0, NULL, 1, 0, 0, 0, '知识库素材和大模型生成题目', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_question', 'co_menu_content', '题目管理', '/mianshi/question', 'mianshi/question/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_ivq', 'co_menu_content', '模拟面试题', '/mianshi/interviewQuestion', 'mianshi/interviewQuestion/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_appuser', 'co_menu_user', 'App用户', '/mianshi/appUser', 'mianshi/appUser/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_resume', 'co_menu_user', '简历管理', '/mianshi/resume', 'mianshi/resume/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_fav', 'co_menu_user', '收藏记录', '/mianshi/favorite', 'mianshi/favorite/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_inbox', 'co_menu_user', '站内信', '/mianshi/inbox', 'mianshi/inbox/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '给全部或指定用户发站内消息', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_feedback', 'co_menu_user', '意见反馈', '/mianshi/feedback', 'mianshi/feedback/index', 1, NULL, NULL, 1, NULL, '1', 5.00, 0, NULL, 1, 0, 0, 0, '查看 App 用户提交的意见反馈', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_daily', 'co_menu_study', '学习统计', '/mianshi/studyDaily', 'mianshi/studyDaily/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_checkin', 'co_menu_study', '打卡记录', '/mianshi/checkin', 'mianshi/checkin/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_progress', 'co_menu_study', '掌握进度', '/mianshi/progress', 'mianshi/progress/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_weak', 'co_menu_study', '薄弱知识点', '/mianshi/weakTopic', 'mianshi/weakTopic/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_session', 'co_menu_ops', '模拟面试', '/mianshi/interviewSession', 'mianshi/interviewSession/index', 1, NULL, NULL, 1, NULL, '1', 1.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_ivopt', 'co_menu_ops', '面试选项', '/mianshi/interviewOption', 'mianshi/interviewOption/index', 1, NULL, NULL, 1, NULL, '1', 0.50, 0, NULL, 1, 0, 0, 0, '岗位/经验/难度动态配置', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_report', 'co_menu_ops', '面试报告', '/mianshi/interviewReport', 'mianshi/interviewReport/index', 1, NULL, NULL, 1, NULL, '1', 2.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0),
('co_menu_ai', 'co_menu_ops', 'AI会话', '/mianshi/aiSession', 'mianshi/aiSession/index', 1, NULL, NULL, 1, NULL, '1', 3.00, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0);

-- 授权给管理员
INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT REPLACE(UUID(), '-', ''), 'f6817f48af4fb3af11b9e8bf182f618b', p.id, NULL, NOW(), '127.0.0.1'
FROM `sys_permission` p
WHERE p.id LIKE 'co_menu_%';
