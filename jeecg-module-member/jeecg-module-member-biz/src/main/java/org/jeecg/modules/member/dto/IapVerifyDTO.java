package org.jeecg.modules.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "App 提交华为购买凭证")
public class IapVerifyDTO {
    @Schema(description = "IAP createPurchase 返回的 purchaseData JSON")
    private String purchaseData;
    @Schema(description = "jwsPurchaseOrder，可单独传")
    private String jwsPurchaseOrder;
    @Schema(description = "客户端商品 ID，与 AGC 一致")
    private String productId;
    @Schema(description = "来源：iap / restore")
    private String source;
}
