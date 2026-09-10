package org.jeecg.modules.book.util;

import cn.hutool.core.util.IdUtil;

public final class BookIds {

    private BookIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
