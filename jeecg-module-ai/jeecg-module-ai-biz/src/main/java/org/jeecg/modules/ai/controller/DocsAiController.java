package org.jeecg.modules.ai.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.modules.ai.dto.DocsAiRequest;
import org.jeecg.modules.ai.service.DocsAiService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 云文档 AI：/agent/docs/** → jeecg-agent。
 */
@Tag(name = "云文档AI")
@RestController
@RequestMapping("/agent/docs")
public class DocsAiController {

    @Resource
    private DocsAiService docsAiService;

    @Operation(summary = "润色/帮写/对话/建表（SSE）")
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestHeader("Authorization") String authorization,
                             @Validated @RequestBody DocsAiRequest request) {
        return docsAiService.stream(authorization, request);
    }
}
