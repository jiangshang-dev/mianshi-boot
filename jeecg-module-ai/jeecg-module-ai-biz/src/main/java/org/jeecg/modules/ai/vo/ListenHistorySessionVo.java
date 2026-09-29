package org.jeecg.modules.ai.vo;

import lombok.Data;

@Data
public class ListenHistorySessionVo {
    private String sessionId;
    private String title;
    private Integer turnCount;
    private String createTime;
}
