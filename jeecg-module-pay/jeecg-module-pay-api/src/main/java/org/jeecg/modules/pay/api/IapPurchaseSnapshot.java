package org.jeecg.modules.pay.api;

import lombok.Data;

@Data
public class IapPurchaseSnapshot {
    private String purchaseOrderId;
    private String purchaseToken;
    private String productId;
    private String jws;
    private boolean alreadyPaid;
    private Long existingUserId;
    private String existingOrderId;
}
