package org.jeecg.modules.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "offer.aliyun-green")
public class AliyunGreenProperties {

    /** 是否启用阿里云内容安全 */
    private boolean enabled = false;

    private String accessKeyId;

    private String accessKeySecret;

    /** 例如 green-cip.cn-shanghai.aliyuncs.com */
    private String endpoint = "green-cip.cn-shanghai.aliyuncs.com";

    /** 违规提问达到该次数后关闭账号 AI 功能 */
    private int maxViolateCount = 3;
}
