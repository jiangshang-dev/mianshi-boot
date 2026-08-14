package org.jeecg.modules.ai.service;

import com.alibaba.fastjson.JSONObject;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.event.AgentEventType;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.message.UserMessage;
import io.agentscope.core.model.Model;
import io.agentscope.core.tool.Toolkit;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.ai.api.IAiUserResolver;
import org.jeecg.modules.ai.config.AiAsyncExecutorConfig;
import org.jeecg.modules.ai.config.CloudDocsPromptProperties;
import org.jeecg.modules.ai.dto.AiChatDTO;
import org.jeecg.modules.ai.dto.DocsAiRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;

/**
 * 云文档 AI：
 * <ul>
 *   <li>polish / write / bitable_build：无记忆、无压缩，独立 ReActAgent + SSE</li>
 *   <li>chat：复用 SupportAiChatService（HarnessAgent + Redis 会话）</li>
 * </ul>
 */
@Slf4j
@Service
public class DocsAiService {

    private final Model chatModel;
    private final CloudDocsPromptProperties promptProperties;
    private final SupportAiChatService supportAiChatService;
    private final IAiUserResolver userResolver;
    private final Executor aiChatExecutor;

    public DocsAiService(
            Model chatModel,
            CloudDocsPromptProperties promptProperties,
            SupportAiChatService supportAiChatService,
            IAiUserResolver userResolver,
            @Qualifier(AiAsyncExecutorConfig.AI_CHAT_EXECUTOR) Executor aiChatExecutor) {
        this.chatModel = chatModel;
        this.promptProperties = promptProperties;
        this.supportAiChatService = supportAiChatService;
        this.userResolver = userResolver;
        this.aiChatExecutor = aiChatExecutor;
    }

    public SseEmitter stream(String authorization, DocsAiRequest req) {
        String scene = req.getScene();
        if ("chat".equalsIgnoreCase(scene)) {
            AiChatDTO dto = new AiChatDTO();
            dto.setContent(buildChatUserContent(req));
            dto.setSessionId(req.getSessionId());
            dto.setSource("docs_chat");
            return supportAiChatService.chatStream(authorization, dto);
        }
        // 无记忆场景
        userResolver.resolveUserId(authorization);
        SseEmitter emitter = new SseEmitter(300_000L);
        aiChatExecutor.execute(() -> runEphemeral(emitter, req));
        return emitter;
    }

    private void runEphemeral(SseEmitter emitter, DocsAiRequest req) {
        try {
            String sys = resolvePrompt(req.getScene());
            String userText = buildEphemeralUserContent(req);
            // 无 Toolkit / 无 stateStore / 无 compaction —— 每次独立 Agent
            ReActAgent agent = ReActAgent.builder()
                    .name("docs-" + req.getScene())
                    .sysPrompt(sys)
                    .model(chatModel)
                    .toolkit(new Toolkit())
                    .build();

            StringBuilder full = new StringBuilder();
            agent.streamEvents(new UserMessage(userText))
                    .doOnNext(event -> {
                        if (event.getType() == AgentEventType.TEXT_BLOCK_DELTA) {
                            String delta = ((TextBlockDeltaEvent) event).getDelta();
                            if (delta != null) {
                                full.append(delta);
                                try {
                                    send(emitter, "MESSAGE", delta);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                        }
                    })
                    .blockLast();
            JSONObject meta = new JSONObject();
            meta.put("scene", req.getScene());
            meta.put("finished", true);
            meta.put("length", full.length());
            send(emitter, "APP_META", meta.toJSONString());
            emitter.complete();
        } catch (Exception e) {
            log.error("docs ai ephemeral failed", e);
            try {
                send(emitter, "APP_ERROR", e.getMessage());
                emitter.completeWithError(e);
            } catch (Exception ignored) {
            }
        }
    }

    private String resolvePrompt(String scene) {
        String p = switch (scene == null ? "" : scene.toLowerCase()) {
            case "polish" -> promptProperties.getPolish();
            case "write" -> promptProperties.getWrite();
            case "bitable_build" -> promptProperties.getBitable();
            default -> promptProperties.getChat();
        };
        if (oConvertUtils.isNotEmpty(p)) {
            return p;
        }
        if (!promptProperties.isUseSampleFallback()) {
            return "你是云文档助手。";
        }
        String file = switch (scene == null ? "" : scene.toLowerCase()) {
            case "polish" -> "prompts/cloud-docs-prompt-polish.txt";
            case "write" -> "prompts/cloud-docs-prompt-write.txt";
            case "bitable_build" -> "prompts/cloud-docs-prompt-bitable.txt";
            default -> "prompts/cloud-docs-prompt-chat.txt";
        };
        try {
            ClassPathResource res = new ClassPathResource(file);
            if (res.exists()) {
                return StreamUtils.copyToString(res.getInputStream(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            log.warn("load sample prompt failed {}", file);
        }
        return "你是云文档助手，请直接输出结果。";
    }

    private String buildEphemeralUserContent(DocsAiRequest req) {
        StringBuilder sb = new StringBuilder();
        if (oConvertUtils.isNotEmpty(req.getContext())) {
            sb.append("【上下文】\n").append(req.getContext()).append("\n\n");
        }
        sb.append("【用户输入】\n").append(req.getContent());
        return sb.toString();
    }

    private String buildChatUserContent(DocsAiRequest req) {
        if (oConvertUtils.isEmpty(req.getContext())) {
            return req.getContent();
        }
        return "【文档摘录】\n" + req.getContext() + "\n\n【问题】\n" + req.getContent();
    }

    private void send(SseEmitter emitter, String event, String data) throws Exception {
        emitter.send(SseEmitter.event().name(event).data(data, MediaType.TEXT_PLAIN));
    }
}
