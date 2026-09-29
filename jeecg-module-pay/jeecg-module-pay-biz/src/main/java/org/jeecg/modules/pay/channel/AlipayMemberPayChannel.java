package org.jeecg.modules.pay.channel;

import lombok.RequiredArgsConstructor;
import org.jeecg.modules.pay.alipay.AlipayTradeClient;
import org.jeecg.modules.pay.api.PayChannels;
import org.jeecg.modules.pay.entity.CoPayOrder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AlipayMemberPayChannel implements MemberPayChannel {

    private final AlipayTradeClient alipayTradeClient;

    @Override
    public String code() {
        return PayChannels.ALIPAY;
    }

    @Override
    public String start(CoPayOrder order, String subject) {
        int amount = order.getAmountFen() == null ? 0 : order.getAmountFen();
        return alipayTradeClient.appPay(order.getOrderNo(), subject, amount, order.getPlanCode());
    }
}
