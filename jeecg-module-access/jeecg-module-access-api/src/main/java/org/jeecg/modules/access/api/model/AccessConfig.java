package org.jeecg.modules.access.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 内容权限配置：accessType 决定谁能看，protectScope 决定保护哪部分。
 */
@Data
public class AccessConfig implements Serializable {
    /** FREE/LOGIN_REQUIRED/PLATFORM_VIP/SPACE_VIP/ANY_VIP/BOTH_VIP/PAID */
    private String accessType;
    /** FULL/PARTIAL/RESOURCE */
    private String protectScope;
    /** 是否允许单独购买（与会员条件是 OR） */
    private Boolean singleBuyEnabled;
    private Integer singleBuyPriceFen;
    /** 公开部分正文，PARTIAL 时必填 */
    private String publicContent;
    /** 付费正文，仅授权后返回 */
    private String paidContent;
}
