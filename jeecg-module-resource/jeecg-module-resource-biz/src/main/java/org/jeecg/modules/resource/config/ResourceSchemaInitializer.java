package org.jeecg.modules.resource.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 资源域建表：统一资源、分类、标签、内容关联。
 */
@Slf4j
@Component
@Order(46)
public class ResourceSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public ResourceSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_resource.sql");
        ClassPathResource navResource = new ClassPathResource("db/co_nav.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_resource.sql，跳过资源表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            if (navResource.exists()) {
                populator.addScript(navResource);
            }
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("资源表 co_resource* / co_content_resource / co_nav_* 已就绪");
        } catch (Exception e) {
            log.error("初始化资源表失败", e);
        }
    }
}
