package org.jeecg.modules.ai.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiChatRequest;
import org.jeecg.modules.ai.api.dto.AiInterviewRequest;
import org.jeecg.modules.ai.api.dto.AiPolishRequest;
import org.jeecg.modules.ai.service.AiChatService;
import org.jeecg.modules.ai.service.AiInterviewService;
import org.jeecg.modules.ai.service.AiPolishService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;

@Slf4j
@Tag(name = "码上Offer-AI对话")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;
    private final AiInterviewService aiInterviewService;
    private final AiPolishService aiPolishService;

    @AutoLog(value = "App题目讲解-流式对话")

    @Operation(summary = "题目讲解-流式对话")
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AiChatChunk> chat(@RequestBody AiChatRequest request, HttpServletRequest httpRequest, HttpServletResponse response) {
        prepareSse(response);
        return aiChatService.streamChat(request, httpRequest);
    }

    @AutoLog(value = "App模拟面试-流式对话")

    @Operation(summary = "模拟面试-流式对话")
    @PostMapping(value = "/interview", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AiChatChunk> interview(@RequestBody AiInterviewRequest request, HttpServletRequest httpRequest,
                                      HttpServletResponse response) {
        prepareSse(response);
        return aiInterviewService.streamInterview(request, httpRequest);
    }

    /**
     * 管理端题库润色。事件类型与 /interview 相同：think_start / think_delta / think_end / delta / done / error。
     */
    @AutoLog(value = "App题库答案-流式润色")
    @Operation(summary = "题库答案-流式润色")
    @PostMapping(value = "/polish", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AiChatChunk> polish(@RequestBody AiPolishRequest request, HttpServletRequest httpRequest,
                                    HttpServletResponse response) {
        prepareSse(response);
        if (request != null && StringUtils.isBlank(request.getUserId())) {
            request.setUserId(currentUsername());
        }
        log.info("AI润色请求 field={} title={} len={}",
                request == null ? "" : request.getFieldType(),
                request == null ? "" : StringUtils.abbreviate(request.getTitle(), 40),
                request == null ? 0 : StringUtils.length(request.getContent()));
        return aiPolishService.streamPolish(request, httpRequest);
    }

    private static void prepareSse(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, no-transform");
        response.setHeader(HttpHeaders.CONNECTION, "keep-alive");
        response.setHeader(HttpHeaders.CONTENT_ENCODING, "identity");
        response.setHeader("X-Accel-Buffering", "no");
        response.setBufferSize(1);
    }

    private static String currentUsername() {
        try {
            Object principal = SecurityUtils.getSubject().getPrincipal();
            if (principal instanceof LoginUser user && StringUtils.isNotBlank(user.getUsername())) {
                return user.getUsername();
            }
        } catch (Exception ignore) {
            // /api/ai 是 anon，没有登录态时用 admin
        }
        return "admin";
    }
}
