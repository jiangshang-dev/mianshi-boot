package org.jeecg.modules.forum.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class ForumSettingVo {
    @Schema(description = "发主帖奖励积分")
    private int postPoints = 3;
}
