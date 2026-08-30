package org.jeecg.modules.ai.config;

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
 * 本地库补齐 AI 会话/消息的 IP、设备字段。
 */
@Slf4j
@Component
@Order(21)
public class CoAiSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public CoAiSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            ensureColumn(conn, stmt, "co_ai_chat_message", "ip_address",
                    "varchar(255) DEFAULT NULL COMMENT 'ip地址'");
            ensureColumn(conn, stmt, "co_ai_chat_message", "user_device",
                    "varchar(255) DEFAULT NULL COMMENT '用户设备'");
            ensureColumn(conn, stmt, "co_ai_chat_session", "ip_address",
                    "varchar(255) DEFAULT NULL COMMENT 'ip地址'");
            ensureColumn(conn, stmt, "co_ai_chat_session", "user_device",
                    "varchar(255) DEFAULT NULL COMMENT '用户设备'");
        } catch (Exception e) {
            log.error("补齐 AI 会话 IP/设备字段失败", e);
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
