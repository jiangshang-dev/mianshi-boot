package org.jeecg.modules.mianshi.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "mianshi.collect")
public class CoCollectProperties {

    /** 对外网页请求间隔，毫秒 */
    private long intervalMs = 1200;

    private int timeoutMs = 20000;

    private String userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    /** 与面试 AI 共用兼容接口 */
    private String llmBaseUrl = "https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1";

    private String llmApiKey = "";

    /** 小模型：判断这篇网页像不像面试题 */
    private String smallModel = "qwen-turbo";

    /** 出题 / 识图都用这个；token-plan 上没有 qwen-vl-plus */
    private String strongModel = "qwen3.8-max";

    private int llmTimeoutMs = 90000;

    /** 扫描件 PDF 最多识几页；文字 PDF 不会走这一步。达到题目上限会提前停。 */
    private int maxPages = 16;
}
