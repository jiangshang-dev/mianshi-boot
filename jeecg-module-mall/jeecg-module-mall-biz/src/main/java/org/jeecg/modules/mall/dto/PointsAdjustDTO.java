package org.jeecg.modules.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台积分调账")
public class PointsAdjustDTO {
    private Long userId;
    private Integer amount;
    private String remark;
}
