package org.jeecg.modules.access.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 内容权限域建表：内容授权与视频表。
 * 扩列与历史数据迁移见 db/mianshi/co_content_access.sql，由运维手动执行。
 */
@Slf4j
@Component
@Order(43)
public class AccessSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public AccessSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_content_access.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_content_access.sql，跳过内容权限表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("内容权限表 co_content_grant / co_video 已就绪");
        } catch (Exception e) {
            log.error("初始化内容权限表失败", e);
        }
    }
}
