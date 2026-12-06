package org.jeecg.modules.collection.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 合集建表：co_collection / co_collection_item。
 */
@Slf4j
@Component
@Order(44)
public class CollectionSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public CollectionSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_collection.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_collection.sql，跳过合集表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("合集表 co_collection / co_collection_item 已就绪");
        } catch (Exception e) {
            log.error("初始化合集表失败", e);
        }
    }
}
