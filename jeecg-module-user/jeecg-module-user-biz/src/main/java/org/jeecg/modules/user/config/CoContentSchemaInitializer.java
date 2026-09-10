package org.jeecg.modules.user.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@Slf4j
@Component
@Order(25)
public class CoContentSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public CoContentSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        String reportSql = """
                CREATE TABLE IF NOT EXISTS co_content_report (
                  id varchar(32) NOT NULL,
                  create_time datetime DEFAULT NULL,
                  update_time datetime DEFAULT NULL,
                  user_id bigint DEFAULT NULL,
                  target_type varchar(32) NOT NULL,
                  target_id varchar(64) NOT NULL,
                  target_title varchar(255) DEFAULT NULL,
                  report_type varchar(32) DEFAULT NULL,
                  content varchar(512) DEFAULT NULL,
                  ip_address varchar(64) DEFAULT NULL,
                  status int DEFAULT 0,
                  PRIMARY KEY (id),
                  KEY idx_co_creport_target (target_type, target_id),
                  KEY idx_co_creport_user (user_id),
                  KEY idx_co_creport_status (status)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容举报'
                """;
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(reportSql);
            ensureColumn(conn, stmt, "co_forum_post", "ip_address",
                    "varchar(64) DEFAULT NULL COMMENT '发帖IP'");
            ensureColumn(conn, stmt, "co_forum_reply", "ip_address",
                    "varchar(64) DEFAULT NULL COMMENT '评论IP'");
            ensureColumn(conn, stmt, "co_blog_article", "ip_address",
                    "varchar(64) DEFAULT NULL COMMENT '作者IP'");
            ensureColumn(conn, stmt, "co_blog_article", "author_user_id",
                    "bigint DEFAULT NULL COMMENT '投稿用户ID'");
            ensureColumn(conn, stmt, "co_blog_article", "reject_reason",
                    "varchar(500) DEFAULT NULL COMMENT '驳回原因'");
            ensureColumn(conn, stmt, "co_blog_comment", "ip_address",
                    "varchar(64) DEFAULT NULL COMMENT '评论IP'");
            ensureColumn(conn, stmt, "co_question_comment", "ip_address",
                    "varchar(64) DEFAULT NULL COMMENT '评论IP'");
            ensureMenu(stmt);
            log.info("内容举报表、菜单与 IP 字段已就绪");
        } catch (Exception e) {
            log.error("初始化内容举报/IP 字段失败", e);
        }
    }

    private void ensureMenu(Statement stmt) {
        try {
            stmt.execute("""
                    INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
                    SELECT 'co_menu_creport', 'co_menu_user', '内容举报', '/mianshi/contentReport', 'mianshi/contentReport/index', 1, NULL, NULL, 1, NULL, '1', 6.00, 0, NULL, 1, 0, 0, 0, 'App 帖子/评论举报', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
                    FROM DUAL
                    WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_creport')
                    """);
            stmt.execute("""
                    INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
                    SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_creport', NULL, NOW(), '127.0.0.1'
                    FROM `sys_role_permission` rp
                    WHERE rp.permission_id = 'co_menu_appuser'
                      AND NOT EXISTS (
                        SELECT 1 FROM `sys_role_permission` x
                        WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_creport'
                      )
                    """);
        } catch (Exception e) {
            log.warn("写入内容举报菜单跳过: {}", e.getMessage());
        }
    }

    private void ensureColumn(Connection conn, Statement stmt, String table, String column, String definition) {
        try {
            if (tableExists(conn, table) && !columnExists(conn, table, column)) {
                stmt.execute("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
                log.info("已为 {} 增加列 {}", table, column);
            }
        } catch (Exception e) {
            log.warn("为 {} 增加列 {} 跳过: {}", table, column, e.getMessage());
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws Exception {
        try (ResultSet rs = conn.getMetaData().getTables(conn.getCatalog(), null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private boolean columnExists(Connection conn, String table, String column) throws Exception {
        try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }
}
