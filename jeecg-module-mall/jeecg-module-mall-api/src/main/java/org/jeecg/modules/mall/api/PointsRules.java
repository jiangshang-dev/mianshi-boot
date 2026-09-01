package org.jeecg.modules.mall.api;

/**
 * 积分规则默认值。后台套餐 bonus_points 优先，缺省走这里。
 */
public final class PointsRules {

    private PointsRules() {
    }

    public static final int STUDY_BUCKET_MINUTES = 10;
    public static final int STUDY_POINTS_PER_BUCKET = 5;
    public static final int STUDY_MAX_BUCKETS = 6;

    public static int checkinPoints(int cycleDay) {
        int day = cycleDay < 1 ? 1 : ((cycleDay - 1) % 7) + 1;
        switch (day) {
            case 1:
                return 10;
            case 2:
                return 15;
            case 3:
                return 20;
            case 4:
                return 30;
            case 5:
                return 40;
            case 6:
                return 50;
            default:
                return 80;
        }
    }

    public static int cycleDay(int streak) {
        if (streak <= 0) {
            return 1;
        }
        return ((streak - 1) % 7) + 1;
    }

    public static int memberBonus(String code) {
        if (code == null) {
            return 0;
        }
        switch (code) {
            case "lifetime":
                return 5000;
            case "year":
                return 1500;
            case "quarter":
                return 350;
            case "month":
                return 100;
            default:
                return 50;
        }
    }
}
