package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@Slf4j
@EnableFeignClients(basePackages = "org.jeecg")
@SpringBootApplication
public class JeecgConvertCloudApplication {
    public static void main(String[] args) {
        SpringApplication.run(JeecgConvertCloudApplication.class, args);
        log.info("jeecg-convert cloud started");
    }
}
