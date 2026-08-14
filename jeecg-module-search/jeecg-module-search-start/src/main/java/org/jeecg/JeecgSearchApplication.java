package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;

@Slf4j
@SpringBootApplication(exclude = MongoAutoConfiguration.class)
public class JeecgSearchApplication {
    public static void main(String[] args) {
        SpringApplication.run(JeecgSearchApplication.class, args);
        log.info("Search service started");
    }
}
