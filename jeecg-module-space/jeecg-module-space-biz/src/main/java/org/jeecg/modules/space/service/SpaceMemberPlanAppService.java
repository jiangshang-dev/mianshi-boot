package org.jeecg.modules.space.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.space.dto.SpaceMemberPlanDTO;
import org.jeecg.modules.space.entity.CoSpace;
import org.jeecg.modules.space.entity.CoSpaceMemberPlan;
import org.jeecg.modules.space.mapper.CoSpaceMapper;
import org.jeecg.modules.space.mapper.CoSpaceMemberPlanMapper;
import org.jeecg.modules.space.vo.SpaceMemberPlanVo;
import org.jeecg.modules.space.vo.SpaceMemberSettingVo;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 博主设置自己的空间会员价格。
 */
@Service
@RequiredArgsConstructor
public class SpaceMemberPlanAppService {

    private final CoSpaceMapper spaceMapper;
    private final CoSpaceMemberPlanMapper planMapper;
    private final IFdUserService userService;

    public SpaceMemberSettingVo setting(String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        return build(ensureSpace(user));
    }

    @Transactional(rollbackFor = Exception.class)
    public SpaceMemberSettingVo savePlan(String authorization, SpaceMemberPlanDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        CoSpace space = ensureSpace(user);
        if (dto == null || StringUtils.isBlank(dto.getName())) {
            throw new JeecgBootException("请填写套餐名称");
        }
        int days = dto.getDurationDays() == null ? 0 : dto.getDurationDays();
        if (days <= 0 || days > 3650) {
            throw new JeecgBootException("有效天数需在 1-3650 之间");
        }
        int price = dto.getPriceFen() == null ? 0 : dto.getPriceFen();
        if (price < 0) {
            throw new JeecgBootException("价格不能为负数");
        }
        Date now = new Date();
        CoSpaceMemberPlan plan;
        if (StringUtils.isBlank(dto.getId())) {
            plan = new CoSpaceMemberPlan();
            plan.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            plan.setSpaceId(space.getId());
            plan.setCode("D" + days + "-" + System.currentTimeMillis() % 1000000);
            plan.setCreateBy(String.valueOf(user.getId()));
            plan.setCreateTime(now);
        } else {
            plan = planMapper.selectById(dto.getId());
            if (plan == null || !space.getId().equals(plan.getSpaceId())) {
                throw new JeecgBootException("套餐不存在");
            }
        }
        plan.setName(StringUtils.abbreviate(dto.getName().trim(), 64));
        plan.setSubtitle(StringUtils.abbreviate(StringUtils.defaultString(dto.getSubtitle()), 255));
        plan.setDurationDays(days);
        plan.setPriceFen(price);
        plan.setOriginalPriceFen(dto.getOriginalPriceFen() == null ? null : Math.max(0, dto.getOriginalPriceFen()));
        plan.setBenefits(StringUtils.abbreviate(StringUtils.defaultString(dto.getBenefits()), 2000));
        plan.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        plan.setStatus(dto.getStatus() == null || dto.getStatus() == 0 ? 0 : 1);
        plan.setUpdateBy(String.valueOf(user.getId()));
        plan.setUpdateTime(now);
        if (StringUtils.isBlank(dto.getId())) {
            planMapper.insert(plan);
        } else {
            planMapper.updateById(plan);
        }
        return build(space);
    }

    @Transactional(rollbackFor = Exception.class)
    public SpaceMemberSettingVo deletePlan(String authorization, String id) {
        FdUser user = userService.requireActiveUser(authorization);
        CoSpace space = ensureSpace(user);
        CoSpaceMemberPlan plan = planMapper.selectById(id);
        if (plan == null || !space.getId().equals(plan.getSpaceId())) {
            throw new JeecgBootException("套餐不存在");
        }
        planMapper.deleteById(id);
        return build(space);
    }

    @Transactional(rollbackFor = Exception.class)
    public SpaceMemberSettingVo enable(String authorization, Integer enabled) {
        FdUser user = userService.requireActiveUser(authorization);
        CoSpace space = ensureSpace(user);
        space.setMemberEnabled(enabled != null && enabled == 1 ? 1 : 0);
        space.setUpdateTime(new Date());
        spaceMapper.updateById(space);
        return build(space);
    }

    private CoSpace ensureSpace(FdUser user) {
        CoSpace space = spaceMapper.selectOne(new LambdaQueryWrapper<CoSpace>()
                .eq(CoSpace::getUserId, user.getId())
                .last("LIMIT 1"));
        if (space != null) {
            return space;
        }
        Date now = new Date();
        space = new CoSpace();
        space.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        space.setUserId(user.getId());
        space.setName(StringUtils.defaultIfBlank(user.getNickname(), "用户" + user.getId()));
        space.setAvatar(StringUtils.defaultString(user.getAvatar()));
        space.setMemberEnabled(0);
        space.setMemberApplyStatus(0);
        space.setShowBlog(1);
        space.setShowForum(1);
        space.setShowResource(1);
        space.setShowVideo(1);
        space.setShowColumn(1);
        space.setFollowerCount(0);
        space.setBlogCount(0);
        space.setPostCount(0);
        space.setResourceCount(0);
        space.setStatus(1);
        space.setCreateTime(now);
        space.setUpdateTime(now);
        spaceMapper.insert(space);
        return space;
    }

    private SpaceMemberSettingVo build(CoSpace space) {
        SpaceMemberSettingVo vo = new SpaceMemberSettingVo();
        vo.setSpaceId(space.getId());
        vo.setSpaceName(space.getName());
        vo.setMemberEnabled(space.getMemberEnabled() == null ? 0 : space.getMemberEnabled());
        List<CoSpaceMemberPlan> plans = planMapper.selectList(new LambdaQueryWrapper<CoSpaceMemberPlan>()
                .eq(CoSpaceMemberPlan::getSpaceId, space.getId())
                .orderByAsc(CoSpaceMemberPlan::getSortNo)
                .orderByDesc(CoSpaceMemberPlan::getCreateTime));
        for (CoSpaceMemberPlan plan : plans) {
            SpaceMemberPlanVo item = new SpaceMemberPlanVo();
            item.setId(plan.getId());
            item.setName(plan.getName());
            item.setSubtitle(plan.getSubtitle());
            item.setDurationDays(plan.getDurationDays());
            item.setPriceFen(plan.getPriceFen());
            item.setOriginalPriceFen(plan.getOriginalPriceFen());
            item.setBenefits(plan.getBenefits());
            item.setSortNo(plan.getSortNo());
            item.setStatus(plan.getStatus());
            vo.getPlans().add(item);
        }
        return vo;
    }
}
