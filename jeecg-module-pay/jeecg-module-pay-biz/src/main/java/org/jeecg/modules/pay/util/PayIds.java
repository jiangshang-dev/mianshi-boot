package org.jeecg.modules.pay.util;

import cn.hutool.core.util.IdUtil;

public final class PayIds {

    private PayIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
