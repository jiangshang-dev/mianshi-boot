package org.jeecg.modules.pay.api;

import lombok.Data;

@Data
public class AlipayQrResult {
    private String orderId;
    private String orderNo;
    /** 支付宝返回的二维码内容，前端渲染扫码 */
    private String qrCode;
    private String status;
}
