package org.jeecg.modules.member.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Slf4j
@Component
@Order(40)
public class CoMemberSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public CoMemberSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_member.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_member.sql，跳过会员表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("会员表 co_member_* / AI 额度 已就绪");
        } catch (Exception e) {
            log.error("初始化会员表失败", e);
        }
    }
}
