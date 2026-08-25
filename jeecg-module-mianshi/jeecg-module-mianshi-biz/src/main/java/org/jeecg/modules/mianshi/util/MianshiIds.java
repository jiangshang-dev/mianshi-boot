package org.jeecg.modules.mianshi.util;

import cn.hutool.core.util.IdUtil;
import org.apache.commons.lang3.StringUtils;

public final class MianshiIds {

    private MianshiIds() {
    }

    public static String snowflake() {
        return IdUtil.getSnowflakeNextIdStr();
    }

    public static boolean isNumericId(String id) {
        return StringUtils.isNotBlank(id) && id.chars().allMatch(Character::isDigit);
    }
}
