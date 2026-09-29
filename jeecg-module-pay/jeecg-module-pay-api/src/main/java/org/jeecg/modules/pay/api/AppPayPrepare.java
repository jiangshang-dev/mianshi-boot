package org.jeecg.modules.pay.api;

import lombok.Data;

/**
 * App 拉起支付所需参数。支付宝用 orderStr；微信、华为以后也走这个对象。
 */
@Data
public class AppPayPrepare {
    private String orderId;
    private String orderNo;
    private String channel;
    private String status;
    /** 支付宝收银台 orderStr。其他渠道暂不使用。 */
    private String orderStr;
}
