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

    /**
     * PC 端创建待支付订单（支付宝 / Apple Pay）。
     */
    IapPaidOrder createPcPendingOrder(Long userId, String planId, String planCode, Integer amountFen, String channel);

    /**
     * 查询支付单。
     */
    IapPaidOrder findOrder(String orderId);

    /**
     * PC 端确认支付成功并发货前的状态更新。仅允许订单本人。
     * 支付宝渠道请走异步通知 / 主动查单，勿用客户端伪造凭证。
     */
    IapPaidOrder confirmPcPaid(String orderId, Long userId, String paymentProof);

    /**
     * 对 pending 的支付宝订单调用 alipay.trade.precreate，返回扫码内容。
     * 异步通知走全局默认 notify-url。
     */
    default AlipayQrResult createAlipayQr(String orderId, String subject) {
        return createAlipayQr(orderId, subject, null);
    }

    /**
     * 对 pending 的支付宝订单调用 alipay.trade.precreate，返回扫码内容。
     * notifyUrl 非空时覆盖全局默认异步通知地址，用于不同业务各自发货。
     */
    AlipayQrResult createAlipayQr(String orderId, String subject, String notifyUrl);

    /**
     * 处理支付宝异步通知：验签 → 标 paid。返回刚支付成功的订单；忽略/重复则返回 null 或已支付单。
     */
    IapPaidOrder handleAlipayNotify(java.util.Map<String, String> params);

    /**
     * 主动查询支付宝交易状态；若已支付则落库。用于本地无公网回调时的轮询兜底。
     */
    IapPaidOrder syncAlipayTrade(String orderId);

    /**
     * App 创建待支付单并生成客户端拉起参数。支付宝返回 orderStr；微信、华为走同一入口，未开通时抛错。
     */
    AppPayPrepare prepareAppPay(Long userId, String planId, String planCode, Integer amountFen,
                                String channel, String subject);

    /**
     * 是否有过付费开通（签到、后台赠送不算）。
     */
    boolean hasPaidMembership(Long userId);
}
