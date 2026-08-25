package org.jeecg.modules.ai.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SSE 流式事件，对齐 ruankao-back EssayGuideStreamEvent。
 * type: think_start / think_delta / think_end / delta / done / error
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiChatChunk {

    private String type;
    private String delta;
    private String markdown;
    private String thinking;
    private String sessionId;
    private Long createdAt;

    public static AiChatChunk thinkStart(String sessionId, long createdAt) {
        return new AiChatChunk("think_start", "", "", "", sessionId, createdAt);
    }

    public static AiChatChunk think(String sessionId, String delta, String markdown, String thinking, long createdAt) {
        return new AiChatChunk("think_delta", delta, markdown, thinking, sessionId, createdAt);
    }

    public static AiChatChunk thinkEnd(String sessionId, String markdown, String thinking, long createdAt) {
        return new AiChatChunk("think_end", "", markdown, thinking, sessionId, createdAt);
    }

    public static AiChatChunk delta(String sessionId, String delta, String markdown, String thinking, long createdAt) {
        return new AiChatChunk("delta", delta, markdown, thinking, sessionId, createdAt);
    }

    public static AiChatChunk done(String sessionId, String markdown, String thinking, long createdAt) {
        return new AiChatChunk("done", "", markdown, thinking, sessionId, createdAt);
    }

    public static AiChatChunk error(String sessionId, String message, String markdown, String thinking, long createdAt) {
        return new AiChatChunk("error", message, markdown, thinking, sessionId, createdAt);
    }
}
