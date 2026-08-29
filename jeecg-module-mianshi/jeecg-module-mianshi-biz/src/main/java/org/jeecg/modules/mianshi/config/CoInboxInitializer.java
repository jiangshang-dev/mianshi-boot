//package org.jeecg.modules.mianshi.config;
//
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.boot.ApplicationArguments;
//import org.springframework.boot.ApplicationRunner;
//import org.springframework.core.annotation.Order;
//import org.springframework.stereotype.Component;
//
//import javax.sql.DataSource;
//import java.sql.Connection;
//import java.sql.Statement;
//
//@Slf4j
//@Component
//@Order(33)
//public class CoInboxInitializer implements ApplicationRunner {
//
//    private final DataSource dataSource;
//
//    public CoInboxInitializer(DataSource dataSource) {
//        this.dataSource = dataSource;
//    }
//
//    @Override
//    public void run(ApplicationArguments args) {
//        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
//            stmt.execute("""
//                    CREATE TABLE IF NOT EXISTS `co_inbox` (
//                      `id` varchar(64) NOT NULL,
//                      `title` varchar(128) DEFAULT NULL,
//                      `content` text,
//                      `target_type` varchar(16) DEFAULT 'ALL',
//                      `target_user_ids` text,
//                      `create_by` varchar(50) DEFAULT NULL,
//                      `create_time` datetime DEFAULT NULL,
//                      `update_time` datetime DEFAULT NULL,
//                      PRIMARY KEY (`id`),
//                      KEY `idx_inbox_time` (`create_time`)
//                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内信'
//                    """);
//            stmt.execute("""
//                    CREATE TABLE IF NOT EXISTS `co_inbox_read` (
//                      `id` varchar(64) NOT NULL,
//                      `message_id` varchar(64) DEFAULT NULL,
//                      `user_id` varchar(64) DEFAULT NULL,
//                      `read_time` datetime DEFAULT NULL,
//                      PRIMARY KEY (`id`),
//                      UNIQUE KEY `uk_inbox_user` (`message_id`, `user_id`)
//                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内信已读'
//                    """);
//            stmt.execute("""
//                    INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
//                    SELECT 'co_menu_inbox', 'co_menu_user', '站内信', '/mianshi/inbox', 'mianshi/inbox/index', 1, NULL, NULL, 1, NULL, '1', 4.00, 0, NULL, 1, 0, 0, 0, '给全部或指定用户发站内消息', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
//                    FROM DUAL
//                    WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_inbox')
//                    """);
//            stmt.execute("""
//                    INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
//                    SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_inbox', NULL, NOW(), '127.0.0.1'
//                    FROM `sys_role_permission` rp
//                    WHERE rp.permission_id = 'co_menu_appuser'
//                      AND NOT EXISTS (
//                        SELECT 1 FROM `sys_role_permission` x
//                        WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_inbox'
//                      )
//                    """);
//            stmt.execute("""
//                    INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
//                    SELECT 'co_menu_feedback', 'co_menu_user', '意见反馈', '/mianshi/feedback', 'mianshi/feedback/index', 1, NULL, NULL, 1, NULL, '1', 5.00, 0, NULL, 1, 0, 0, 0, '查看 App 用户提交的意见反馈', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
//                    FROM DUAL
//                    WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_feedback')
//                    """);
//            stmt.execute("""
//                    INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
//                    SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_feedback', NULL, NOW(), '127.0.0.1'
//                    FROM `sys_role_permission` rp
//                    WHERE rp.permission_id = 'co_menu_appuser'
//                      AND NOT EXISTS (
//                        SELECT 1 FROM `sys_role_permission` x
//                        WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_feedback'
//                      )
//                    """);
//            log.info("站内信 / 意见反馈菜单已就绪");
//        } catch (Exception e) {
//            log.error("初始化站内信失败", e);
//        }
//    }
//}
