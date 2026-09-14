package org.jeecg.modules.cs.util;

import cn.hutool.core.util.IdUtil;

public final class CsIds {
    private CsIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
