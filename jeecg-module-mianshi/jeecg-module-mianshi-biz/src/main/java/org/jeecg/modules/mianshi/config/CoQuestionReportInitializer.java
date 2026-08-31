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
 * 启动时补齐题目纠错表，避免 App 提交打到不存在的表。
 */
@Slf4j
@Component
@Order(36)
public class CoQuestionReportInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public CoQuestionReportInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS `co_question_report` (
                      `id` varchar(36) NOT NULL,
                      `create_by` varchar(50) DEFAULT NULL,
                      `create_time` datetime DEFAULT NULL,
                      `update_by` varchar(50) DEFAULT NULL,
                      `update_time` datetime DEFAULT NULL,
                      `user_id` varchar(36) DEFAULT NULL,
                      `question_id` varchar(64) NOT NULL,
                      `question_title` varchar(500) DEFAULT NULL,
                      `report_type` varchar(32) NOT NULL,
                      `content` text NOT NULL,
                      `contact` varchar(128) DEFAULT NULL,
                      `status` tinyint(1) DEFAULT 0,
                      `remark` varchar(500) DEFAULT NULL,
                      PRIMARY KEY (`id`),
                      KEY `idx_co_qreport_question` (`question_id`),
                      KEY `idx_co_qreport_status` (`status`),
                      KEY `idx_co_qreport_user` (`user_id`)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目纠错反馈'
                    """);
            log.info("题目纠错表 co_question_report 已就绪");
        } catch (Exception e) {
            log.error("初始化题目纠错表失败", e);
        }
    }
}
