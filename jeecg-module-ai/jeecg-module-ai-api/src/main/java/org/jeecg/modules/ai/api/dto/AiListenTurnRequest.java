package org.jeecg.modules.ai.api.dto;

import lombok.Data;

/**
 * 一道面试官问题。questionText 只表示面试官原话，不表示候选人的作答。
 */
@Data
public class AiListenTurnRequest {

    private String sessionId;
    private String userId;
    private String turnId;
    private Integer seq;
    private String questionText;
    /** true 时忽略题库原文，重新生成一种说法 */
    private Boolean forceLlm;
    private String resumePreview;
    private String userDevice;
}
