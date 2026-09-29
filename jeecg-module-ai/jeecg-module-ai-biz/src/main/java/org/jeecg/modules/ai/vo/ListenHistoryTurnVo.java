package org.jeecg.modules.ai.vo;

import lombok.Data;

@Data
public class ListenHistoryTurnVo {
    private String id;
    private String turnId;
    private Integer seq;
    private String questionText;
    private String answerText;
    private String audioUrl;
    private Integer audioMs;
    private String createTime;
}
