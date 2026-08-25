package org.jeecg.modules.mianshi.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "工作台待办")
public class CoTodoItemVO {
    private String title;
    private String desc;
    private Long count;
    private String route;
    private String icon;
    private String color;
}
