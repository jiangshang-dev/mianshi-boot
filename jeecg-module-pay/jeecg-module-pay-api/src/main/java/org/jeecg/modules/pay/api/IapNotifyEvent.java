package org.jeecg.modules.pay.api;

import lombok.Data;

@Data
public class IapNotifyEvent {
    private String type;
    private String subtype;
    private String purchaseToken;
    private String purchaseOrderId;
    private boolean refund;
}
