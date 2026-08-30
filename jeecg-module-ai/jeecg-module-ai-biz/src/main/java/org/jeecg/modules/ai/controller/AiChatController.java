package org.jeecg.modules.ai.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiChatRequest;
import org.jeecg.modules.ai.api.dto.AiInterviewRequest;
import org.jeecg.modules.ai.service.AiChatService;
import org.jeecg.modules.ai.service.AiInterviewService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;
    private final AiInterviewService aiInterviewService;

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AiChatChunk> chat(@RequestBody AiChatRequest request, HttpServletRequest httpRequest,
                                 HttpServletResponse response) {
        prepareSse(response);
        return aiChatService.streamChat(request, httpRequest);
    }

    @PostMapping(value = "/interview", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<AiChatChunk> interview(@RequestBody AiInterviewRequest request, HttpServletRequest httpRequest,
                                      HttpServletResponse response) {
        prepareSse(response);
        return aiInterviewService.streamInterview(request, httpRequest);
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
}
