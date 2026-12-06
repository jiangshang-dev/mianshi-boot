package org.jeecg.modules.access.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 访问判定结果。前端按 reason 渲染不同的解锁入口，不得全部落到“开通平台会员”。
 */
@Data
public class AccessDecision implements Serializable {
    /** 是否可看完整受保护部分 */
    private boolean allowed;
    /** OK/NEED_LOGIN/NEED_PLATFORM_VIP/NEED_SPACE_VIP/NEED_BOTH_VIP/NEED_PURCHASE/CONTENT_OFFLINE */
    private String reason;
    private String accessType;
    private String protectScope;
    /** 允许返回的正文片段 */
    private String previewContent;
    private Boolean singleBuyEnabled;
    private Integer singleBuyPriceFen;
    private Boolean platformMember;
    private Boolean spaceMember;
    private Boolean purchased;

    public static AccessDecision of(boolean allowed, String reason) {
        AccessDecision decision = new AccessDecision();
        decision.setAllowed(allowed);
        decision.setReason(reason);
        return decision;
    }
}
