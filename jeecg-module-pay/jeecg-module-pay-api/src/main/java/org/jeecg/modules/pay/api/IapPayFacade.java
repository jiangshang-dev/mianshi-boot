package org.jeecg.modules.pay.api;

/**
 * 华为 IAP 验单 / 落支付单 / 退款通知。
 * 会员通过 pay-api 调用本门面，不直接碰 IAP 客户端与支付表。
 */
public interface IapPayFacade {

    /**
     * 解析凭证并查华为。已支付订单会带上 existing* 字段。
     */
    IapPurchaseSnapshot verifyPurchase(String jwsPurchaseOrder, String purchaseData, String productIdHint);

    /**
     * 写入或更新已支付的 IAP 订单。
     */
    IapPaidOrder savePaid(IapPaidCommand command);

    /**
     * 向华为确认发货。失败只打日志，不抛错。
     */
    void confirmShipped(String purchaseOrderId, String purchaseToken);

    IapNotifyEvent parseNotification(String jwsNotification);

    /**
     * 按 purchaseToken 把支付单标为已退款。找不到则返回 null。
     */
    IapPaidOrder markRefunded(String purchaseToken);
}
