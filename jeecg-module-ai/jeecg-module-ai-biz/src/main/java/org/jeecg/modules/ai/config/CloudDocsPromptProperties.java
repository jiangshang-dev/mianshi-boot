package org.jeecg.modules.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 云文档 AI 提示词：正式环境从 Nacos DataId 加载，本地可用内置样本。
 */
@Data
@Component
@ConfigurationProperties(prefix = "cloud-docs.prompt")
public class CloudDocsPromptProperties {
    /** 是否启用从 classpath/docs 样本回退 */
    private boolean useSampleFallback = true;
    private String polish = "";
    private String write = "";
    private String chat = "";
    private String bitable = "";
}
