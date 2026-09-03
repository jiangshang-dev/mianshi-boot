package org.jeecg.modules.mianshi.constant;

/**
 * 码上 Offer Redis key。多词用冒号分段。
 */
public final class MianshiRedisKey {

    private MianshiRedisKey() {
    }

    /** App 首页分类分区 */
    public static final String APP_CATEGORY_GROUPS = "mianshi:app:category:groups";

    /** 首页分类缓存秒数 */
    public static final long APP_CATEGORY_GROUPS_TTL = 3600L;
}
