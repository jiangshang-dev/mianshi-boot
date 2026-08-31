package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class QuestionReportSubmitRequest {

    private String userId;
    private String questionId;
    private String questionTitle;
    private String reportType;
    private String content;
    private String contact;
}
