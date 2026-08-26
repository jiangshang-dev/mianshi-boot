package org.jeecg.modules.mianshi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "mianshi.collect")
public class CoCollectProperties {

    /** 对外请求间隔，毫秒 */
    private long intervalMs = 1800;

    private int timeoutMs = 20000;

    private String userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    private String leetcodeOrigin = "https://leetcode.cn";
}
