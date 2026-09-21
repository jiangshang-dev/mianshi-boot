package org.jeecg.modules.weixin.vo;

import lombok.Data;

@Data
public class WxMpConfigVo {
    /** 仅当前租户自己保存的 AppID */
    private String appId;
    /** 仅当前租户自己保存的 AppSecret，明文回显 */
    private String appSecret;
    /** 租户是否单独保存了密钥 */
    private Boolean secretSet;
    /** tenant=本租户已配置，empty=本租户未配置 */
    private String source;
}
