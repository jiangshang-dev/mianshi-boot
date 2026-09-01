package org.jeecg.modules.member.util;

import org.apache.commons.lang3.StringUtils;

public final class MemberPlanCodes {

    public static final String WEEK = "week";
    public static final String MONTH = "month";
    public static final String QUARTER = "quarter";
    public static final String YEAR = "year";
    public static final String LIFETIME = "lifetime";

    private MemberPlanCodes() {
    }

    public static boolean isTrueLifetime(Long expireTime) {
        return expireTime == null || expireTime <= 0;
    }

    public static String forDays(int days) {
        if (days >= 365) {
            return YEAR;
        }
        if (days >= 90) {
            return QUARTER;
        }
        if (days >= 30) {
            return MONTH;
        }
        return WEEK;
    }

    public static String displayName(String code) {
        if (WEEK.equals(code)) {
            return "七天会员";
        }
        if (MONTH.equals(code)) {
            return "月会员";
        }
        if (QUARTER.equals(code)) {
            return "季会员";
        }
        if (YEAR.equals(code)) {
            return "年会员";
        }
        if (LIFETIME.equals(code)) {
            return "永久会员";
        }
        if (StringUtils.isBlank(code) || "mall".equals(code)) {
            return "会员";
        }
        return code;
    }

    /**
     * 有到期日时不能再叫永久。历史脏数据（lifetime + 到期时间）按天数展示。
     */
    public static String displayName(String code, Long expireTime) {
        if (!isTrueLifetime(expireTime) && LIFETIME.equals(code)) {
            return "会员";
        }
        String name = displayName(code);
        return StringUtils.isBlank(name) ? "会员" : name;
    }
}
