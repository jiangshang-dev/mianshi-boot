package org.jeecg.modules.user.util;

import cn.hutool.core.util.IdUtil;

public final class UserIds {

    private UserIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
