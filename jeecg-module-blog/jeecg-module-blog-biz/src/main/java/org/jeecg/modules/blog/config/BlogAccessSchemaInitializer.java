package org.jeecg.modules.blog.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 专栏付费/会员字段与积分解锁表。
 */
@Slf4j
@Component
@Order(44)
public class BlogAccessSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public BlogAccessSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_blog_access.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_blog_access.sql，跳过专栏权限字段初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("专栏付费字段与解锁表已就绪");
        } catch (Exception e) {
            log.error("初始化专栏付费表失败", e);
        }
    }
}
