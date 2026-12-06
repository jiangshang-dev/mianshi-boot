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
 * 自动创建视频点赞/点踩与多级评论相关表结构。
 */
@Slf4j
@Component
@Order(51)
public class VideoSocialSchemaInitializer implements ApplicationRunner {

    private final DataSource dataSource;

    public VideoSocialSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ClassPathResource resource = new ClassPathResource("db/co_video_social.sql");
        if (!resource.exists()) {
            log.warn("未找到 db/co_video_social.sql，跳过视频点赞评论表初始化");
            return;
        }
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(resource);
            populator.setSeparator(";");
            populator.setContinueOnError(true);
            populator.execute(dataSource);
            log.info("视频点赞/点踩与评论表已就绪");
        } catch (Exception e) {
            log.error("初始化视频点赞/评论表失败", e);
        }
    }
}
