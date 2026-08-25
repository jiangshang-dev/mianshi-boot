package org.jeecg;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.HashMap;
import java.util.Map;

/**
 * 一次性初始化 C 端 admin 账号。
 * IDEA 运行本类 main，或：
 * mvn -pl jeecg-server-cloud/jeecg-user-cloud-start -am spring-boot:run -Dspring-boot.run.mainClass=org.jeecg.InitFdAdminUserMain
 * <p>
 * 默认账号 admin / 123456，可用参数覆盖：admin 123456 云文档管理员
 */
@Slf4j
public class InitFdAdminUserMain {

    public static void main(String[] args) {
        String username = "admin";
        String password = "123456";
        String nickname = "云文档管理员";

        SpringApplication app = new SpringApplication(JeecgUserCloudApplication.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        Map<String, Object> defaults = new HashMap<>();
        defaults.put("management.health.elasticsearch.enabled", "false");
        defaults.put("spring.cloud.nacos.discovery.register-enabled", "false");
        app.setDefaultProperties(defaults);

        ConfigurableApplicationContext ctx = app.run();
        try {
            IFdUserService userService = ctx.getBean(IFdUserService.class);
            FdUser user = userService.createPasswordUser(username, password, nickname);
            log.info("C端登录账号已就绪: {} / {}  id={}", username, password, user.getId());
        } finally {
            SpringApplication.exit(ctx, () -> 0);
        }
    }
}
