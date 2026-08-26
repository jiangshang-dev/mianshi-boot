package org.jeecg.modules.mianshi.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

/**
 * 启动时补齐智能采集任务表和后台菜单。
 */
@Slf4j
@Component
@Order(32)
public class CoCollectTaskInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public CoCollectTaskInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS `co_collect_task` (
                      `id` varchar(64) NOT NULL,
                      `create_by` varchar(50) DEFAULT NULL,
                      `create_time` datetime DEFAULT NULL,
                      `update_by` varchar(50) DEFAULT NULL,
                      `update_time` datetime DEFAULT NULL,
                      `group_name` varchar(64) DEFAULT NULL,
                      `category_id` varchar(64) DEFAULT NULL,
                      `category_name` varchar(64) DEFAULT NULL,
                      `sources` varchar(128) DEFAULT NULL,
                      `keyword` varchar(128) DEFAULT NULL,
                      `limit_num` int DEFAULT 30,
                      `publish_status` tinyint(1) DEFAULT 0,
                      `status` varchar(16) DEFAULT NULL,
                      `raw_count` int DEFAULT 0,
                      `inserted_count` int DEFAULT 0,
                      `skipped_count` int DEFAULT 0,
                      `message` varchar(1000) DEFAULT NULL,
                      `started_at` datetime DEFAULT NULL,
                      `finished_at` datetime DEFAULT NULL,
                      PRIMARY KEY (`id`),
                      KEY `idx_status_time` (`status`, `create_time`)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题库智能采集任务'
                    """);
            stmt.execute("""
                    UPDATE `co_collect_task`
                    SET `status` = 'fail',
                        `message` = '服务重启，任务中断',
                        `finished_at` = NOW(),
                        `update_time` = NOW()
                    WHERE `status` = 'running'
                    """);
            ensureMenu(stmt);
            log.info("智能采集表 co_collect_task 与菜单已就绪");
        } catch (Exception e) {
            log.error("初始化智能采集失败", e);
        }
    }

    private void ensureMenu(Statement stmt) throws Exception {
        stmt.execute("""
                INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
                SELECT 'co_menu_collect', 'co_menu_content', '智能采集', '/mianshi/collect', 'mianshi/collect/index', 1, NULL, NULL, 1, NULL, '1', 1.50, 0, NULL, 1, 0, 0, 0, '按分区/分类/来源精准采集题目', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
                FROM DUAL
                WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_collect')
                """);
        stmt.execute("""
                INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
                SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_collect', NULL, NOW(), '127.0.0.1'
                FROM `sys_role_permission` rp
                WHERE rp.permission_id = 'co_menu_category'
                  AND NOT EXISTS (
                    SELECT 1 FROM `sys_role_permission` x
                    WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_collect'
                  )
                """);
    }
}
