package org.jeecg.modules.docs.api;

import org.jeecg.common.api.vo.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

/**
 * 调用 jeecg-user 解析 App Token。
 */
@FeignClient(name = "jeecg-user", url = "${cloud-docs.user-service-url:http://127.0.0.1:8080/jeecg-boot}", contextId = "docsUserFeignClient")
public interface IDocsUserFeignClient {

    @GetMapping("/user/auth/info")
    Result<Map<String, Object>> getUserInfo(@RequestHeader("Authorization") String authorization);
}
