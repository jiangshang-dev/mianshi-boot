package org.jeecg.modules.mianshi.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "工作台数据")
public class CoWorkbenchVO {
    private Long todoTotal;
    private Long todayActive;
    private Long totalUsers;
    private List<CoTodoItemVO> todos;
    private List<CoActivityItemVO> activities;
}
