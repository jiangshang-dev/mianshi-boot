package org.jeecg.modules.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "商城积分余额")
public class MallMeVO {
    private long points;
    private long userId;
    private boolean member;
}
