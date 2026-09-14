package org.jeecg.modules.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "PC 会员下单")
public class PcMemberOrderCreateDTO {
    @Schema(description = "套餐 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String planId;

    @Schema(description = "支付渠道：alipay / apple_pay", requiredMode = Schema.RequiredMode.REQUIRED)
    private String channel;
}
