package org.jeecg.modules.pay.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.pay.api.IapNotifyEvent;
import org.jeecg.modules.pay.api.IapPaidCommand;
import org.jeecg.modules.pay.api.IapPaidOrder;
import org.jeecg.modules.pay.api.IapPayFacade;
import org.jeecg.modules.pay.api.IapPurchaseSnapshot;
import org.jeecg.modules.pay.entity.CoPayOrder;
import org.jeecg.modules.pay.iap.HuaweiIapClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Slf4j
@Service
@RequiredArgsConstructor
public class IapPayFacadeImpl implements IapPayFacade {

    private final HuaweiIapClient iapClient;
    private final CoPayOrderService orderService;

    @Override
    public IapPurchaseSnapshot verifyPurchase(String jwsPurchaseOrder, String purchaseData, String productIdHint) {
        String jws = firstNonBlank(jwsPurchaseOrder, iapClient.extractJwsPurchaseOrder(purchaseData));
        if (StringUtils.isBlank(jws)) {
            throw new JeecgBootException("缺少 jwsPurchaseOrder");
        }
        JsonNode localPayload = iapClient.decodeJwsPayload(jws);
        String purchaseOrderId = HuaweiIapClient.text(localPayload, "purchaseOrderId");
        String purchaseToken = HuaweiIapClient.text(localPayload, "purchaseToken");
        String productId = firstNonBlank(HuaweiIapClient.text(localPayload, "productId"), productIdHint);
        if (StringUtils.isAnyBlank(purchaseOrderId, purchaseToken, productId)) {
            throw new JeecgBootException("购买凭证缺少订单号或商品 ID");
        }

        IapPurchaseSnapshot snap = new IapPurchaseSnapshot();
        snap.setPurchaseOrderId(purchaseOrderId);
        snap.setPurchaseToken(purchaseToken);
        snap.setProductId(productId);
        snap.setJws(jws);

        CoPayOrder existing = orderService.lambdaQuery()
                .eq(CoPayOrder::getPurchaseToken, purchaseToken)
                .one();
        if (existing != null && "paid".equals(existing.getStatus())) {
            snap.setAlreadyPaid(true);
            snap.setExistingUserId(existing.getUserId());
            snap.setExistingOrderId(existing.getId());
            return snap;
        }

        JsonNode remote = iapClient.queryOrder(purchaseOrderId, purchaseToken);
        String code = remote.path("responseCode").asText("");
        if (StringUtils.isNotBlank(code) && !"0".equals(code)) {
            throw new JeecgBootException("华为验单失败: " + remote.path("responseMessage").asText(code));
        }
        String remoteJws = HuaweiIapClient.text(remote, "jwsPurchaseOrder");
        JsonNode official = StringUtils.isNotBlank(remoteJws) ? iapClient.decodeJwsPayload(remoteJws) : localPayload;
        String officialProduct = firstNonBlank(HuaweiIapClient.text(official, "productId"), productId);
        snap.setProductId(officialProduct);
        if (existing != null) {
            snap.setExistingOrderId(existing.getId());
            snap.setExistingUserId(existing.getUserId());
        }
        return snap;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IapPaidOrder savePaid(IapPaidCommand command) {
        if (command == null || StringUtils.isAnyBlank(command.getPurchaseToken(), command.getPurchaseOrderId())) {
            throw new JeecgBootException("支付凭证不完整");
        }
        CoPayOrder existing = orderService.lambdaQuery()
                .eq(CoPayOrder::getPurchaseToken, command.getPurchaseToken())
                .one();
        Date now = new Date();
        CoPayOrder order = existing != null ? existing : new CoPayOrder();
        if (existing == null) {
            order.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            order.setCreateTime(now);
            order.setOrderNo("IAP" + IdGeneratorUtil.getSnowflakeNextIdStr());
            order.setChannel("huawei_iap");
        }
        order.setUpdateTime(now);
        order.setUserId(command.getUserId());
        order.setPlanId(command.getPlanId());
        order.setPlanCode(command.getPlanCode());
        order.setAmountFen(command.getAmountFen());
        order.setStatus("paid");
        order.setIapProductId(command.getProductId());
        order.setPurchaseToken(command.getPurchaseToken());
        order.setIapOrderId(command.getPurchaseOrderId());
        order.setRawPayload(StringUtils.abbreviate(command.getJws(), 4000));
        order.setPaidTime(now);
        order.setFailReason(null);
        if (existing == null) {
            orderService.save(order);
        } else {
            orderService.updateById(order);
        }
        log.info("IAP 支付单已落库 orderNo={} userId={} product={}", order.getOrderNo(), order.getUserId(),
                order.getIapProductId());
        return toPaid(order);
    }

    @Override
    public void confirmShipped(String purchaseOrderId, String purchaseToken) {
        iapClient.confirmOrder(purchaseOrderId, purchaseToken);
    }

    @Override
    public IapNotifyEvent parseNotification(String jwsNotification) {
        IapNotifyEvent event = new IapNotifyEvent();
        if (StringUtils.isBlank(jwsNotification)) {
            return event;
        }
        JsonNode payload = iapClient.decodeJwsPayload(jwsNotification);
        String type = HuaweiIapClient.text(payload, "notificationType");
        String subtype = HuaweiIapClient.text(payload, "notificationSubtype");
        JsonNode meta = payload.path("notificationMetaData");
        event.setType(type);
        event.setSubtype(subtype);
        event.setPurchaseToken(HuaweiIapClient.text(meta, "purchaseToken"));
        event.setPurchaseOrderId(HuaweiIapClient.text(meta, "purchaseOrderId"));
        event.setRefund("REVOKE".equals(type) || "REFUND_TRANSACTION".equals(subtype));
        log.info("IAP 通知 type={} subtype={} orderId={}", type, subtype, event.getPurchaseOrderId());
        return event;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IapPaidOrder markRefunded(String purchaseToken) {
        if (StringUtils.isBlank(purchaseToken)) {
            return null;
        }
        CoPayOrder order = orderService.lambdaQuery().eq(CoPayOrder::getPurchaseToken, purchaseToken).one();
        if (order == null) {
            return null;
        }
        order.setStatus("refunded");
        order.setUpdateTime(new Date());
        order.setFailReason("refund");
        orderService.updateById(order);
        log.info("IAP 支付单已退款 orderNo={}", order.getOrderNo());
        return toPaid(order);
    }

    private static IapPaidOrder toPaid(CoPayOrder order) {
        IapPaidOrder vo = new IapPaidOrder();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setPlanCode(order.getPlanCode());
        vo.setStatus(order.getStatus());
        vo.setProductId(order.getIapProductId());
        return vo;
    }

    private static String firstNonBlank(String a, String b) {
        return StringUtils.isNotBlank(a) ? a : StringUtils.defaultString(b);
    }
}
