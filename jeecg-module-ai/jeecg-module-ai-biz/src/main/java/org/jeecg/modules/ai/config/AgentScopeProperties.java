package org.jeecg.modules.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 对齐 ruankao-back：LLM + Prompt 路径 + Redis 会话前缀。
 */
@Data
@ConfigurationProperties(prefix = "agentscope.demo")
public class AgentScopeProperties {

    private Llm llm = new Llm();
    private String agentName = "mianshi-question-assistant";
    /** 系统提示词，必须用 classpath:，打进 JAR 后换机器仍可用 */
    private String sysPrompt = "classpath:prompts/mianshi-question-assistant.txt";
    /** 模拟面试官，与题目讲解提示词隔离 */
    private String interviewAgentName = "mianshi-interview-interviewer";
    private String interviewSysPrompt = "classpath:prompts/mianshi-interview-interviewer.txt";
    /** 管理端题库答案润色，与面试/讲解提示词隔离 */
    private String polishAgentName = "mianshi-answer-polish";
    private String polishSysPrompt = "classpath:prompts/mianshi-answer-polish.txt";
    /** AI 辅助面试：只根据面试官原话写候选人答法，与模拟面试官提示词隔离 */
    private String listenAgentName = "mianshi-listen-candidate";
    private String listenSysPrompt = "classpath:prompts/mianshi-listen-candidate.txt";
    private int timeoutSeconds = 180;
    private Redis redis = new Redis();

    @Data
    public static class Llm {
        private String baseUrl = "https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1";
        private String modelName = "qwen3.8-max";
        private String apiKey = "";
        private boolean stream = true;
        private double temperature = 0.7;
        private int maxTokens = 2048;
    }

    @Data
    public static class Redis {
        private String keyPrefix = "jeecg-ai:session:";
    }

    public boolean isApiKeyConfigured() {
        String key = llm.getApiKey();
        return key != null && !key.isBlank() && !"EMPTY".equalsIgnoreCase(key);
    }
}
