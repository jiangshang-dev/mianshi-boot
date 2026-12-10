package org.jeecg.modules.space.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 空间会员支付单（PC 扫码支付）。
 */
@Data
public class SpaceMemberOrderVo {

    private String orderId;
    private String orderNo;
    private Long ownerUserId;
    private String spaceId;
    private String spaceName;
    private String planId;
    private String planName;
    private Integer amountFen;
    private String channel;
    /** pending / paid 等 */
    private String status;
    private String qrCode;
    /** 待支付时的收银台地址 */
    private String payUrl;
    /** 支付成功后当前用户在该空间的会员到期时间 */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;
}
