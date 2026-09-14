package org.jeecg.modules.cs.config;

import lombok.RequiredArgsConstructor;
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
 * 本地无 Flyway 时补齐客服表字段。
 */
@Slf4j
@Component
@Order(45)
@RequiredArgsConstructor
public class CsSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) {
        ensureColumn("client_ip",
                "ALTER TABLE co_cs_session ADD COLUMN client_ip varchar(64) DEFAULT NULL COMMENT '客户端 IP' AFTER client_source");
        ensureColumn("device_info",
                "ALTER TABLE co_cs_session ADD COLUMN device_info varchar(128) DEFAULT NULL COMMENT '设备信息' AFTER client_ip");
    }

    private void ensureColumn(String column, String alterSql) {
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            String db = conn.getCatalog();
            boolean exists;
            try (ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='" + db
                            + "' AND TABLE_NAME='co_cs_session' AND COLUMN_NAME='" + column + "'")) {
                rs.next();
                exists = rs.getInt(1) > 0;
            }
            if (!exists) {
                st.execute(alterSql);
                log.info("co_cs_session 已补充字段 {}", column);
            }
        } catch (Exception e) {
            log.warn("补充 co_cs_session.{} 失败（表可能尚未创建）: {}", column, e.getMessage());
        }
    }
}
