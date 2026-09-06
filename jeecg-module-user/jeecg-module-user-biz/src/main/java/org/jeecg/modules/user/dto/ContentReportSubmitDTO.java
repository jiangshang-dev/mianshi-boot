package org.jeecg.modules.user.dto;

import lombok.Data;

@Data
public class ContentReportSubmitDTO {
    private String targetType;
    private String targetId;
    private String targetTitle;
    private String reportType;
    private String content;
}
