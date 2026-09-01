package org.jeecg.modules.mall.util;

import cn.hutool.core.util.IdUtil;

public final class MallIds {

    private MallIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
