package org.jeecg.modules.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "App 会员下单")
public class AppMemberOrderCreateDTO {
    @Schema(description = "套餐 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String planId;

    @Schema(description = "支付渠道：alipay，预留 wechat / huawei")
    private String channel;
}
