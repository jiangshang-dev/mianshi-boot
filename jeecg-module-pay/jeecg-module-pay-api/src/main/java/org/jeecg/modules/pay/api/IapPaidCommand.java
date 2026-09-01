package org.jeecg.modules.pay.api;

import lombok.Data;

@Data
public class IapPaidCommand {
    private Long userId;
    private String planId;
    private String planCode;
    private Integer amountFen;
    private String productId;
    private String purchaseOrderId;
    private String purchaseToken;
    private String jws;
    private String source;
}
