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
// * Flyway 在本地是关闭的，启动时补齐面试选项表和「面试选项」菜单。
// */
//@Slf4j
//@Component
//@Order(30)
//public class CoInterviewOptionInitializer implements ApplicationRunner {
//
//    private final DataSource dataSource;
//
//    public CoInterviewOptionInitializer(DataSource dataSource) {
//        this.dataSource = dataSource;
//    }
//
//    @Override
//    public void run(ApplicationArguments args) {
//        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
//            stmt.execute("""
//                    CREATE TABLE IF NOT EXISTS `co_interview_option` (
//                      `id` varchar(36) NOT NULL,
//                      `create_by` varchar(50) DEFAULT NULL,
//                      `create_time` datetime DEFAULT NULL,
//                      `update_by` varchar(50) DEFAULT NULL,
//                      `update_time` datetime DEFAULT NULL,
//                      `option_type` varchar(32) NOT NULL COMMENT 'role岗位/level经验/difficulty难度',
//                      `name` varchar(64) NOT NULL COMMENT '展示名称',
//                      `interviewer_title` varchar(64) DEFAULT NULL COMMENT '面试官人设，仅岗位使用',
//                      `aliases` varchar(255) DEFAULT NULL COMMENT '简历匹配关键词，逗号分隔',
//                      `focus_modules` varchar(512) DEFAULT NULL COMMENT '考察方向，逗号分隔',
//                      `is_default` tinyint(1) DEFAULT 0 COMMENT '是否默认选中',
//                      `order_num` int DEFAULT 0 COMMENT '排序，越小越靠前',
//                      `status` int DEFAULT 1 COMMENT '1启用 0停用',
//                      `remark` varchar(255) DEFAULT NULL,
//                      PRIMARY KEY (`id`),
//                      KEY `idx_type_status_order` (`option_type`, `status`, `order_num`)
//                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模拟面试选项'
//                    """);
//            seedIfEmpty(stmt);
//            ensureMenu(stmt);
//            log.info("面试选项表 co_interview_option 与菜单已就绪");
//        } catch (Exception e) {
//            log.error("初始化面试选项失败", e);
//        }
//    }
//
//    private void seedIfEmpty(Statement stmt) throws Exception {
//        try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM co_interview_option")) {
//            if (rs.next() && rs.getInt(1) > 0) {
//                return;
//            }
//        }
//        stmt.execute("""
//                INSERT INTO `co_interview_option`
//                (`id`, `create_by`, `create_time`, `option_type`, `name`, `interviewer_title`, `aliases`, `focus_modules`, `is_default`, `order_num`, `status`)
//                VALUES
//                ('ivopt_role_qa', 'admin', NOW(), 'role', '测试开发', '资深测试开发面试官', '测试开发,自动化测试,selenium,junit', '接口与自动化测试,质量保障体系', 0, 10, 1),
//                ('ivopt_role_fe', 'admin', NOW(), 'role', '前端', '资深前端面试官', '前端,vue,react,typescript', 'JavaScript / TypeScript,Vue / React,工程化与性能', 0, 20, 1),
//                ('ivopt_role_ai', 'admin', NOW(), 'role', 'AI 应用开发', '资深AI 应用开发面试官', 'rag,llm,大模型,智能体,langchain,AI 应用', 'RAG / 检索,Prompt / Agent', 0, 30, 1),
//                ('ivopt_role_java_senior', 'admin', NOW(), 'role', '高级 Java', '资深高级 Java面试官', '架构师,架构,技术专家,高级开发', '系统设计,Java 进阶', 0, 40, 1),
//                ('ivopt_role_java', 'admin', NOW(), 'role', 'Java 后端', '资深Java 后端面试官', 'java,spring,后端,mybatis', 'Java 集合与并发,JVM,Spring,MySQL,Redis,消息队列', 1, 50, 1),
//                ('ivopt_level_fresh', 'admin', NOW(), 'level', '应届', NULL, '应届,实习,校园', NULL, 0, 10, 1),
//                ('ivopt_level_1', 'admin', NOW(), 'level', '1～3 年', NULL, '1～3,1-3,两年,2年,三年,3年', NULL, 1, 20, 1),
//                ('ivopt_level_3', 'admin', NOW(), 'level', '3～5 年', NULL, '3～5,3-5,四年,4年', NULL, 0, 30, 1),
//                ('ivopt_level_5', 'admin', NOW(), 'level', '5 年以上', NULL, '5 年,五年,6年,十年,8年', NULL, 0, 40, 1),
//                ('ivopt_diff_easy', 'admin', NOW(), 'difficulty', '简单', NULL, NULL, NULL, 0, 10, 1),
//                ('ivopt_diff_mid', 'admin', NOW(), 'difficulty', '中等', NULL, NULL, NULL, 1, 20, 1),
//                ('ivopt_diff_hard', 'admin', NOW(), 'difficulty', '困难', NULL, NULL, NULL, 0, 30, 1),
//                ('ivopt_diff_big', 'admin', NOW(), 'difficulty', '大厂', NULL, NULL, NULL, 0, 40, 1)
//                """);
//    }
//
//    private void ensureMenu(Statement stmt) throws Exception {
//        stmt.execute("""
//                INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
//                SELECT 'co_menu_ivopt', 'co_menu_ops', '面试选项', '/mianshi/interviewOption', 'mianshi/interviewOption/index', 1, NULL, NULL, 1, NULL, '1', 0.50, 0, NULL, 1, 0, 0, 0, '岗位/经验/难度动态配置', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
//                FROM DUAL
//                WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_ivopt')
//                """);
//        stmt.execute("""
//                INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
//                SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_ivopt', NULL, NOW(), '127.0.0.1'
//                FROM `sys_role_permission` rp
//                WHERE rp.permission_id = 'co_menu_session'
//                  AND NOT EXISTS (
//                    SELECT 1 FROM `sys_role_permission` x
//                    WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_ivopt'
//                  )
//                """);
//    }
//}
