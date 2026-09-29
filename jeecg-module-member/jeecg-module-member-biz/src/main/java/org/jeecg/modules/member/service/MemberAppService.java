package org.jeecg.modules.member.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.jeecg.modules.member.dto.AppMemberOrderCreateDTO;
import org.jeecg.modules.member.dto.IapVerifyDTO;
import org.jeecg.modules.member.dto.PcMemberOrderConfirmDTO;
import org.jeecg.modules.member.dto.PcMemberOrderCreateDTO;
import org.jeecg.modules.member.entity.CoMemberPlan;
import org.jeecg.modules.member.util.MemberPlanCodes;
import org.jeecg.modules.member.vo.MemberMeVO;
import org.jeecg.modules.member.vo.MemberPlanVO;
import org.jeecg.modules.member.vo.PcMemberOrderVO;
import org.jeecg.modules.pay.api.AppPayPrepare;
import org.jeecg.modules.pay.api.IapNotifyEvent;
import org.jeecg.modules.pay.api.PayChannels;
import org.jeecg.modules.pay.api.IapPaidCommand;
import org.jeecg.modules.pay.api.IapPaidOrder;
import org.jeecg.modules.pay.api.IapPayFacade;
import org.jeecg.modules.pay.api.IapPurchaseSnapshot;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberAppService {

    private final IFdUserService userService;
    private final CoMemberPlanService planService;
    private final MemberEntitlementService entitlementService;
    private final AiQuotaService quotaService;
    private final IapPayFacade iapPayFacade;

    public MemberMeVO me(String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        MemberMeVO vo = new MemberMeVO();
        boolean member = entitlementService.isActiveMember(user);
        vo.setMember(member);
        vo.setPaidMember(iapPayFacade.hasPaidMembership(user.getId()));
        vo.setExpireTime(user.getMemberExpireTime());
        vo.setLifetime(member && MemberPlanCodes.isTrueLifetime(user.getMemberExpireTime()));
        String rawCode = StringUtils.defaultString(user.getMemberPlanCode());
        if (vo.isLifetime()) {
            vo.setPlanCode(MemberPlanCodes.LIFETIME);
        } else if (MemberPlanCodes.LIFETIME.equals(rawCode)
                || MemberPlanCodes.MALL.equals(rawCode)
                || StringUtils.isBlank(rawCode)) {
            // 脏数据或商城开通：用剩余天数映射，避免误标「七天会员」
            int remain = remainingDays(user);
            vo.setPlanCode(remain > 0 ? MemberPlanCodes.forDays(remain) : MemberPlanCodes.MALL);
        } else {
            vo.setPlanCode(rawCode);
        }
        // 月/季/年等 IAP 套餐用表名；短期 dN、week 纠偏走 displayName
        CoMemberPlan current = entitlementService.findPlanByCode(vo.getPlanCode());
        int remain = MemberPlanCodes.remainDays(user.getMemberExpireTime());
        boolean useTableName = current != null
                && StringUtils.isNotBlank(current.getName())
                && !MemberPlanCodes.MALL.equals(vo.getPlanCode())
                && !MemberPlanCodes.isDayCode(vo.getPlanCode())
                && !(MemberPlanCodes.WEEK.equals(vo.getPlanCode()) && remain > 0 && remain < 7);
        if (useTableName) {
            vo.setPlanName(current.getName());
        } else {
            vo.setPlanName(MemberPlanCodes.displayName(vo.getPlanCode(), user.getMemberExpireTime()));
        }
        vo.setQuestionAi(quotaService.snapshot(user, AiQuotaFacade.SCENE_QUESTION_AI));
        vo.setInterviewAi(quotaService.snapshot(user, AiQuotaFacade.SCENE_INTERVIEW_AI));
        vo.setListenAi(quotaService.snapshot(user, AiQuotaFacade.SCENE_LISTEN_AI));
        vo.setPlans(listOnSalePlans());
        vo.setMemberEnabled(quotaService.isMemberGateOn());
        return vo;
    }

    public List<MemberPlanVO> listOnSalePlans() {
        return planService.lambdaQuery()
                .eq(CoMemberPlan::getStatus, 1)
                .orderByAsc(CoMemberPlan::getSortNo)
                .list()
                .stream()
                .map(this::toPlanVo)
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public MemberMeVO verify(String authorization, IapVerifyDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null) {
            throw new JeecgBootException("购买凭证不能为空");
        }
        IapPurchaseSnapshot snap = iapPayFacade.verifyPurchase(
                dto.getJwsPurchaseOrder(), dto.getPurchaseData(), dto.getProductId());
        if (snap.isAlreadyPaid()) {
            if (!user.getId().equals(snap.getExistingUserId())) {
                throw new JeecgBootException("该购买已绑定其他账号");
            }
            log.info("IAP 重复验单，直接返回 userId={} orderId={}", user.getId(), snap.getExistingOrderId());
            return me(authorization);
        }
        CoMemberPlan plan = entitlementService.findPlanByProductId(snap.getProductId());
        if (plan == null) {
            throw new JeecgBootException("未找到商品对应的会员套餐: " + snap.getProductId());
        }
        IapPaidCommand cmd = new IapPaidCommand();
        cmd.setUserId(user.getId());
        cmd.setPlanId(plan.getId());
        cmd.setPlanCode(plan.getCode());
        cmd.setAmountFen(plan.getPriceFen());
        cmd.setProductId(snap.getProductId());
        cmd.setPurchaseOrderId(snap.getPurchaseOrderId());
        cmd.setPurchaseToken(snap.getPurchaseToken());
        cmd.setJws(snap.getJws());
        cmd.setSource(StringUtils.defaultIfBlank(dto.getSource(), "iap"));
        IapPaidOrder order = iapPayFacade.savePaid(cmd);
        entitlementService.grant(user, plan, cmd.getSource(), order.getId(), "华为 IAP " + snap.getProductId());
        iapPayFacade.confirmShipped(snap.getPurchaseOrderId(), snap.getPurchaseToken());
        log.info("IAP 验单发货成功 userId={} plan={} orderId={}", user.getId(), plan.getCode(), snap.getPurchaseOrderId());
        return me(authorization);
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleNotification(String jwsNotification) {
        IapNotifyEvent event = iapPayFacade.parseNotification(jwsNotification);
        if (!event.isRefund()) {
            return;
        }
        IapPaidOrder order = iapPayFacade.markRefunded(event.getPurchaseToken());
        if (order == null) {
            return;
        }
        FdUser user = userService.getUserById(order.getUserId());
        if (user != null) {
            entitlementService.revoke(user, "IAP refund " + event.getPurchaseOrderId());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public PcMemberOrderVO createPcOrder(String authorization, PcMemberOrderCreateDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getPlanId())) {
            throw new JeecgBootException("请选择会员套餐");
        }
        CoMemberPlan plan = planService.getById(dto.getPlanId());
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new JeecgBootException("套餐不存在或已下架");
        }
        IapPaidOrder order = iapPayFacade.createPcPendingOrder(
                user.getId(),
                plan.getId(),
                plan.getCode(),
                plan.getPriceFen(),
                dto.getChannel());
        if ("alipay".equalsIgnoreCase(StringUtils.defaultString(dto.getChannel()))) {
            iapPayFacade.createAlipayQr(order.getId(), "码上Offer-" + plan.getName());
            order = iapPayFacade.findOrder(order.getId());
        }
        return toPcOrderVo(order, plan);
    }

    @Transactional(rollbackFor = Exception.class)
    public AppPayPrepare createAppOrder(String authorization, AppMemberOrderCreateDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getPlanId())) {
            throw new JeecgBootException("请选择会员套餐");
        }
        CoMemberPlan plan = planService.getById(dto.getPlanId());
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new JeecgBootException("套餐不存在或已下架");
        }
        String channel = StringUtils.defaultIfBlank(dto.getChannel(), PayChannels.ALIPAY);
        return iapPayFacade.prepareAppPay(
                user.getId(),
                plan.getId(),
                plan.getCode(),
                plan.getPriceFen(),
                channel,
                "码上Offer-" + plan.getName());
    }

    public PcMemberOrderVO getPcOrder(String authorization, String orderId) {
        FdUser user = userService.requireActiveUser(authorization);
        IapPaidOrder order = iapPayFacade.findOrder(orderId);
        if (order == null || user.getId() == null || !user.getId().equals(order.getUserId())) {
            throw new JeecgBootException("订单不存在");
        }
        CoMemberPlan plan = planService.getById(order.getPlanId());
        return toPcOrderVo(order, plan);
    }

    /**
     * 支付宝异步通知：验签落库后开通会员（幂等）。
     */
    @Transactional(rollbackFor = Exception.class)
    public String handleAlipayNotify(Map<String, String> params) {
        IapPaidOrder paid = iapPayFacade.handleAlipayNotify(params);
        if (paid != null && "paid".equals(paid.getStatus())) {
            grantIfNeeded(paid);
        }
        return "success";
    }

    /**
     * 前端轮询兜底：主动查支付宝并开通。
     */
    @Transactional(rollbackFor = Exception.class)
    public PcMemberOrderVO syncPcAlipayOrder(String authorization, String orderId) {
        FdUser user = userService.requireActiveUser(authorization);
        IapPaidOrder order = iapPayFacade.findOrder(orderId);
        if (order == null || user.getId() == null || !user.getId().equals(order.getUserId())) {
            throw new JeecgBootException("订单不存在");
        }
        if (!"paid".equals(order.getStatus())) {
            order = iapPayFacade.syncAlipayTrade(orderId);
        }
        if (order != null && "paid".equals(order.getStatus())) {
            grantIfNeeded(order);
            order = iapPayFacade.findOrder(orderId);
        }
        CoMemberPlan plan = planService.getById(order.getPlanId());
        return toPcOrderVo(order, plan);
    }

    private void grantIfNeeded(IapPaidOrder paid) {
        if (paid == null || paid.getUserId() == null || StringUtils.isBlank(paid.getPlanId())) {
            return;
        }
        FdUser user = userService.getUserById(paid.getUserId());
        CoMemberPlan plan = planService.getById(paid.getPlanId());
        if (user == null || plan == null) {
            log.warn("支付宝发货缺少用户或套餐 orderId={}", paid.getId());
            return;
        }
        // grant 内部按记录幂等；重复调用安全
        entitlementService.grant(user, plan, "alipay", paid.getId(), "支付宝开通会员");
        log.info("支付宝会员发货完成 userId={} plan={} orderId={}", user.getId(), plan.getCode(), paid.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public MemberMeVO confirmPcOrder(String authorization, PcMemberOrderConfirmDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getOrderId())) {
            throw new JeecgBootException("订单号不能为空");
        }
        IapPaidOrder order = iapPayFacade.findOrder(dto.getOrderId());
        if (order == null) {
            throw new JeecgBootException("订单不存在");
        }
        CoMemberPlan plan = planService.getById(order.getPlanId());
        if (plan == null) {
            throw new JeecgBootException("套餐不存在");
        }
        if ("paid".equals(order.getStatus())) {
            grantIfNeeded(order);
            return me(authorization);
        }
        if ("alipay".equals(order.getChannel())) {
            // 支付宝：查单同步，不再接受前端伪造 paymentProof
            order = iapPayFacade.syncAlipayTrade(order.getId());
            if (!"paid".equals(order.getStatus())) {
                throw new JeecgBootException("尚未支付成功，请完成支付宝扫码后再试");
            }
            grantIfNeeded(order);
            return me(authorization);
        }
        IapPaidOrder paid = iapPayFacade.confirmPcPaid(dto.getOrderId(), user.getId(), dto.getPaymentProof());
        String channel = StringUtils.defaultIfBlank(paid.getChannel(), "alipay");
        String remark = "apple_pay".equals(channel) ? "Apple Pay 开通会员" : "支付宝开通会员";
        entitlementService.grant(user, plan, channel, paid.getId(), remark);
        log.info("PC 会员开通成功 userId={} plan={} channel={} orderId={}",
                user.getId(), plan.getCode(), channel, paid.getId());
        return me(authorization);
    }

    private PcMemberOrderVO toPcOrderVo(IapPaidOrder order, CoMemberPlan plan) {
        PcMemberOrderVO vo = new PcMemberOrderVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setPlanId(order.getPlanId());
        vo.setPlanCode(order.getPlanCode());
        vo.setPlanName(plan == null ? order.getPlanCode() : plan.getName());
        vo.setAmountFen(order.getAmountFen());
        vo.setChannel(order.getChannel());
        vo.setStatus(order.getStatus());
        vo.setQrCode(order.getQrCode());
        if ("alipay".equals(order.getChannel()) && "pending".equals(order.getStatus())) {
            vo.setPayUrl("/member/pay?orderId=" + order.getId());
        }
        return vo;
    }

    private int remainingDays(FdUser user) {
        Long expire = user.getMemberExpireTime();
        if (expire == null || expire <= 0) {
            return 0;
        }
        long ms = expire - System.currentTimeMillis();
        if (ms <= 0) {
            return 0;
        }
        return (int) Math.ceil(ms / 86400000.0);
    }

    private MemberPlanVO toPlanVo(CoMemberPlan plan) {
        MemberPlanVO vo = new MemberPlanVO();
        BeanUtils.copyProperties(plan, vo);
        return vo;
    }
}
