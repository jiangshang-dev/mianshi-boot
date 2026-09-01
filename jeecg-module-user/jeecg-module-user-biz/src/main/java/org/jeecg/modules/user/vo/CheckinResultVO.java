package org.jeecg.modules.user.vo;

import lombok.Data;

@Data
public class CheckinResultVO {
    private int points;
    private int awarded;
    private int streak;
    private int cycleDay;
    private boolean already;
}
