package org.jeecg.modules.member.util;

import org.apache.commons.lang3.StringUtils;

public final class MemberPlanCodes {

    public static final String WEEK = "week";
    public static final String MONTH = "month";
    public static final String QUARTER = "quarter";
    public static final String YEAR = "year";
    public static final String LIFETIME = "lifetime";
    public static final String MALL = "mall";

    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    private MemberPlanCodes() {
    }

    public static boolean isTrueLifetime(Long expireTime) {
        return expireTime == null || expireTime <= 0;
    }

    /**
     * 按开通/剩余天数映射套餐码。1–6 天用 dN，避免误标成七天会员。
     */
    public static String forDays(int days) {
        if (days <= 0) {
            return LIFETIME;
        }
        if (days >= 365) {
            return YEAR;
        }
        if (days >= 90) {
            return QUARTER;
        }
        if (days >= 30) {
            return MONTH;
        }
        if (days >= 7) {
            return WEEK;
        }
        return "d" + days;
    }

    public static boolean isDayCode(String code) {
        return code != null && code.matches("d\\d+");
    }

    /** 短期/商城/空套餐码可被按天开通覆盖；月季年永久不覆盖。 */
    public static boolean canOverwriteByDays(String code) {
        return StringUtils.isBlank(code)
                || LIFETIME.equals(code)
                || WEEK.equals(code)
                || MALL.equals(code)
                || isDayCode(code);
    }

    public static int remainDays(Long expireTime) {
        if (isTrueLifetime(expireTime)) {
            return 0;
        }
        long ms = expireTime - System.currentTimeMillis();
        if (ms <= 0) {
            return 0;
        }
        return (int) Math.ceil(ms / (double) DAY_MS);
    }

    public static String displayName(String code) {
        if (isDayCode(code)) {
            try {
                int days = Integer.parseInt(code.substring(1));
                return days + "天体验会员";
            } catch (NumberFormatException ignored) {
                return "体验会员";
            }
        }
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
        if (StringUtils.isBlank(code) || MALL.equals(code)) {
            return "会员";
        }
        return code;
    }

    /**
     * 有到期日时不能再叫永久。历史脏数据（lifetime/week 误标）按剩余天数展示。
     */
    public static String displayName(String code, Long expireTime) {
        if (isTrueLifetime(expireTime)) {
            if (LIFETIME.equals(code) || StringUtils.isBlank(code)) {
                return "永久会员";
            }
            return displayName(code);
        }
        if (LIFETIME.equals(code) || MALL.equals(code) || StringUtils.isBlank(code)) {
            return nameByRemainDays(expireTime);
        }
        if (WEEK.equals(code)) {
            int remain = remainDays(expireTime);
            // 历史：2/3 天体验被写成 week，按剩余天数纠正文案
            if (remain > 0 && remain < 7) {
                return remain + "天体验会员";
            }
            return "七天会员";
        }
        if (isDayCode(code)) {
            return displayName(code);
        }
        String name = displayName(code);
        return StringUtils.isBlank(name) ? "会员" : name;
    }

    public static String nameByRemainDays(Long expireTime) {
        int days = remainDays(expireTime);
        if (days <= 0) {
            return "会员";
        }
        if (days >= 365) {
            return "年会员";
        }
        if (days >= 90) {
            return "季会员";
        }
        if (days >= 30) {
            return "月会员";
        }
        if (days >= 7) {
            return "七天会员";
        }
        return days + "天体验会员";
    }
}
