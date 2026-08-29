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
//import java.sql.ResultSet;
//import java.sql.Statement;
//
///**
// * 启动时补齐 App 功能开关表，默认打开评论区。
// */
//@Slf4j
//@Component
//@Order(31)
//public class CoAppSettingInitializer implements ApplicationRunner {
//
//    private final DataSource dataSource;
//
//    public CoAppSettingInitializer(DataSource dataSource) {
//        this.dataSource = dataSource;
//    }
//
//    @Override
//    public void run(ApplicationArguments args) {
//        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
//            stmt.execute("""
//                    CREATE TABLE IF NOT EXISTS `co_app_setting` (
//                      `id` varchar(64) NOT NULL,
//                      `setting_key` varchar(64) NOT NULL COMMENT '开关键',
//                      `setting_value` varchar(255) DEFAULT NULL COMMENT '开关值',
//                      `update_time` datetime DEFAULT NULL,
//                      PRIMARY KEY (`id`),
//                      UNIQUE KEY `uk_setting_key` (`setting_key`)
//                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='App功能开关'
//                    """);
//            seedIfMissing(stmt);
//            log.info("App 功能开关表 co_app_setting 已就绪");
//        } catch (Exception e) {
//            log.error("初始化 App 功能开关失败", e);
//        }
//    }
//
//    private void seedIfMissing(Statement stmt) throws Exception {
//        seedKey(stmt, "appset_comment", "comment_enabled");
//        seedKey(stmt, "appset_qai", "question_ai_enabled");
//        seedKey(stmt, "appset_ivai", "interview_ai_enabled");
//    }
//
//    private void seedKey(Statement stmt, String id, String key) throws Exception {
//        try (ResultSet rs = stmt.executeQuery(
//                "SELECT COUNT(*) FROM co_app_setting WHERE setting_key = '" + key + "'")) {
//            if (rs.next() && rs.getInt(1) > 0) {
//                return;
//            }
//        }
//        stmt.execute("INSERT INTO `co_app_setting` (`id`, `setting_key`, `setting_value`, `update_time`) VALUES ('"
//                + id + "', '" + key + "', '1', NOW())");
//    }
//}
