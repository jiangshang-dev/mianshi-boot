package org.jeecg.modules.member.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.mall.api.PointsRules;
import org.jeecg.modules.member.entity.CoMemberPlan;
import org.jeecg.modules.member.entity.CoMemberRecord;
import org.jeecg.modules.member.util.MemberIds;
import org.jeecg.modules.member.util.MemberPlanCodes;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberEntitlementService {

    public static final int MEMBER_ACTIVE = 1;
    public static final int MEMBER_EXPIRED = 2;

    private final IFdUserService userService;
    private final CoMemberRecordService recordService;
    private final CoMemberPlanService planService;
    private final ObjectProvider<PointsFacade> pointsFacade;

    public boolean isActiveMember(FdUser user) {
        if (user == null || user.getMemberStatus() == null || user.getMemberStatus() != MEMBER_ACTIVE) {
            return false;
        }
        Long expire = user.getMemberExpireTime();
        if (expire == null || expire <= 0) {
            return true;
        }
        return expire > System.currentTimeMillis();
    }

    public CoMemberPlan findPlanByProductId(String productId) {
        if (StringUtils.isBlank(productId)) {
            return null;
        }
        return planService.lambdaQuery()
                .eq(CoMemberPlan::getIapProductId, productId)
                .eq(CoMemberPlan::getStatus, 1)
                .one();
    }

    public CoMemberPlan findPlanByCode(String code) {
        if (StringUtils.isBlank(code)) {
            return null;
        }
        return planService.lambdaQuery().eq(CoMemberPlan::getCode, code).one();
    }

    @Transactional(rollbackFor = Exception.class)
    public void grant(FdUser user, CoMemberPlan plan, String source, String orderId, String remark) {
        if (user == null || plan == null) {
            return;
        }
        if (StringUtils.isNotBlank(orderId)) {
            Long exists = recordService.lambdaQuery()
                    .eq(CoMemberRecord::getOrderId, orderId)
                    .count();
            if (exists != null && exists > 0) {
                log.info("会员已按订单发放过 userId={} orderId={}", user.getId(), orderId);
                return;
            }
        }
        Date now = new Date();
        Date start = now;
        Date end = null;
        int days = plan.getDurationDays() == null ? 0 : plan.getDurationDays();
        if (days > 0) {
            long base = now.getTime();
            if (isActiveMember(user) && user.getMemberExpireTime() != null && user.getMemberExpireTime() > base) {
                base = user.getMemberExpireTime();
            }
            end = new Date(base + TimeUnit.DAYS.toMillis(days));
        }
        user.setMemberStatus(MEMBER_ACTIVE);
        user.setMemberPlanCode(plan.getCode());
        user.setMemberExpireTime(end == null ? 0L : end.getTime());
        user.setUpdateTime(now.getTime());
        userService.updateById(user);

        CoMemberRecord record = new CoMemberRecord();
        record.setId(MemberIds.snowflake());
        record.setCreateBy(source);
        record.setCreateTime(now);
        record.setUserId(user.getId());
        record.setOrderId(orderId);
        record.setPlanCode(plan.getCode());
        record.setSource(source);
        record.setStartTime(start);
        record.setEndTime(end);
        record.setRemark(remark);
        recordService.save(record);
        if (!"restore".equals(source) && !"refund".equals(source)) {
            int bonus = plan.getBonusPoints() != null && plan.getBonusPoints() > 0
                    ? plan.getBonusPoints() : PointsRules.memberBonus(plan.getCode());
            PointsFacade facade = pointsFacade.getIfAvailable();
            if (facade != null && bonus > 0) {
                boolean granted = facade.addOnce(user.getId(), bonus, "member_open",
                        user.getId() + ":" + plan.getCode() + ":" + record.getId(),
                        "开通" + StringUtils.defaultString(plan.getName(), plan.getCode()));
                log.info("开通会员积分奖励 userId={} plan={} bonus={} granted={}", user.getId(), plan.getCode(),
                        bonus, granted);
            }
        }
        log.info("开通会员 userId={} plan={} source={} end={}", user.getId(), plan.getCode(), source,
                end == null ? "lifetime" : end);
    }

    /**
     * 商城按天数开通/续期。同一 orderId 只发一次。永久会员不再叠加天数。
     */
    @Transactional(rollbackFor = Exception.class)
    public void grantDays(FdUser user, int days, String source, String orderId, String remark) {
        if (user == null || days <= 0) {
            return;
        }
        if (StringUtils.isNotBlank(orderId)) {
            Long exists = recordService.lambdaQuery()
                    .eq(CoMemberRecord::getOrderId, orderId)
                    .count();
            if (exists != null && exists > 0) {
                log.info("会员天数已发放过 userId={} orderId={}", user.getId(), orderId);
                return;
            }
        }
        Date now = new Date();
        Date start = now;
        Date end = null;
        boolean lifetime = isActiveMember(user) && MemberPlanCodes.isTrueLifetime(user.getMemberExpireTime());
        if (!lifetime) {
            long base = now.getTime();
            if (isActiveMember(user) && user.getMemberExpireTime() != null && user.getMemberExpireTime() > base) {
                base = user.getMemberExpireTime();
            }
            end = new Date(base + TimeUnit.DAYS.toMillis(days));
            user.setMemberStatus(MEMBER_ACTIVE);
            int totalDays = (int) Math.max(1,
                    Math.ceil((end.getTime() - now.getTime()) / (double) TimeUnit.DAYS.toMillis(1)));
            String granted = MemberPlanCodes.forDays(totalDays);
            String current = user.getMemberPlanCode();
            if (MemberPlanCodes.canOverwriteByDays(current)) {
                user.setMemberPlanCode(granted);
            }
            user.setMemberExpireTime(end.getTime());
            user.setUpdateTime(now.getTime());
            userService.updateById(user);
        }
        CoMemberRecord record = new CoMemberRecord();
        record.setId(MemberIds.snowflake());
        record.setCreateBy(source);
        record.setCreateTime(now);
        record.setUserId(user.getId());
        record.setOrderId(orderId);
        record.setPlanCode(lifetime ? MemberPlanCodes.LIFETIME
                : StringUtils.defaultIfBlank(user.getMemberPlanCode(), MemberPlanCodes.forDays(days)));
        record.setSource(source);
        record.setStartTime(start);
        record.setEndTime(end);
        record.setRemark(remark);
        recordService.save(record);
        log.info("商城开通会员天数 userId={} days={} source={} orderId={} lifetime={} plan={} end={}",
                user.getId(), days, source, orderId, lifetime, record.getPlanCode(),
                end == null ? "lifetime" : end);
    }

    @Transactional(rollbackFor = Exception.class)
    public void revoke(FdUser user, String reason) {
        if (user == null) {
            return;
        }
        user.setMemberStatus(MEMBER_EXPIRED);
        user.setUpdateTime(System.currentTimeMillis());
        userService.updateById(user);
        log.info("撤销会员 userId={} reason={}", user.getId(), reason);
    }
}
