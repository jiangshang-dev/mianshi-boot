//package org.jeecg.modules.mianshi.config;
//
//import org.apache.commons.lang3.StringUtils;
//import org.springframework.beans.factory.InitializingBean;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Component;
//
///** 采集流水线复用已有面试 AI 的兼容接口配置。 */
//@Component
//public class CoCollectLlmBridge implements InitializingBean {
//
//    private final CoCollectProperties properties;
//
//    @Value("${agentscope.demo.llm.api-key:}")
//    private String agentApiKey;
//
//    @Value("${agentscope.demo.llm.base-url:}")
//    private String agentBaseUrl;
//
//    @Value("${agentscope.demo.llm.model-name:}")
//    private String agentModel;
//
//    public CoCollectLlmBridge(CoCollectProperties properties) {
//        this.properties = properties;
//    }
//
//    @Override
//    public void afterPropertiesSet() {
//        if (StringUtils.isBlank(properties.getLlmApiKey())) {
//            properties.setLlmApiKey(agentApiKey);
//        }
//        if (StringUtils.isNotBlank(agentBaseUrl)) {
//            properties.setLlmBaseUrl(agentBaseUrl);
//        }
//        if (StringUtils.isBlank(properties.getStrongModel())) {
//            properties.setStrongModel(agentModel);
//        }
//    }
//}
