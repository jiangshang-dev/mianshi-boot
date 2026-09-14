package org.jeecg.modules.pay.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "alipay")
public class AlipayProperties {

    /** 是否启用支付宝扫码支付 */
    private boolean enabled = false;

    private String appId = "";

    /**
     * 应用私钥（PKCS8，可无头尾）。优先于 private-key-path。
     * 生产请用环境变量 ALIPAY_PRIVATE_KEY，勿把明文提交仓库。
     */
    private String privateKey = "";

    /** 应用私钥文件：绝对路径 / file: / classpath: */
    private String privateKeyPath = "";

    /**
     * 支付宝公钥（RSA2）。优先于 alipay-public-key-path。
     */
    private String alipayPublicKey = "";

    /** 支付宝公钥文件路径 */
    private String alipayPublicKeyPath = "";

    private String gateway = "https://openapi.alipay.com/gateway.do";

    /** 异步通知地址，需公网可访问 */
    private String notifyUrl = "";

    /** 支付完成同步回跳（可选） */
    private String returnUrl = "";

    private String charset = "UTF-8";

    private String signType = "RSA2";

    private String format = "json";
}
