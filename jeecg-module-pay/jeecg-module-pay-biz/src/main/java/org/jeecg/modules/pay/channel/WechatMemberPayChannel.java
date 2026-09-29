package org.jeecg.modules.pay.channel;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.pay.api.PayChannels;
import org.jeecg.modules.pay.entity.CoPayOrder;
import org.springframework.stereotype.Component;

/** 预留微信支付。接入时在这里换成真预下单，会员入口不用改。 */
@Component
public class WechatMemberPayChannel implements MemberPayChannel {

    @Override
    public String code() {
        return PayChannels.WECHAT;
    }

    @Override
    public String start(CoPayOrder order, String subject) {
        throw new JeecgBootException("微信支付尚未开通");
    }
}
