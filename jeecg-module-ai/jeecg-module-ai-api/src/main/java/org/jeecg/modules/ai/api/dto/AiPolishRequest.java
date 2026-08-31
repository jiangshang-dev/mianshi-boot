package org.jeecg.modules.ai.api.dto;

import lombok.Data;

/**
 * 管理端题库答案润色。与面试 {@link AiInterviewRequest}、讲解 {@link AiChatRequest} 分离，
 * 避免共用系统提示词。
 */
@Data
public class AiPolishRequest {

    /** content=标准答案；interviewAnswer=面试口述 */
    private String fieldType;
    private String title;
    private String categoryName;
    /** 待润色原文，Markdown */
    private String content;
    private String questionId;
    private String userId;
    private String userDevice;
}
