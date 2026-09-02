package org.jeecg.modules.forum.util;

import cn.hutool.core.util.IdUtil;

public final class ForumIds {
    private ForumIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
