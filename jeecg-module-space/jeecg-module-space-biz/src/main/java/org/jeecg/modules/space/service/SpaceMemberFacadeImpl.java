package org.jeecg.modules.space.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.space.api.SpaceMemberFacade;
import org.jeecg.modules.space.api.model.SpaceMemberPlanView;
import org.jeecg.modules.space.api.model.SpaceMemberState;
import org.jeecg.modules.space.entity.CoSpace;
import org.jeecg.modules.space.entity.CoSpaceMember;
import org.jeecg.modules.space.entity.CoSpaceMemberPlan;
import org.jeecg.modules.space.entity.CoSpaceMemberRecord;
import org.jeecg.modules.space.mapper.CoSpaceMapper;
import org.jeecg.modules.space.mapper.CoSpaceMemberMapper;
import org.jeecg.modules.space.mapper.CoSpaceMemberPlanMapper;
import org.jeecg.modules.space.mapper.CoSpaceMemberRecordMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 空间会员状态与权益实现。
 */
@Service
@RequiredArgsConstructor
public class SpaceMemberFacadeImpl implements SpaceMemberFacade {

    private final CoSpaceMapper spaceMapper;
    private final CoSpaceMemberMapper memberMapper;
    private final CoSpaceMemberPlanMapper planMapper;
    private final CoSpaceMemberRecordMapper recordMapper;

    @Override
    public boolean isActiveMember(Long userId, String spaceId) {
        return activeMember(userId, spaceId) != null;
    }

    @Override
    public SpaceMemberState state(Long userId, String spaceId) {
        if (userId == null || StringUtils.isBlank(spaceId)) {
            return SpaceMemberState.NONE;
        }
        CoSpaceMember member = findMember(userId, spaceId);
        if (member == null || member.getStatus() == null || member.getStatus() == 3) {
            return SpaceMemberState.NONE;
        }
        if (member.getEndTime() != null && member.getEndTime().before(new Date())) {
            return SpaceMemberState.EXPIRED;
        }
        return member.getStatus() == 2 ? SpaceMemberState.EXPIRED : SpaceMemberState.ACTIVE;
    }

    @Override
    public List<SpaceMemberPlanView> listPlans(String spaceId) {
        List<SpaceMemberPlanView> out = new ArrayList<>();
        if (StringUtils.isBlank(spaceId)) {
            return out;
        }
        List<CoSpaceMemberPlan> plans = planMapper.selectList(new LambdaQueryWrapper<CoSpaceMemberPlan>()
                .eq(CoSpaceMemberPlan::getSpaceId, spaceId)
                .eq(CoSpaceMemberPlan::getStatus, 1)
                .orderByAsc(CoSpaceMemberPlan::getSortNo)
                .orderByDesc(CoSpaceMemberPlan::getCreateTime));
        for (CoSpaceMemberPlan plan : plans) {
            SpaceMemberPlanView view = new SpaceMemberPlanView();
            view.setId(plan.getId());
            view.setSpaceId(plan.getSpaceId());
            view.setCode(plan.getCode());
            view.setName(plan.getName());
            view.setSubtitle(plan.getSubtitle());
            view.setDurationDays(plan.getDurationDays());
            view.setPriceFen(plan.getPriceFen());
            view.setOriginalPriceFen(plan.getOriginalPriceFen());
            view.setBenefits(plan.getBenefits());
            view.setSortNo(plan.getSortNo());
            out.add(view);
        }
        return out;
    }

    @Override
    public String spaceIdOfOwner(Long ownerUserId) {
        if (ownerUserId == null) {
            return null;
        }
        CoSpace space = spaceMapper.selectOne(new LambdaQueryWrapper<CoSpace>()
                .eq(CoSpace::getUserId, ownerUserId)
                .last("LIMIT 1"));
        return space == null ? null : space.getId();
    }

    @Override
    public boolean isActiveMemberOfOwner(Long userId, Long ownerUserId) {
        return activeMemberOfOwner(userId, ownerUserId) != null;
    }

    @Override
    public String activePlanIdOfOwner(Long userId, Long ownerUserId) {
        CoSpaceMember member = activeMemberOfOwner(userId, ownerUserId);
        return member == null ? null : member.getPlanId();
    }

    private CoSpaceMember activeMemberOfOwner(Long userId, Long ownerUserId) {
        if (userId == null || ownerUserId == null) {
            return null;
        }
        String spaceId = spaceIdOfOwner(ownerUserId);
        if (StringUtils.isBlank(spaceId)) {
            return null;
        }
        return activeMember(userId, spaceId);
    }

