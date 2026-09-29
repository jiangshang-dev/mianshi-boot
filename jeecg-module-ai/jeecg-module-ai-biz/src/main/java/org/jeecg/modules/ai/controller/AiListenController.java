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
import org.jeecg.modules.ai.service.ListenRecordService;
import org.jeecg.modules.ai.vo.ListenHistorySessionVo;
import org.jeecg.modules.ai.vo.ListenHistoryTurnVo;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * AI 辅助面试。和模拟面试 {@code /api/ai/interview} 分开：只收面试官原话，返回候选人答法。
 */
@Tag(name = "码上Offer-AI辅助面试")
@RestController
@RequestMapping("/api/ai/listen")
@RequiredArgsConstructor
public class AiListenController {

    private final AiListenAnswerService listenAnswerService;
    private final ListenRecordService listenRecordService;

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

    @Operation(summary = "AI辅助面试-回看列表")
    @GetMapping("/history")
    public Result<List<ListenHistorySessionVo>> history(@RequestParam String userId) {
        if (userId == null || userId.isBlank()) {
            return Result.error("请先登录");
        }
        return Result.OK(listenRecordService.sessions(userId));
    }

    @Operation(summary = "AI辅助面试-回看详情")
    @GetMapping("/history/{sessionId}")
    public Result<List<ListenHistoryTurnVo>> historyDetail(@PathVariable String sessionId,
                                                           @RequestParam String userId) {
        if (userId == null || userId.isBlank()) {
            return Result.error("请先登录");
        }
        return Result.OK(listenRecordService.turns(userId, sessionId));
    }

    @Operation(summary = "AI辅助面试-上传面试官原声")
    @PostMapping(value = "/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<String> audio(@RequestParam("userId") String userId,
                                @RequestParam("turnId") String turnId,
                                @RequestParam("file") MultipartFile file) {
        return listenRecordService.storeAudio(userId, turnId, file);
    }
}
