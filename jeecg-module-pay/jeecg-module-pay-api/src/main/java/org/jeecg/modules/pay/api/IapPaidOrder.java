package org.jeecg.modules.pay.api;

import lombok.Data;

@Data
public class IapPaidOrder {
    private String id;
    private String orderNo;
    private Long userId;
    private String planId;
    private String planCode;
    private Integer amountFen;
    private String channel;
    private String status;
    private String productId;
    /** 支付宝扫码内容（pending 时有值） */
    private String qrCode;
    /** 支付宝交易号等外部单号 */
    private String iapOrderId;
}
