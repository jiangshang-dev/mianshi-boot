package org.jeecg.modules.blog.util;

import cn.hutool.core.util.IdUtil;

public final class BlogIds {

    private BlogIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
