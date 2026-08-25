package org.jeecg.modules.ai.config;

import io.agentscope.core.state.AgentStateStore;
import io.agentscope.extensions.redis.state.RedisAgentStateStore;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.data.redis.RedisProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * AgentScope 2 配置：只装配 Redis AgentStateStore。
 * HarnessAgent 按请求创建，会话靠 (userId, sessionId) 从本 Store 恢复。
 * key：{prefix}{userId}/{sessionId}:agent_state
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(AgentScopeProperties.class)
public class AgentScopeConfig {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean(name = "agentScopeRedisClient")
    public RedisClient agentScopeRedisClient(RedisProperties redis) {
        RedisURI.Builder uri = RedisURI.builder()
                .withHost(StringUtils.hasText(redis.getHost()) ? redis.getHost() : "127.0.0.1")
                .withPort(redis.getPort() == 0 ? 6379 : redis.getPort())
                .withDatabase(redis.getDatabase());
        if (StringUtils.hasText(redis.getPassword())) {
            uri.withPassword(redis.getPassword().toCharArray());
        }
        log.info("AgentScope RedisAgentStateStore 连接 {}:{}", redis.getHost(), redis.getPort());
        return RedisClient.create(uri.build());
    }

    @Bean
    public AgentStateStore agentStateStore(RedisClient agentScopeRedisClient, AgentScopeProperties properties) {
        return RedisAgentStateStore.builder()
                .lettuceClient(agentScopeRedisClient)
                .keyPrefix(properties.getRedis().getKeyPrefix())
                .build();
    }
}
