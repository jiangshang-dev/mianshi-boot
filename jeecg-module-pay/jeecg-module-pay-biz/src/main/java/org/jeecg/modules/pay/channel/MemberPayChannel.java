package org.jeecg.modules.pay.channel;

import org.jeecg.modules.pay.entity.CoPayOrder;

/**
 * 会员 App 支付渠道。新增微信或华为时实现本接口并注册为 Spring Bean。
 */
public interface MemberPayChannel {

    String code();

    /**
     * 生成客户端拉起支付的参数。支付宝返回 orderStr。
     */
    String start(CoPayOrder order, String subject);
}
