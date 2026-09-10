package org.jeecg.modules.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "商城积分余额")
public class MallMeVO {
    /** 用 int，避免全局 Long→字符串序列化后 App 把积分解析成 0 */
    private int points;
    private long userId;
    private boolean member;
}
