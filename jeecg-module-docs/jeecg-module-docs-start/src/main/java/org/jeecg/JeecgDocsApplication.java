package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.util.oConvertUtils;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;

import java.net.InetAddress;

/**
 * 云文档核心服务启动类（本地/单体）。
 * Mongo 用于文档正文，请勿排除 MongoAutoConfiguration。
 */
@Slf4j
@EnableAsync
@EnableFeignClients(basePackages = "org.jeecg")
@MapperScan("org.jeecg.modules.docs.mapper")
@EnableMongoRepositories(basePackages = "org.jeecg.modules.docs.mongo")
@SpringBootApplication
public class JeecgDocsApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(JeecgDocsApplication.class);
    }

    public static void main(String[] args) throws Exception {
        SpringApplication app = new SpringApplication(JeecgDocsApplication.class);
        ConfigurableApplicationContext application = app.run(args);
        Environment env = application.getEnvironment();
        String ip = InetAddress.getLocalHost().getHostAddress();
        String port = env.getProperty("server.port");
        String path = oConvertUtils.getString(env.getProperty("server.servlet.context-path"));
        log.info("\n----------------------------------------------------------\n\t"
                + "Jeecg Docs is running! \n\t"
                + "Local: \thttp://localhost:" + port + path + "/doc.html\n\t"
                + "External: \thttp://" + ip + ":" + port + path + "/doc.html\n"
                + "----------------------------------------------------------");
    }
}
