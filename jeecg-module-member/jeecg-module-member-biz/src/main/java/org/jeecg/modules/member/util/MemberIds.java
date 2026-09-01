package org.jeecg.modules.member.util;

import cn.hutool.core.util.IdUtil;

public final class MemberIds {

    private MemberIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }
}
