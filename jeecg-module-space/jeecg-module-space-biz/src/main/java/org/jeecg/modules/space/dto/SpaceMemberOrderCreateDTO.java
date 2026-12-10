package org.jeecg.modules.space.dto;

import lombok.Data;

@Data
public class SpaceMemberOrderCreateDTO {
    private Long ownerUserId;
    private String planId;
    /** 支付渠道，默认 alipay */
    private String channel;
}
