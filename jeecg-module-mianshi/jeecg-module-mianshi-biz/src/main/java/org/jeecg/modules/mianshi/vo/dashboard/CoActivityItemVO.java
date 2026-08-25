package org.jeecg.modules.mianshi.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "工作台动态")
public class CoActivityItemVO {
    private String name;
    private String desc;
    private String date;
    private Long time;
    private String avatar;
}
