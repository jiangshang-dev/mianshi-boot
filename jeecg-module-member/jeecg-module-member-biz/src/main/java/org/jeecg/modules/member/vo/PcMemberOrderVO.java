package org.jeecg.modules.member.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "PC 会员支付单")
public class PcMemberOrderVO {
    private String orderId;
    private String orderNo;
    private String planId;
    private String planCode;
    private String planName;
    private Integer amountFen;
    private String channel;
    private String status;
    /** 支付宝扫码内容 */
    private String qrCode;
    /** 支付页路径或外部收银台地址 */
    private String payUrl;
}
