package org.jeecg.modules.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "商城华为 IAP 验单")
public class MallIapVerifyDTO {
    @Schema(description = "IAP createPurchase 返回的 purchaseData JSON")
    private String purchaseData;
    @Schema(description = "jwsPurchaseOrder")
    private String jwsPurchaseOrder;
    @Schema(description = "AGC 商品 ID")
    private String productId;
    @Schema(description = "来源：iap / restore")
    private String source;
}
