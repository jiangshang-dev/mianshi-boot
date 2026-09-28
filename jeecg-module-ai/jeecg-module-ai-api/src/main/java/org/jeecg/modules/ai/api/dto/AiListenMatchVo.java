package org.jeecg.modules.ai.api.dto;

import lombok.Data;

@Data
public class AiListenMatchVo {

    private boolean hit;
    private String questionId;
    private String title;
    private String interviewAnswer;
    private String content;
    private double score;
}
