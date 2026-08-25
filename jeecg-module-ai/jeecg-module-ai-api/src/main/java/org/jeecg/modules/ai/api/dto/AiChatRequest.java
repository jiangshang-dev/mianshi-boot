package org.jeecg.modules.ai.api.dto;

import lombok.Data;

@Data
public class AiChatRequest {

    private String questionId;
    private String title;
    private String message;
    private String sessionId;
    private String userId;
}
