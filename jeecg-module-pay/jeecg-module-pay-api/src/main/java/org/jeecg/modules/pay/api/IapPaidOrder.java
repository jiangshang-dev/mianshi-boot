package org.jeecg.modules.pay.api;

import lombok.Data;

@Data
public class IapPaidOrder {
    private String id;
    private String orderNo;
    private Long userId;
    private String planCode;
    private String status;
    private String productId;
}
