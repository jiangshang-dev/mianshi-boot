package org.jeecg.modules.pay.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "huawei.iap")
public class HuaweiIapProperties {

    /**
     * AGC 应用内购买服务 → 服务端密钥管理 Issuer ID
     */
    private String issuerId = "";

    /**
     * 密钥 Key ID，对应下载的 IAPKey_{keyId}.p8
     */
    private String keyId = "";

    /**
     * 应用 App ID（与 module.json5 client_id 一致）
     */
    private String appId = "";

    /**
     * PKCS#8 私钥。支持 classpath:文件名（打进 JAR）或本机绝对路径 / file: 协议
     */
    private String privateKeyPath = "";

    private String rootUrl = "https://iap.cloud.huawei.com";
}