    private CoSpaceMember activeMember(Long userId, String spaceId) {
        if (userId == null || StringUtils.isBlank(spaceId)) {
            return null;
        }
        CoSpaceMember member = findMember(userId, spaceId);
        if (member == null || member.getStatus() == null || member.getStatus() != 1) {
            return null;
        }
        if (member.getEndTime() != null && member.getEndTime().before(new Date())) {
            return null;
        }
        return member;
    }

    private CoSpaceMember findMember(Long userId, String spaceId) {
        return memberMapper.selectOne(new LambdaQueryWrapper<CoSpaceMember>()
                .eq(CoSpaceMember::getUserId, userId)
                .eq(CoSpaceMember::getSpaceId, spaceId)
                .last("LIMIT 1"));
    }

    @Override
    public void grant(Long userId, String spaceId, String planId, String orderId, String source) {
        if (userId == null || StringUtils.isBlank(spaceId) || StringUtils.isBlank(planId)) {
            return;
        }
        if (StringUtils.isNotBlank(orderId) && recordMapper.selectCount(new LambdaQueryWrapper<CoSpaceMemberRecord>()
                .eq(CoSpaceMemberRecord::getOrderId, orderId)) > 0) {
            return;
        }
        CoSpaceMemberPlan plan = planMapper.selectById(planId);
        int days = plan == null || plan.getDurationDays() == null ? 0 : plan.getDurationDays();
        Date now = new Date();
        long baseMillis = now.getTime();
        CoSpaceMember member = findMember(userId, spaceId);
        if (member != null && member.getEndTime() != null && member.getEndTime().after(now)) {
            baseMillis = member.getEndTime().getTime();
        }
        Date startTime = member != null && member.getStartTime() != null ? member.getStartTime() : now;
        Date endTime = new Date(baseMillis + days * 24L * 60L * 60L * 1000L);

        if (member == null) {
            member = new CoSpaceMember();
            member.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            member.setUserId(userId);
            member.setSpaceId(spaceId);
            member.setCreateTime(now);
            member.setStartTime(startTime);
            member.setEndTime(endTime);
            member.setPlanId(planId);
            member.setPlanCode(plan == null ? null : plan.getCode());
            member.setStatus(1);
            member.setLastOrderId(orderId);
            member.setUpdateTime(now);
            memberMapper.insert(member);
        } else {
            member.setPlanId(planId);
            member.setPlanCode(plan == null ? null : plan.getCode());
            member.setStartTime(startTime);
            member.setEndTime(endTime);
            member.setStatus(1);
            member.setLastOrderId(orderId);
            member.setUpdateTime(now);
            memberMapper.updateById(member);
        }

        CoSpaceMemberRecord record = new CoSpaceMemberRecord();
        record.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        record.setSpaceId(spaceId);
        record.setUserId(userId);
        record.setPlanId(planId);
        record.setPlanCode(plan == null ? null : plan.getCode());
        record.setOrderId(orderId);
        record.setSource(StringUtils.defaultIfBlank(source, "POINTS"));
        record.setStartTime(now);
        record.setEndTime(endTime);
        record.setAmountFen(plan == null ? null : plan.getPriceFen());
        record.setCreateTime(now);
        recordMapper.insert(record);
    }

    @Override
    public void revokeByOrder(String orderId, String reason) {
        if (StringUtils.isBlank(orderId)) {
            return;
        }
        CoSpaceMemberRecord record = recordMapper.selectOne(new LambdaQueryWrapper<CoSpaceMemberRecord>()
                .eq(CoSpaceMemberRecord::getOrderId, orderId)
                .last("LIMIT 1"));
        if (record == null) {
            return;
        }
        CoSpaceMember member = findMember(record.getUserId(), record.getSpaceId());
        if (member != null && orderId.equals(member.getLastOrderId())) {
            Date now = new Date();
            Date endTime = record.getStartTime() == null ? now : record.getStartTime();
            member.setEndTime(endTime);
            member.setStatus(endTime.before(now) ? 2 : 1);
            member.setUpdateTime(now);
            memberMapper.updateById(member);
        }
        record.setRemark(StringUtils.abbreviate(StringUtils.defaultString(reason), 255));
        recordMapper.updateById(record);
    }
}
