//package org.jeecg.modules.mianshi.config;
//
//import lombok.extern.slf4j.Slf4j;
//import org.jeecg.modules.mianshi.util.MianshiIds;
//import org.springframework.boot.ApplicationArguments;
//import org.springframework.boot.ApplicationRunner;
//import org.springframework.core.annotation.Order;
//import org.springframework.stereotype.Component;
//
//import javax.sql.DataSource;
//import java.sql.Connection;
//import java.sql.PreparedStatement;
//import java.sql.ResultSet;
//import java.sql.Statement;
//
///**
// * 启动时补齐分类分区表、默认分区（技能/公司/专项）和后台菜单。
// */
//@Slf4j
//@Component
//@Order(28)
//public class CoCategoryGroupInitializer implements ApplicationRunner {
//
//    private final DataSource dataSource;
//
//    public CoCategoryGroupInitializer(DataSource dataSource) {
//        this.dataSource = dataSource;
//    }
//
//    @Override
//    public void run(ApplicationArguments args) {
//        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
//            stmt.execute("""
//                    CREATE TABLE IF NOT EXISTS `co_category_group` (
//                      `id` varchar(64) NOT NULL,
//                      `create_by` varchar(50) DEFAULT NULL,
//                      `create_time` datetime DEFAULT NULL,
//                      `update_by` varchar(50) DEFAULT NULL,
//                      `update_time` datetime DEFAULT NULL,
//                      `name` varchar(64) NOT NULL COMMENT '分区编码，对应 co_category.group_name',
//                      `title` varchar(64) DEFAULT NULL COMMENT 'App 展示标题',
//                      `bg_color` varchar(20) DEFAULT NULL COMMENT '标签底色',
//                      `text_color` varchar(20) DEFAULT NULL COMMENT '标签文字色',
//                      `order_num` int DEFAULT 0,
//                      `status` tinyint(1) DEFAULT 1,
//                      `remark` varchar(255) DEFAULT NULL,
//                      PRIMARY KEY (`id`),
//                      UNIQUE KEY `uk_name` (`name`)
//                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题库分类分区'
//                    """);
//            seedDefaults(stmt);
//            syncFromCategories(conn);
//            ensureMenu(stmt);
//            log.info("分类分区表 co_category_group 与菜单已就绪");
//        } catch (Exception e) {
//            log.error("初始化分类分区失败", e);
//        }
//    }
//
//    private void seedDefaults(Statement stmt) throws Exception {
//        stmt.execute("""
//                INSERT INTO `co_category_group`
//                (`id`, `create_by`, `create_time`, `name`, `title`, `bg_color`, `text_color`, `order_num`, `status`)
//                SELECT 'cg_skill', 'system', NOW(), '技能', '热门技能', '#FFEDD5', '#9A3412', 10, 1 FROM DUAL
//                WHERE NOT EXISTS (SELECT 1 FROM `co_category_group` WHERE `name` = '技能')
//                """);
//        stmt.execute("""
//                INSERT INTO `co_category_group`
//                (`id`, `create_by`, `create_time`, `name`, `title`, `bg_color`, `text_color`, `order_num`, `status`)
//                SELECT 'cg_company', 'system', NOW(), '公司', '公司题库', '#DBEAFE', '#1E40AF', 20, 1 FROM DUAL
//                WHERE NOT EXISTS (SELECT 1 FROM `co_category_group` WHERE `name` = '公司')
//                """);
//        stmt.execute("""
//                INSERT INTO `co_category_group`
//                (`id`, `create_by`, `create_time`, `name`, `title`, `bg_color`, `text_color`, `order_num`, `status`)
//                SELECT 'cg_special', 'system', NOW(), '专项', '专项', '#DCFCE7', '#166534', 30, 1 FROM DUAL
//                WHERE NOT EXISTS (SELECT 1 FROM `co_category_group` WHERE `name` = '专项')
//                """);
//    }
//
//    private void syncFromCategories(Connection conn) throws Exception {
//        try (Statement stmt = conn.createStatement();
//             ResultSet rs = stmt.executeQuery("""
//                     SELECT DISTINCT group_name FROM co_category
//                     WHERE group_name IS NOT NULL AND TRIM(group_name) <> ''
//                     """);
//             PreparedStatement insert = conn.prepareStatement("""
//                     INSERT INTO co_category_group
//                     (id, create_by, create_time, name, title, bg_color, text_color, order_num, status)
//                     SELECT ?, 'system', NOW(), ?, ?, '#F3F4F6', '#374151', 90, 1 FROM DUAL
//                     WHERE NOT EXISTS (SELECT 1 FROM co_category_group WHERE name = ?)
//                     """)) {
//            while (rs.next()) {
//                String name = rs.getString(1);
//                insert.setString(1, MianshiIds.snowflake());
//                insert.setString(2, name);
//                insert.setString(3, name);
//                insert.setString(4, name);
//                insert.executeUpdate();
//            }
//        } catch (Exception e) {
//            log.warn("从已有分类同步分区失败（可忽略）: {}", e.getMessage());
//        }
//    }
//
//    private void ensureMenu(Statement stmt) throws Exception {
//        stmt.execute("""
//                INSERT INTO `sys_permission` (`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
//                SELECT 'co_menu_catgroup', 'co_menu_content', '分类分区', '/mianshi/categoryGroup', 'mianshi/categoryGroup/index', 1, NULL, NULL, 1, NULL, '1', 0.50, 0, NULL, 1, 0, 0, 0, '首页分区与配色，动态驱动 App', 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
//                FROM DUAL
//                WHERE NOT EXISTS (SELECT 1 FROM `sys_permission` WHERE `id` = 'co_menu_catgroup')
//                """);
//        stmt.execute("""
//                INSERT INTO `sys_role_permission` (`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
//                SELECT REPLACE(UUID(), '-', ''), rp.role_id, 'co_menu_catgroup', NULL, NOW(), '127.0.0.1'
//                FROM `sys_role_permission` rp
//                WHERE rp.permission_id = 'co_menu_category'
//                  AND NOT EXISTS (
//                    SELECT 1 FROM `sys_role_permission` x
//                    WHERE x.role_id = rp.role_id AND x.permission_id = 'co_menu_catgroup'
//                  )
//                """);
//    }
//}
