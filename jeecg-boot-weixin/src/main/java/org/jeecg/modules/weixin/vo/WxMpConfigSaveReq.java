package org.jeecg.modules.weixin.vo;

import lombok.Data;

@Data
public class WxMpConfigSaveReq {
    private String appId;
    /** 留空表示不修改已保存的密钥 */
    private String appSecret;
    /** 为 true 时清掉租户密钥，回落到配置文件 */
    private Boolean clearSecret;
}
