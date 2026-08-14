package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.util.oConvertUtils;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import java.net.InetAddress;

@Slf4j
@MapperScan("org.jeecg.modules.bitable.mapper")
@EnableMongoRepositories("org.jeecg.modules.bitable.mongo")
@SpringBootApplication
public class JeecgBitableApplication {
    public static void main(String[] args) throws Exception {
        var ctx = SpringApplication.run(JeecgBitableApplication.class, args);
        var env = ctx.getEnvironment();
        String port = env.getProperty("server.port");
        String path = oConvertUtils.getString(env.getProperty("server.servlet.context-path"));
        log.info("Bitable running http://localhost:{}{}/doc.html", port, path);
        InetAddress.getLocalHost();
    }
}
