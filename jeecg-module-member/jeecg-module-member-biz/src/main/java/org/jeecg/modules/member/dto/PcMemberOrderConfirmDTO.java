package org.jeecg.modules.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "PC 会员支付确认")
public class PcMemberOrderConfirmDTO {
    @Schema(description = "订单 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String orderId;

    @Schema(description = "支付凭证（支付宝回调号 / Apple Pay token）")
    private String paymentProof;
}
