package org.jeecg.modules.video.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * 自动注册「内容商业化 → 视频内容 / 导航分类 / 导航站点」后台菜单。
 */
@Slf4j
@Component
@Order(50)
public class VideoAdminMenuInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public VideoAdminMenuInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_video_nav_menu.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_video_nav_menu.sql，跳过后台菜单初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("视频/导航后台菜单已注册");
        } catch (Exception e) {
            log.error("注册视频/导航后台菜单失败", e);
        }
    }
}
