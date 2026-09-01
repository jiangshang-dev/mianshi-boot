package org.jeecg.modules.member.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.jeecg.modules.member.dto.IapVerifyDTO;
import org.jeecg.modules.member.entity.CoMemberPlan;
import org.jeecg.modules.member.util.MemberPlanCodes;
import org.jeecg.modules.member.vo.MemberMeVO;
import org.jeecg.modules.member.vo.MemberPlanVO;
import org.jeecg.modules.pay.api.IapNotifyEvent;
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
        vo.setExpireTime(user.getMemberExpireTime());
        vo.setLifetime(member && MemberPlanCodes.isTrueLifetime(user.getMemberExpireTime()));
        String rawCode = StringUtils.defaultString(user.getMemberPlanCode());
        if (vo.isLifetime()) {
            vo.setPlanCode(MemberPlanCodes.LIFETIME);
        } else if (MemberPlanCodes.LIFETIME.equals(rawCode)) {
            vo.setPlanCode(remainingDays(user) <= 10 ? MemberPlanCodes.WEEK : "mall");
        } else {
            vo.setPlanCode(rawCode);
        }
        CoMemberPlan current = entitlementService.findPlanByCode(vo.getPlanCode());
        if (current != null && StringUtils.isNotBlank(current.getName()) && !vo.getPlanCode().equals("mall")) {
            vo.setPlanName(current.getName());
        } else {
            vo.setPlanName(MemberPlanCodes.displayName(vo.getPlanCode(), user.getMemberExpireTime()));
        }
        vo.setQuestionAi(quotaService.snapshot(user, AiQuotaFacade.SCENE_QUESTION_AI));
        vo.setInterviewAi(quotaService.snapshot(user, AiQuotaFacade.SCENE_INTERVIEW_AI));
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
