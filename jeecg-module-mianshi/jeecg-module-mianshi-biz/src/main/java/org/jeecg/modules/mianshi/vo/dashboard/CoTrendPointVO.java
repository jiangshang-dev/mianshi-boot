package org.jeecg.modules.mianshi.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "趋势点")
public class CoTrendPointVO {
    private String date;
    private Long count;
}
