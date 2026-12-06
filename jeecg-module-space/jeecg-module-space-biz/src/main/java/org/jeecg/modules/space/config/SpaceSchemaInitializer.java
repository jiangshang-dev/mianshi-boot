package org.jeecg.modules.space.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 空间域建表：co_space / 空间会员套餐与流水 / 关注。
 * 脚本只包含 CREATE TABLE IF NOT EXISTS，可重复执行。
 */
@Slf4j
@Component
@Order(42)
public class SpaceSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public SpaceSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_space.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_space.sql，跳过空间表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("空间表 co_space_* / co_user_follow 已就绪");
        } catch (Exception e) {
            log.error("初始化空间表失败", e);
        }
    }
}
