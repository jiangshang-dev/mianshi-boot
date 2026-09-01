package org.jeecg.modules.user.vo;

import lombok.Data;

@Data
public class CheckinDayVO {
    private int day;
    private int points;
    private boolean reached;
}
