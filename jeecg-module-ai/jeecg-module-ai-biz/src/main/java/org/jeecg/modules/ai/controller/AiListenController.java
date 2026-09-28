package org.jeecg.modules.ai.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiListenMatchRequest;
import org.jeecg.modules.ai.api.dto.AiListenMatchVo;
import org.jeecg.modules.ai.api.dto.AiListenSessionRequest;
import org.jeecg.modules.ai.api.dto.AiListenTurnRequest;
import org.jeecg.modules.ai.entity.CoAiChatSession;
import org.jeecg.modules.ai.service.AiListenAnswerService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;

/**
 * AI 辅助面试。和模拟面试 {@code /api/ai/interview} 分开：只收面试官原话，返回候选人答法。
 */
@Tag(name = "码上Offer-AI辅助面试")
@RestController
@RequestMapping("/api/ai/listen")
@RequiredArgsConstructor
public class AiListenController {

    private final AiListenAnswerService listenAnswerService;

    @AutoLog(value = "App AI辅助面试-开会话")
    @Operation(summary = "AI辅助面试-开会话")
    @PostMapping("/session")
    public Result<CoAiChatSession> session(@RequestBody AiListenSessionRequest request, HttpServletRequest httpRequest) {
        return listenAnswerService.openSession(request, httpRequest);
    }

    @AutoLog(value = "App AI辅助面试-题库匹配")
    @Operation(summary = "AI辅助面试-题库匹配")
    @PostMapping("/match")
    public Result<AiListenMatchVo> match(@RequestBody AiListenMatchRequest request) {
        return listenAnswerService.match(request);
    }

    @AutoLog(value = "App AI辅助面试-答法")
    @Operation(summary = "AI辅助面试-流式答法")
    @PostMapping(value = "/turn", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AiChatChunk> turn(@RequestBody AiListenTurnRequest request, HttpServletRequest httpRequest,
                                  HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, no-transform");
        response.setHeader(HttpHeaders.CONNECTION, "keep-alive");
        response.setHeader(HttpHeaders.CONTENT_ENCODING, "identity");
        response.setHeader("X-Accel-Buffering", "no");
        response.setBufferSize(1);
        return listenAnswerService.streamTurn(request, httpRequest);
    }
}
