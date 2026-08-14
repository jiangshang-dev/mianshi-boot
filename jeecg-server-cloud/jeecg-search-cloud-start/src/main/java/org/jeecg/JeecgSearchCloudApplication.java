package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@Slf4j
@EnableFeignClients(basePackages = "org.jeecg")
@SpringBootApplication
public class JeecgSearchCloudApplication {
    public static void main(String[] args) {
        SpringApplication.run(JeecgSearchCloudApplication.class, args);
        log.info("jeecg-search cloud started");
    }
}
