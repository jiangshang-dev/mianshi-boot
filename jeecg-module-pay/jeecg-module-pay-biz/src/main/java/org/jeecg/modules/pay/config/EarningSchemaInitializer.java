package org.jeecg.modules.pay.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 创作者钱包、收益流水、提现申请表。
 */
@Slf4j
@Component
@Order(48)
public class EarningSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public EarningSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_wallet.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_wallet.sql，跳过钱包表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("钱包相关表 co_user_wallet / co_wallet_ledger / co_withdraw_apply 已就绪");
        } catch (Exception e) {
            log.error("初始化钱包表失败", e);
        }
    }
}
