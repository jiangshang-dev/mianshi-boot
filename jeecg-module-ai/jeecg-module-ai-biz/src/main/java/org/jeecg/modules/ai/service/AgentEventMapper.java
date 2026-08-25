package org.jeecg.modules.ai.service;

import io.agentscope.core.event.AgentResultEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.event.ThinkingBlockDeltaEvent;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.api.dto.AiChatChunk;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Agent 事件转 SSE chunk。
 * 禁止用 Flux.handle + 两次 sink.next：SynchronousSink 一次只能发一条，会报 Cannot emit more than one data。
 */
final class AgentEventMapper {

    private AgentEventMapper() {
    }

    static List<AiChatChunk> map(
            Object event,
            String sessionId,
            long createdAt,
            StringBuilder acc,
            StringBuilder preview,
            AtomicBoolean hadThink,
            AtomicBoolean thinkClosed) {
        List<AiChatChunk> out = new ArrayList<>(2);
        if (event instanceof ThinkingBlockDeltaEvent thinkingEvent) {
            String delta = thinkingEvent.getDelta();
            if (StringUtils.isNotBlank(delta)) {
                hadThink.set(true);
                preview.append(delta);
                out.add(AiChatChunk.think(sessionId, delta, acc.toString(), preview.toString(), createdAt));
            }
            return out;
        }
        if (event instanceof TextBlockDeltaEvent textEvent) {
            String delta = textEvent.getDelta();
            if (StringUtils.isNotBlank(delta)) {
                appendText(out, sessionId, createdAt, acc, preview, hadThink, thinkClosed, delta);
            }
            return out;
        }
        if (event instanceof AgentResultEvent resultEvent && acc.isEmpty()) {
            String text = resultEvent.getResult() != null
                    ? resultEvent.getResult().getTextContent()
                    : null;
            if (StringUtils.isNotBlank(text)) {
                appendText(out, sessionId, createdAt, acc, preview, hadThink, thinkClosed, text);
            }
        }
        return out;
    }

    private static void appendText(
            List<AiChatChunk> out,
            String sessionId,
            long createdAt,
            StringBuilder acc,
            StringBuilder preview,
            AtomicBoolean hadThink,
            AtomicBoolean thinkClosed,
            String delta) {
        if (hadThink.get() && thinkClosed.compareAndSet(false, true)) {
            out.add(AiChatChunk.thinkEnd(sessionId, acc.toString(), preview.toString(), createdAt));
        }
        acc.append(delta);
        out.add(AiChatChunk.delta(sessionId, delta, acc.toString(), preview.toString(), createdAt));
    }
}
