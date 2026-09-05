//package org.jeecg.modules.pay.config;
//
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.boot.ApplicationArguments;
//import org.springframework.boot.ApplicationRunner;
//import org.springframework.core.annotation.Order;
//import org.springframework.core.io.ClassPathResource;
//import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
//import org.springframework.stereotype.Component;
//
//import javax.sql.DataSource;
//
//@Slf4j
//@Component
//@Order(41)
//public class CoPaySchemaInitializer implements ApplicationRunner {
//
//    private final DataSource dataSource;
//
//    public CoPaySchemaInitializer(DataSource dataSource) {
//        this.dataSource = dataSource;
//    }
//
//    @Override
//    public void run(ApplicationArguments args) {
//        ClassPathResource resource = new ClassPathResource("db/co_pay.sql");
//        if (!resource.exists()) {
//            log.warn("未找到 db/co_pay.sql，跳过支付表初始化");
//            return;
//        }
//        try {
//            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
//            populator.addScript(resource);
//            populator.setSeparator(";");
//            populator.setContinueOnError(true);
//            populator.execute(dataSource);
//            log.info("支付表 co_pay_order 已就绪");
//        } catch (Exception e) {
//            log.error("初始化支付表失败", e);
//        }
//    }
//}
