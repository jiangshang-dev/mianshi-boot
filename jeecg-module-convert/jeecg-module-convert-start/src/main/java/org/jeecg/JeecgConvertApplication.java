package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;

@Slf4j
@EnableAsync
@MapperScan("org.jeecg.modules.convert.mapper")
@SpringBootApplication(exclude = MongoAutoConfiguration.class)
public class JeecgConvertApplication {
    public static void main(String[] args) {
        SpringApplication.run(JeecgConvertApplication.class, args);
        log.info("Convert service started");
    }
}
