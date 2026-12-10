package org.jeecg.modules.pay.service;

import com.alipay.api.response.AlipayTradeQueryResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.pay.alipay.AlipayTradeClient;
import org.jeecg.modules.pay.api.AlipayQrResult;
import org.jeecg.modules.pay.api.AppPayPrepare;
import org.jeecg.modules.pay.api.IapNotifyEvent;
import org.jeecg.modules.pay.api.IapPaidCommand;
import org.jeecg.modules.pay.api.IapPaidOrder;
import org.jeecg.modules.pay.api.IapPayFacade;
import org.jeecg.modules.pay.api.IapPurchaseSnapshot;
import org.jeecg.modules.pay.api.PayChannels;
import org.jeecg.modules.pay.channel.MemberPayChannel;
import org.jeecg.modules.pay.entity.CoPayOrder;
import org.jeecg.modules.pay.iap.HuaweiIapClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class IapPayFacadeImpl implements IapPayFacade {

    private static final List<String> PAID_CHANNELS = List.of(
            PayChannels.ALIPAY, PayChannels.WECHAT, PayChannels.HUAWEI, "huawei_iap", "iap", "apple_pay");

    private final HuaweiIapClient iapClient;
    private final CoPayOrderService orderService;
    private final AlipayTradeClient alipayTradeClient;
    private final List<MemberPayChannel> payChannels;
    private final ObjectMapper objectMapper = new ObjectMapper();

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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IapPaidOrder createPcPendingOrder(Long userId, String planId, String planCode, Integer amountFen, String channel) {
        if (userId == null || StringUtils.isAnyBlank(planId, planCode, channel)) {
            throw new JeecgBootException("PC 支付参数不完整");
        }
        String normalized = channel.trim().toLowerCase();
        if (!"alipay".equals(normalized) && !"apple_pay".equals(normalized)) {
            throw new JeecgBootException("不支持的支付渠道: " + channel);
        }
        Date now = new Date();
        CoPayOrder order = new CoPayOrder();
        order.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        order.setOrderNo("PC" + IdGeneratorUtil.getSnowflakeNextIdStr());
        order.setUserId(userId);
        order.setPlanId(planId);
        order.setPlanCode(planCode);
        order.setAmountFen(amountFen == null ? 0 : amountFen);
        order.setChannel(normalized);
        order.setStatus("pending");
        order.setPurchaseToken("pc_" + order.getId());
        orderService.save(order);
        log.info("PC 待支付单已创建 orderNo={} channel={} userId={}", order.getOrderNo(), normalized, userId);
        return toPaid(order);
    }

    @Override
    public IapPaidOrder findOrder(String orderId) {
        if (StringUtils.isBlank(orderId)) {
            return null;
        }
        CoPayOrder order = orderService.getById(orderId);
        return order == null ? null : toPaid(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IapPaidOrder confirmPcPaid(String orderId, Long userId, String paymentProof) {
        CoPayOrder order = orderService.getById(orderId);
        if (order == null) {
            throw new JeecgBootException("支付订单不存在");
        }
        if (userId == null || !userId.equals(order.getUserId())) {
            throw new JeecgBootException("无权操作该订单");
        }
        if ("paid".equals(order.getStatus())) {
            return toPaid(order);
        }
        if (!"pending".equals(order.getStatus())) {
            throw new JeecgBootException("订单状态不可支付: " + order.getStatus());
        }
        // 支付宝必须由异步通知 / 查单确认，禁止客户端伪造支付凭证
        if ("alipay".equals(order.getChannel())) {
            throw new JeecgBootException("请使用支付宝扫码支付，完成后自动开通");
        }
        Date now = new Date();
        order.setStatus("paid");
        order.setPaidTime(now);
        order.setUpdateTime(now);
        order.setRawPayload(StringUtils.abbreviate(StringUtils.defaultString(paymentProof), 4000));
        order.setFailReason(null);
        orderService.updateById(order);
        log.info("PC 支付确认成功 orderNo={} channel={}", order.getOrderNo(), order.getChannel());
        return toPaid(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AlipayQrResult createAlipayQr(String orderId, String subject, String notifyUrl) {
        CoPayOrder order = orderService.getById(orderId);
        if (order == null) {
            throw new JeecgBootException("支付订单不存在");
        }
        if (!"alipay".equals(order.getChannel())) {
            throw new JeecgBootException("非支付宝订单");
        }
        if ("paid".equals(order.getStatus())) {
            AlipayQrResult done = new AlipayQrResult();
            done.setOrderId(order.getId());
            done.setOrderNo(order.getOrderNo());
            done.setStatus("paid");
            done.setQrCode(readQrCode(order.getRawPayload()));
            return done;
        }
        if (!"pending".equals(order.getStatus())) {
            throw new JeecgBootException("订单状态不可支付: " + order.getStatus());
        }
        String existingQr = readQrCode(order.getRawPayload());
        if (StringUtils.isNotBlank(existingQr)) {
            AlipayQrResult cached = new AlipayQrResult();
            cached.setOrderId(order.getId());
            cached.setOrderNo(order.getOrderNo());
            cached.setStatus(order.getStatus());
            cached.setQrCode(existingQr);
            return cached;
        }
        String qr = alipayTradeClient.precreate(
                order.getOrderNo(),
                subject,
                order.getAmountFen() == null ? 0 : order.getAmountFen(),
                order.getPlanCode(),
                notifyUrl);
        order.setRawPayload(writeQrPayload(qr));
        order.setUpdateTime(new Date());
        orderService.updateById(order);
        AlipayQrResult result = new AlipayQrResult();
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        result.setStatus(order.getStatus());
        result.setQrCode(qr);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IapPaidOrder handleAlipayNotify(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return null;
        }
        if (!alipayTradeClient.verifyNotify(params)) {
            throw new JeecgBootException("支付宝通知验签失败");
        }
        String tradeStatus = params.get("trade_status");
        String outTradeNo = params.get("out_trade_no");
        String tradeNo = params.get("trade_no");
        if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
            log.info("支付宝通知忽略 status={} outTradeNo={}", tradeStatus, outTradeNo);
            return null;
        }
        return markAlipayPaid(outTradeNo, tradeNo, params.toString());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public IapPaidOrder syncAlipayTrade(String orderId) {
        CoPayOrder order = orderService.getById(orderId);
        if (order == null) {
            throw new JeecgBootException("支付订单不存在");
        }
        if ("paid".equals(order.getStatus())) {
            return toPaid(order);
        }
        if (!"alipay".equals(order.getChannel()) || !"pending".equals(order.getStatus())) {
            return toPaid(order);
        }
        AlipayTradeQueryResponse resp = alipayTradeClient.query(order.getOrderNo());
        String status = resp.getTradeStatus();
        if (!"TRADE_SUCCESS".equals(status) && !"TRADE_FINISHED".equals(status)) {
            log.info("支付宝查单未支付 orderNo={} tradeStatus={} subCode={}",
                    order.getOrderNo(), status, resp.getSubCode());
            return toPaid(order);
        }
        return markAlipayPaid(order.getOrderNo(), resp.getTradeNo(),
                StringUtils.defaultString(resp.getBody()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppPayPrepare prepareAppPay(Long userId, String planId, String planCode, Integer amountFen,
                                       String channel, String subject) {
        if (userId == null || StringUtils.isAnyBlank(planId, planCode)) {
            throw new JeecgBootException("支付参数不完整");
        }
        String normalized = StringUtils.defaultIfBlank(channel, PayChannels.ALIPAY).trim().toLowerCase();
        MemberPayChannel payChannel = payChannels.stream()
                .filter(item -> normalized.equals(item.code()))
                .findFirst()
                .orElseThrow(() -> new JeecgBootException("不支持的支付渠道: " + channel));
        Date now = new Date();
        CoPayOrder order = new CoPayOrder();
        order.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        order.setOrderNo("APP" + IdGeneratorUtil.getSnowflakeNextIdStr());
        order.setUserId(userId);
        order.setPlanId(planId);
        order.setPlanCode(planCode);
        order.setAmountFen(amountFen == null ? 0 : amountFen);
        order.setChannel(normalized);
        order.setStatus("pending");
        order.setPurchaseToken("app_" + order.getId());
        orderService.save(order);
        String clientPayload = payChannel.start(order, subject);
        if (StringUtils.isNotBlank(clientPayload)) {
            order.setRawPayload(writeClientPayload(clientPayload));
            order.setUpdateTime(new Date());
            orderService.updateById(order);
        }
        AppPayPrepare prepare = new AppPayPrepare();
        prepare.setOrderId(order.getId());
        prepare.setOrderNo(order.getOrderNo());
        prepare.setChannel(normalized);
        prepare.setStatus(order.getStatus());
        prepare.setOrderStr(clientPayload);
        log.info("App 待支付单已创建 orderNo={} channel={} userId={}", order.getOrderNo(), normalized, userId);
        return prepare;
    }

    @Override
    public boolean hasPaidMembership(Long userId) {
        if (userId == null) {
            return false;
        }
        Long count = orderService.lambdaQuery()
                .eq(CoPayOrder::getUserId, userId)
                .eq(CoPayOrder::getStatus, "paid")
                .in(CoPayOrder::getChannel, PAID_CHANNELS)
                // 空间会员等独立业务不计入平台会员的「付费开通」标记
                .ne(CoPayOrder::getPlanCode, "space_member")
                .count();
        return count != null && count > 0;
    }

    private IapPaidOrder markAlipayPaid(String outTradeNo, String tradeNo, String raw) {
        if (StringUtils.isBlank(outTradeNo)) {
            throw new JeecgBootException("缺少商户订单号");
        }
        CoPayOrder order = orderService.lambdaQuery().eq(CoPayOrder::getOrderNo, outTradeNo).one();
        if (order == null) {
            throw new JeecgBootException("支付订单不存在: " + outTradeNo);
        }
        if ("paid".equals(order.getStatus())) {
            return toPaid(order);
        }
        Date now = new Date();
        order.setStatus("paid");
        order.setPaidTime(now);
        order.setUpdateTime(now);
        order.setIapOrderId(StringUtils.defaultString(tradeNo));
        String qr = readQrCode(order.getRawPayload());
        order.setRawPayload(StringUtils.abbreviate(
                (StringUtils.isNotBlank(qr) ? writeQrPayload(qr) + "\n" : "") + StringUtils.defaultString(raw),
                4000));
        order.setFailReason(null);
        orderService.updateById(order);
        log.info("支付宝支付成功 orderNo={} tradeNo={}", order.getOrderNo(), tradeNo);
        return toPaid(order);
    }

    private String writeClientPayload(String orderStr) {
        try {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("orderStr", orderStr);
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            return "";
        }
    }

    private String writeQrPayload(String qrCode) {
        try {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("qrCode", qrCode);
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            return "{\"qrCode\":\"" + StringUtils.defaultString(qrCode) + "\"}";
        }
    }

    private String readQrCode(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(raw);
            String qr = node.path("qrCode").asText(null);
            if (StringUtils.isNotBlank(qr)) {
                return qr;
            }
        } catch (Exception ignored) {
            /* not json */
        }
        return null;
    }

    private IapPaidOrder toPaid(CoPayOrder order) {
        IapPaidOrder vo = new IapPaidOrder();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setPlanId(order.getPlanId());
        vo.setPlanCode(order.getPlanCode());
        vo.setAmountFen(order.getAmountFen());
        vo.setChannel(order.getChannel());
        vo.setStatus(order.getStatus());
        vo.setProductId(order.getIapProductId());
        vo.setIapOrderId(order.getIapOrderId());
        vo.setQrCode(readQrCode(order.getRawPayload()));
        return vo;
    }

    private static String firstNonBlank(String a, String b) {
        return StringUtils.isNotBlank(a) ? a : StringUtils.defaultString(b);
    }
}
