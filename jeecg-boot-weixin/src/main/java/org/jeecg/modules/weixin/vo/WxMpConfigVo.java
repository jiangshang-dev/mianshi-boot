package org.jeecg.modules.weixin.vo;

import lombok.Data;

@Data
public class WxMpConfigVo {
    /** 当前生效的 AppID（租户优先，否则默认） */
    private String appId;
    /** 当前生效的 AppSecret，明文回显 */
    private String appSecret;
    /** 租户是否单独保存了密钥 */
    private Boolean secretSet;
    /** tenant=本租户配置，default=配置文件默认值 */
    private String source;
    private String defaultAppId;
}
