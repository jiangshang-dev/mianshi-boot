package org.jeecg;

import com.xkcoding.justauth.autoconfigure.JustAuthAutoConfiguration;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.util.oConvertUtils;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.net.InetAddress;

/**
 * C端用户微服务启动类（Nacos 注册名：jeecg-user）。
 * 本地单体联调仍可用 jeecg-module-user-start。
 */
@Slf4j
@EnableFeignClients(basePackages = "org.jeecg")
@MapperScan(basePackages = "org.jeecg.modules.user.mapper")
@EnableAutoConfiguration(exclude = {MongoAutoConfiguration.class})
@ImportAutoConfiguration(JustAuthAutoConfiguration.class)
@SpringBootApplication
public class JeecgUserCloudApplication {

    public static void main(String[] args) throws Exception {
        SpringApplication app = new SpringApplication(JeecgUserCloudApplication.class);
        app.setDefaultProperties(java.util.Map.of("management.health.elasticsearch.enabled", "false"));
        ConfigurableApplicationContext ctx = app.run(args);
        Environment env = ctx.getEnvironment();
        String ip = InetAddress.getLocalHost().getHostAddress();
        String port = env.getProperty("server.port");
        String path = oConvertUtils.getString(env.getProperty("server.servlet.context-path"));
        log.info("\n----------------------------------------------------------\n\t"
                + "jeecg-user cloud started!\n\t"
                + "Local: \thttp://localhost:" + port + path + "/doc.html\n\t"
                + "External: \thttp://" + ip + ":" + port + path + "/doc.html\n"
                + "----------------------------------------------------------");
    }
}
