package org.jeecg.modules.docs.config;

import org.jeecg.common.api.vo.Result;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.docs.api.IDocsUserFeignClient;
import org.jeecg.modules.docs.api.IDocsUserResolver;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * C 端用户解析：Feign 调 jeecg-user。
 */
@Configuration
public class DocsUserAuthConfiguration {

    @Bean
    @ConditionalOnMissingBean(IDocsUserResolver.class)
    public IDocsUserResolver docsUserResolver(IDocsUserFeignClient userFeignClient) {
        return authorization -> {
            if (oConvertUtils.isEmpty(authorization)) {
                throw new JeecgBootException("请先登录");
            }
            Result<Map<String, Object>> result = userFeignClient.getUserInfo(authorization);
            if (result == null || !result.isSuccess() || result.getResult() == null) {
                throw new JeecgBootException(result != null ? result.getMessage() : "获取用户信息失败");
            }
            Object id = result.getResult().get("id");
            if (id == null) {
                throw new JeecgBootException("用户不存在");
            }
            return String.valueOf(id);
        };
    }
}
