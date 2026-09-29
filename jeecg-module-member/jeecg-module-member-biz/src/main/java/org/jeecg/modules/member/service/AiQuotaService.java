package org.jeecg.modules.member.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.jeecg.modules.member.entity.CoAiQuotaRule;
import org.jeecg.modules.member.entity.CoAiQuotaUsage;
import org.jeecg.modules.member.util.MemberIds;
import org.jeecg.modules.member.vo.MemberQuotaVO;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiQuotaService implements AiQuotaFacade {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private static final String MEMBER_SETTING_KEY = "member_enabled";

    private final CoAiQuotaRuleService ruleService;
    private final CoAiQuotaUsageService usageService;
    private final IFdUserService userService;
    private final MemberEntitlementService entitlementService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean isMemberGateOn() {
        try {
            List<String> values = jdbcTemplate.query(
                    "select setting_value from co_app_setting where setting_key = ? limit 1",
                    (rs, i) -> rs.getString(1),
                    MEMBER_SETTING_KEY);
            if (values.isEmpty() || StringUtils.isBlank(values.get(0))) {
                return true;
            }
            String value = values.get(0).trim();
            return !"0".equals(value) && !"false".equalsIgnoreCase(value) && !"off".equalsIgnoreCase(value);
        } catch (Exception e) {
            log.warn("读取会员总开关失败，默认开启: {}", e.getMessage());
            return true;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String consume(String userId, String scene) {
        if (!isMemberGateOn()) {
            log.info("会员总开关关闭，跳过额度拦截 userId={} scene={}", userId, scene);
            return null;
        }
        Long id = parseUserId(userId);
        if (id == null) {
            return QUOTA_PREFIX + "请先登录后再使用 AI";
        }
        FdUser user = userService.getUserById(id);
        if (user == null) {
            return QUOTA_PREFIX + "请先登录后再使用 AI";
        }
        MemberQuotaVO snapshot = snapshot(user, scene);
        if (snapshot == null) {
            return null;
        }
        if (snapshot.isUnlimited()) {
            return null;
        }
        if (snapshot.getLimit() <= 0 || snapshot.getRemain() <= 0) {
            String msg = snapshot.isMember()
                    ? "本周期次数已用完，请升级会员后继续使用"
                    : (snapshot.getLimit() <= 0 ? "该功能需开通会员后使用" : "今日免费次数已用完，请开通会员后继续使用");
            log.info("AI额度拦截 userId={} scene={} used={} limit={}", id, scene, snapshot.getUsed(), snapshot.getLimit());
            return QUOTA_PREFIX + msg;
        }
        bumpUsage(id, scene, snapshot.getPeriodKey());
        return null;
    }

    public MemberQuotaVO snapshot(FdUser user, String scene) {
        CoAiQuotaRule rule = ruleService.lambdaQuery()
                .eq(CoAiQuotaRule::getScene, scene)
                .eq(CoAiQuotaRule::getStatus, 1)
                .one();
        if (rule == null) {
            return null;
        }
        boolean member = entitlementService.isActiveMember(user);
        int limit = member
                ? nvl(rule.getMemberQuota(), -1)
                : nvl(rule.getFreeQuota(), 0);
        String periodKey = periodKey(rule.getPeriodType());
        CoAiQuotaUsage usage = usageService.lambdaQuery()
                .eq(CoAiQuotaUsage::getUserId, user.getId())
                .eq(CoAiQuotaUsage::getScene, scene)
                .eq(CoAiQuotaUsage::getPeriodKey, periodKey)
                .one();
        int used = usage == null || usage.getUsedCount() == null ? 0 : usage.getUsedCount();
        MemberQuotaVO vo = new MemberQuotaVO();
        vo.setScene(scene);
        vo.setPeriodKey(periodKey);
        vo.setUsed(used);
        vo.setLimit(limit);
        vo.setUnlimited(limit < 0);
        vo.setMember(member);
        vo.setRemain(limit < 0 ? -1 : Math.max(0, limit - used));
        return vo;
    }

    private void bumpUsage(Long userId, String scene, String periodKey) {
        Date now = new Date();
        CoAiQuotaUsage usage = usageService.lambdaQuery()
                .eq(CoAiQuotaUsage::getUserId, userId)
                .eq(CoAiQuotaUsage::getScene, scene)
                .eq(CoAiQuotaUsage::getPeriodKey, periodKey)
                .one();
        if (usage == null) {
            usage = new CoAiQuotaUsage();
            usage.setId(MemberIds.snowflake());
            usage.setCreateTime(now);
            usage.setUserId(userId);
            usage.setScene(scene);
            usage.setPeriodKey(periodKey);
            usage.setUsedCount(1);
            usage.setLastUseTime(now);
            usage.setUpdateTime(now);
            usageService.save(usage);
            return;
        }
        usage.setUsedCount((usage.getUsedCount() == null ? 0 : usage.getUsedCount()) + 1);
        usage.setLastUseTime(now);
        usage.setUpdateTime(now);
        usageService.updateById(usage);
    }

    private static String periodKey(String periodType) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        if ("month".equalsIgnoreCase(periodType)) {
            return today.format(MONTH);
        }
        return today.format(DAY);
    }

    private static Long parseUserId(String userId) {
        if (StringUtils.isBlank(userId) || "anonymous".equals(userId) || "admin".equals(userId)) {
            return null;
        }
        try {
            return Long.parseLong(userId.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int nvl(Integer value, int fallback) {
        return value == null ? fallback : value;
    }
}
