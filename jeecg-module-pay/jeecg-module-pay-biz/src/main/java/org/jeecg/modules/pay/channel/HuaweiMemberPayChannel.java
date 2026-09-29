package org.jeecg.modules.pay.channel;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.pay.api.PayChannels;
import org.jeecg.modules.pay.entity.CoPayOrder;
import org.springframework.stereotype.Component;

/** 预留华为支付。现有华为 IAP 验单仍走 IapPayFacade.verifyPurchase。 */
@Component
public class HuaweiMemberPayChannel implements MemberPayChannel {

    @Override
    public String code() {
        return PayChannels.HUAWEI;
    }

    @Override
    public String start(CoPayOrder order, String subject) {
        throw new JeecgBootException("华为支付尚未开通");
    }
}
