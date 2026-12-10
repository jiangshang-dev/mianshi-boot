package org.jeecg.modules.space.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.space.api.SpaceMemberFacade;
import org.jeecg.modules.space.api.model.SpaceMemberPlanView;
import org.jeecg.modules.space.entity.CoSpace;
import org.jeecg.modules.space.entity.CoSpaceMember;
import org.jeecg.modules.space.entity.CoSpaceMemberPlan;
import org.jeecg.modules.space.mapper.CoSpaceMapper;
import org.jeecg.modules.space.mapper.CoSpaceMemberMapper;
import org.jeecg.modules.space.mapper.CoSpaceMemberPlanMapper;
import org.jeecg.modules.space.vo.SpaceMemberOrderVo;
import org.jeecg.modules.space.vo.SpaceMemberPublicVo;
import org.jeecg.modules.pay.api.IapPaidOrder;
import org.jeecg.modules.pay.api.IapPayFacade;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 用户开通博主空间会员（真实支付，复用平台支付链路）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpaceMemberSubscribeService {

    public static final String PLAN_CODE_SPACE_MEMBER = "space_member";

    private final CoSpaceMapper spaceMapper;
    private final CoSpaceMemberMapper memberMapper;
    private final CoSpaceMemberPlanMapper planMapper;
    private final SpaceMemberFacade memberFacade;
    private final IapPayFacade iapPayFacade;
    private final IFdUserService userService;

    @Value("${alipay.notify-url:}")
    private String alipayNotifyUrl;

    public SpaceMemberPublicVo publicInfo(String authorization, Long ownerUserId) {
        SpaceMemberPublicVo vo = new SpaceMemberPublicVo();
        vo.setOwnerUserId(ownerUserId);
        vo.setMemberEnabled(0);
        if (ownerUserId == null) {
            return vo;
        }
        CoSpace space = findSpace(ownerUserId);
        if (space == null) {
            return vo;
        }
        vo.setSpaceId(space.getId());
        vo.setSpaceName(space.getName());
        vo.setMemberEnabled(space.getMemberEnabled() == null ? 0 : space.getMemberEnabled());
        vo.setPlans(toPlanViews(memberFacade.listPlans(space.getId())));

        Long userId = optionalUserId(authorization);
        if (userId != null && !userId.equals(ownerUserId)) {
            vo.setJoined(memberFacade.isActiveMember(userId, space.getId()));
            CoSpaceMember member = memberMapper.selectOne(new LambdaQueryWrapper<CoSpaceMember>()
                    .eq(CoSpaceMember::getUserId, userId)
                    .eq(CoSpaceMember::getSpaceId, space.getId())
                    .last("LIMIT 1"));
            if (member != null) {
                vo.setPlanId(member.getPlanId());
                vo.setEndTime(member.getEndTime());
            }
        }
        return vo;
    }

    /**
     * 创建空间会员支付单（默认支付宝扫码）。
     */
    @Transactional(rollbackFor = Exception.class)
    public SpaceMemberOrderVo createOrder(String authorization, Long ownerUserId, String planId, String channel) {
        FdUser user = userService.requireActiveUser(authorization);
        if (ownerUserId == null) {
            throw new JeecgBootException("博主不存在");
        }
        if (ownerUserId.equals(user.getId())) {
            throw new JeecgBootException("不能开通自己的空间会员");
        }
        if (planId == null || StringUtils.isBlank(planId)) {
            throw new JeecgBootException("请选择会员套餐");
        }
        CoSpace space = findSpace(ownerUserId);
        if (space == null || space.getMemberEnabled() == null || space.getMemberEnabled() != 1) {
            throw new JeecgBootException("博主暂未开启空间会员");
        }
        CoSpaceMemberPlan plan = planMapper.selectById(planId);
        if (plan == null || !space.getId().equals(plan.getSpaceId())
                || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new JeecgBootException("套餐不存在或已下架");
        }
        if (plan.getPriceFen() == null || plan.getPriceFen() <= 0) {
            throw new JeecgBootException("套餐价格异常");
        }
        String normalized = StringUtils.defaultIfBlank(channel, "alipay").trim().toLowerCase();
        IapPaidOrder order = iapPayFacade.createPcPendingOrder(
                user.getId(), plan.getId(), PLAN_CODE_SPACE_MEMBER, plan.getPriceFen(), normalized);
        if ("alipay".equals(normalized)) {
            iapPayFacade.createAlipayQr(order.getId(),
                    StringUtils.defaultIfBlank(space.getName(), "空间会员") + "-" + plan.getName(),
                    spaceNotifyUrl());
            order = iapPayFacade.findOrder(order.getId());
        }
        return toOrderVo(order, plan, space);
    }

    public SpaceMemberOrderVo getOrder(String authorization, String orderId) {
        FdUser user = userService.requireActiveUser(authorization);
        IapPaidOrder order = iapPayFacade.findOrder(orderId);
        if (order == null || user.getId() == null || !user.getId().equals(order.getUserId())) {
            throw new JeecgBootException("订单不存在");
        }
        CoSpaceMemberPlan plan = planMapper.selectById(order.getPlanId());
        CoSpace space = plan == null ? null : spaceMapper.selectById(plan.getSpaceId());
        return toOrderVo(order, plan, space);
    }

    /**
     * 前端轮询兜底：主动查支付宝并开通。
     */
    @Transactional(rollbackFor = Exception.class)
    public SpaceMemberOrderVo syncOrder(String authorization, String orderId) {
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
        CoSpaceMemberPlan plan = order == null ? null : planMapper.selectById(order.getPlanId());
        CoSpace space = plan == null ? null : spaceMapper.selectById(plan.getSpaceId());
        return toOrderVo(order, plan, space);
    }

    /**
     * 支付宝异步通知：验签落库后开通空间会员（幂等）。
     */
    @Transactional(rollbackFor = Exception.class)
    public String handleAlipayNotify(Map<String, String> params) {
        IapPaidOrder paid = iapPayFacade.handleAlipayNotify(params);
        if (paid != null && "paid".equals(paid.getStatus())) {
            grantIfNeeded(paid);
        }
        return "success";
    }

    private void grantIfNeeded(IapPaidOrder paid) {
        if (paid == null || paid.getUserId() == null || StringUtils.isBlank(paid.getPlanId())) {
            return;
        }
        CoSpaceMemberPlan plan = planMapper.selectById(paid.getPlanId());
        if (plan == null || StringUtils.isBlank(plan.getSpaceId())) {
            // 非空间会员订单（如被错配到该回调），忽略
            return;
        }
        // grant 内部按 orderId 幂等；重复调用安全
        memberFacade.grant(paid.getUserId(), plan.getSpaceId(), plan.getId(), paid.getId(), "alipay");
        log.info("空间会员发货完成 userId={} spaceId={} plan={} orderId={}",
                paid.getUserId(), plan.getSpaceId(), plan.getCode(), paid.getId());
    }

    private String spaceNotifyUrl() {
        if (StringUtils.isBlank(alipayNotifyUrl)) {
            return null;
        }
        String replaced = alipayNotifyUrl.replace("/api/member/alipay/notify", "/api/space/member/alipay/notify");
        return replaced.equals(alipayNotifyUrl) ? null : replaced;
    }

    private SpaceMemberOrderVo toOrderVo(IapPaidOrder order, CoSpaceMemberPlan plan, CoSpace space) {
        SpaceMemberOrderVo vo = new SpaceMemberOrderVo();
        if (order == null) {
            return vo;
        }
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setOwnerUserId(space == null ? null : space.getUserId());
        vo.setSpaceId(space == null ? null : space.getId());
        vo.setSpaceName(space == null ? null : space.getName());
        vo.setPlanId(order.getPlanId());
        vo.setPlanName(plan == null ? null : plan.getName());
        vo.setAmountFen(order.getAmountFen());
        vo.setChannel(order.getChannel());
        vo.setStatus(order.getStatus());
        vo.setQrCode(order.getQrCode());
        if ("alipay".equals(order.getChannel()) && "pending".equals(order.getStatus())) {
            vo.setPayUrl("/space/member/pay?orderId=" + order.getId());
        }
        if (order.getUserId() != null && space != null) {
            CoSpaceMember member = memberMapper.selectOne(new LambdaQueryWrapper<CoSpaceMember>()
                    .eq(CoSpaceMember::getUserId, order.getUserId())
                    .eq(CoSpaceMember::getSpaceId, space.getId())
                    .last("LIMIT 1"));
            if (member != null) {
                vo.setEndTime(member.getEndTime());
            }
        }
        return vo;
    }

    private CoSpace findSpace(Long ownerUserId) {
        return spaceMapper.selectOne(new LambdaQueryWrapper<CoSpace>()
                .eq(CoSpace::getUserId, ownerUserId)
                .last("LIMIT 1"));
    }

    private Long optionalUserId(String authorization) {
        if (StringUtils.isBlank(authorization)) {
            return null;
        }
        try {
            return userService.requireActiveUser(authorization).getId();
        } catch (Exception e) {
            return null;
        }
    }

    private List<SpaceMemberPublicVo.Plan> toPlanViews(List<SpaceMemberPlanView> plans) {
        return plans.stream().map(plan -> {
            SpaceMemberPublicVo.Plan item = new SpaceMemberPublicVo.Plan();
            item.setId(plan.getId());
            item.setName(plan.getName());
            item.setSubtitle(plan.getSubtitle());
            item.setDurationDays(plan.getDurationDays());
            item.setPriceFen(plan.getPriceFen());
            item.setOriginalPriceFen(plan.getOriginalPriceFen());
            item.setBenefits(plan.getBenefits());
            return item;
        }).collect(java.util.stream.Collectors.toList());
    }
}
