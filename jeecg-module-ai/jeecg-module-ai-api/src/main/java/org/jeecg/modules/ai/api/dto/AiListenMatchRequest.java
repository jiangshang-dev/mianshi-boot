package org.jeecg.modules.ai.api.dto;

import lombok.Data;

/** 用面试官原话去题库找可照着说的答法。 */
@Data
public class AiListenMatchRequest {

    private String userId;
    private String sessionId;
    private String text;
}
