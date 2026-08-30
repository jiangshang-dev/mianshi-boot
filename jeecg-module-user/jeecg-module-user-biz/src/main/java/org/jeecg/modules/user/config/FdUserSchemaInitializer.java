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

/**
 * 个人开发者本地库没有 Flyway 时，自动建 App 用户表（前缀 co_）。
 */
@Slf4j
@Component
@Order(20)
public class FdUserSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public FdUserSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        String userSql = """
                CREATE TABLE IF NOT EXISTS co_user (
                  id bigint NOT NULL COMMENT '主键',
                  username varchar(64) DEFAULT NULL,
                  password varchar(128) DEFAULT NULL,
                  salt varchar(32) DEFAULT NULL,
                  nickname varchar(64) DEFAULT NULL,
                  avatar varchar(512) DEFAULT NULL,
                  phone varchar(32) DEFAULT NULL,
                  email varchar(128) DEFAULT NULL,
                  gender varchar(8) DEFAULT NULL,
                  birthday datetime DEFAULT NULL,
                  province varchar(64) DEFAULT NULL,
                  city varchar(64) DEFAULT NULL,
                  district varchar(64) DEFAULT NULL,
                  sign varchar(255) DEFAULT NULL,
                  cooking_level int DEFAULT NULL,
                  taste_preference varchar(128) DEFAULT NULL,
                  dietary_preference varchar(128) DEFAULT NULL,
                  notify_enabled int DEFAULT 1,
                  ai_enabled int DEFAULT 1 COMMENT 'AI开关 1开 0关',
                  ai_violate_count int DEFAULT 0 COMMENT 'AI违规提问次数',
                  activity_enabled int DEFAULT 1,
                  growth_value int DEFAULT 0,
                  points int DEFAULT 0,
                  check_in_days int DEFAULT 0,
                  member_status int DEFAULT 0,
                  member_expire_time bigint DEFAULT NULL,
                  member_plan_code varchar(64) DEFAULT NULL,
                  register_source varchar(16) DEFAULT NULL,
                  client_source varchar(16) DEFAULT NULL,
                  status int DEFAULT 1,
                  create_user int DEFAULT NULL,
                  create_time bigint DEFAULT NULL,
                  update_user int DEFAULT NULL,
                  update_time bigint DEFAULT NULL,
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_co_user_username (username),
                  KEY idx_co_user_phone (phone),
                  KEY idx_co_user_email (email)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App用户'
                """;
        String authSql = """
                CREATE TABLE IF NOT EXISTS co_user_auth (
                  id bigint NOT NULL COMMENT '主键',
                  user_id bigint NOT NULL,
                  identity_type varchar(32) NOT NULL,
                  identifier varchar(128) NOT NULL,
                  credential varchar(512) DEFAULT NULL,
                  nickname varchar(64) DEFAULT NULL,
                  avatar varchar(512) DEFAULT NULL,
                  create_user int DEFAULT NULL,
                  create_time bigint DEFAULT NULL,
                  update_user int DEFAULT NULL,
                  update_time bigint DEFAULT NULL,
                  PRIMARY KEY (id),
                  UNIQUE KEY uk_co_user_auth_type_id (identity_type, identifier),
                  KEY idx_co_user_auth_user (user_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App用户第三方登录'
                """;
        String feedbackSql = """
                CREATE TABLE IF NOT EXISTS co_user_feedback (
                  id bigint NOT NULL COMMENT '主键',
                  user_id bigint DEFAULT NULL,
                  feedback_type varchar(32) DEFAULT NULL,
                  content text,
                  contact varchar(128) DEFAULT NULL,
                  images text,
                  status int DEFAULT 0 COMMENT '0待处理 1已处理',
                  create_time bigint DEFAULT NULL,
                  PRIMARY KEY (id),
                  KEY idx_co_user_feedback_user (user_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App用户反馈'
                """;
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            renameIfNeeded(conn, stmt, "fd_user", "co_user");
            renameIfNeeded(conn, stmt, "fd_user_auth", "co_user_auth");
            renameIfNeeded(conn, stmt, "fd_user_feedback", "co_user_feedback");
            stmt.execute(userSql);
            stmt.execute(authSql);
            stmt.execute(feedbackSql);
            ensureColumn(conn, stmt, "co_user", "register_source",
                    "varchar(16) DEFAULT NULL COMMENT '注册端 harmony/ios/android'");
            ensureColumn(conn, stmt, "co_user", "client_source",
                    "varchar(16) DEFAULT NULL COMMENT '最近登录端 harmony/ios/android'");
            ensureColumn(conn, stmt, "co_user", "ai_enabled",
                    "int DEFAULT 1 COMMENT 'AI开关 1开 0关'");
            ensureColumn(conn, stmt, "co_user", "ai_violate_count",
                    "int DEFAULT 0 COMMENT 'AI违规提问次数'");
            ensureColumn(conn, stmt, "co_user", "comment_enabled",
                    "int DEFAULT 1 COMMENT '评论开关 1开 0关'");
            ensureColumn(conn, stmt, "co_user", "comment_violate_count",
                    "int DEFAULT 0 COMMENT '评论违规次数'");
            ensureColumn(conn, stmt, "co_user", "ip_address",
                    "varchar(64) DEFAULT NULL COMMENT '最近登录IP'");
            ensureColumn(conn, stmt, "co_user", "login_device",
                    "varchar(64) DEFAULT NULL COMMENT '最近登录设备型号'");
            log.info("App 用户表 co_user / co_user_auth / co_user_feedback 已就绪");
        } catch (Exception e) {
            log.error("初始化 App 用户表失败", e);
        }
    }

    private void renameIfNeeded(Connection conn, Statement stmt, String oldName, String newName) {
        try {
            if (tableExists(conn, oldName) && !tableExists(conn, newName)) {
                stmt.execute("RENAME TABLE `" + oldName + "` TO `" + newName + "`");
                log.info("已将 {} 重命名为 {}", oldName, newName);
            }
        } catch (Exception e) {
            log.warn("重命名表 {} -> {} 跳过: {}", oldName, newName, e.getMessage());
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws Exception {
        try (ResultSet rs = conn.getMetaData().getTables(conn.getCatalog(), null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private void ensureColumn(Connection conn, Statement stmt, String table, String column, String definition) {
        try {
            if (!columnExists(conn, table, column)) {
                stmt.execute("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
                log.info("已为 {} 增加列 {}", table, column);
            }
        } catch (Exception e) {
            log.warn("为 {} 增加列 {} 跳过: {}", table, column, e.getMessage());
        }
    }

    private boolean columnExists(Connection conn, String table, String column) throws Exception {
        try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }
}
