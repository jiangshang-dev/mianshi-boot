package org.jeecg.modules.ai.service;

import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.harness.agent.HarnessAgent;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiPolishRequest;
import org.jeecg.modules.ai.config.AgentScopeProperties;
import org.jeecg.modules.ai.config.PromptLoader;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 题库答案润色：独立系统提示词，Flux 事件与面试/讲解相同。
 * 不写 co_ai_chat_session，避免污染 App 面试会话列表。
 */
@Slf4j
@Service
public class AiPolishService {

    private static final int MAX_CONTENT = 12000;
    private static final int POLISH_MAX_TOKENS = 4096;

    private final AgentScopeProperties properties;
    private final PromptLoader promptLoader;
    private final AgentStateStore agentStateStore;
    private final AliyunContentModerationService moderationService;
    private final Path harnessWorkspace;

    public AiPolishService(AgentScopeProperties properties,
                           PromptLoader promptLoader,
                           AgentStateStore agentStateStore,
                           AliyunContentModerationService moderationService) {
        this.properties = properties;
        this.promptLoader = promptLoader;
        this.agentStateStore = agentStateStore;
        this.moderationService = moderationService;
        this.harnessWorkspace = Path.of(System.getProperty("java.io.tmpdir"), "mianshi-polish-harness");
        try {
            Files.createDirectories(this.harnessWorkspace);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建润色 HarnessAgent 工作目录: " + this.harnessWorkspace, e);
        }
    }

    public Flux<AiChatChunk> streamPolish(AiPolishRequest request, HttpServletRequest httpRequest) {
        if (request == null || StringUtils.isBlank(request.getContent())) {
            return Flux.just(AiChatChunk.error(null, "没有可润色的正文", "", "", System.currentTimeMillis()));
        }
        if (!properties.isApiKeyConfigured()) {
            return Flux.just(AiChatChunk.error(null, "AI 服务未配置，请设置环境变量 LLM_API_KEY", "", "", System.currentTimeMillis()));
        }
        String content = StringUtils.abbreviate(request.getContent().trim(), MAX_CONTENT);
        ModerationResult moderate = moderationService.moderate(content);
        if (moderate.isReject()) {
            return Flux.just(AiChatChunk.error(null, "正文未通过审核，无法润色", "", "", System.currentTimeMillis()));
        }

        String fieldType = normalizeField(request.getFieldType());
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        String userId = StringUtils.defaultIfBlank(request.getUserId(), "admin");
        long createdAt = System.currentTimeMillis();
        log.info("AI润色开始 session={} field={} title={} len={}", sessionId, fieldType, StringUtils.abbreviate(request.getTitle(), 40), content.length());

        String sys = promptLoader.load(properties.getPolishSysPrompt());
        Msg userMsg = Msg.builder()
                .role(MsgRole.USER)
                .textContent(buildUserPrompt(request, fieldType, content))
                .build();

        StringBuilder acc = new StringBuilder();
        StringBuilder preview = new StringBuilder();
        AtomicBoolean hadThink = new AtomicBoolean(false);
        AtomicBoolean thinkClosed = new AtomicBoolean(false);

        HarnessAgent agent = buildPolishHarness(sys);
        RuntimeContext runtimeContext = RuntimeContext.builder()
                .sessionId(sessionId)
                .userId(userId)
                .build();

        Flux<AiChatChunk> deltas = agent.streamEvents(userMsg, runtimeContext)
                .subscribeOn(Schedulers.boundedElastic())
                .doOnCancel(() -> log.info("AI润色已取消 session={}", sessionId))
                .concatMap(event -> Flux.fromIterable(
                        AgentEventMapper.map(event, sessionId, createdAt, acc, preview, hadThink, thinkClosed)));

        return Flux.concat(
                        Flux.just(AiChatChunk.thinkStart(sessionId, createdAt)),
                        deltas
                )
                .concatWith(Mono.fromSupplier(() -> {
                    String markdown = acc.toString().trim();
                    log.info("AI润色完成 session={} outLen={}", sessionId, markdown.length());
                    return AiChatChunk.done(sessionId, markdown, preview.toString().trim(), createdAt);
                }))
                .timeout(Duration.ofSeconds(Math.max(30, properties.getTimeoutSeconds())))
                .onErrorResume(e -> {
                    log.error("AI润色失败 session={}", sessionId, e);
                    String markdown = acc.toString().trim();
                    String msg = e.getMessage() == null ? "AI 润色失败" : e.getMessage();
                    return Flux.just(AiChatChunk.error(sessionId, msg, markdown, preview.toString().trim(), createdAt));
                });
    }

    private HarnessAgent buildPolishHarness(String sysPrompt) {
        AgentScopeProperties.Llm llm = properties.getLlm();
        OpenAIChatModel model = OpenAIChatModel.builder()
                .apiKey(llm.getApiKey())
                .baseUrl(trimTrailingSlash(llm.getBaseUrl()))
                .modelName(llm.getModelName())
                .stream(true)
                .generateOptions(GenerateOptions.builder()
                        .temperature(0.3)
                        .maxTokens(POLISH_MAX_TOKENS)
                        .additionalBodyParams(
                                Map.of("chat_template_kwargs", Map.of("enable_thinking", false))
                        )
                        .build())
                .build();

        String agentName = StringUtils.defaultIfBlank(properties.getPolishAgentName(), "mianshi-answer-polish");
        return HarnessAgent.builder()
                .name(agentName)
                .sysPrompt(sysPrompt)
                .model(model)
                .workspace(harnessWorkspace)
                .stateStore(agentStateStore)
                .maxIters(1)
                .generateOptions(GenerateOptions.builder().build())
                .toolkit(new Toolkit())
                .disableFilesystemTools()
                .disableShellTool()
                .disableWorkspaceContext()
                .disableMemoryTools()
                .disableMemoryHooks()
                .disableSubagents()
                .disableDynamicSubagents()
                .disableToolsConfig()
                .disableDynamicSkills()
                .disableDefaultWorkspaceSkills()
                .disableCompaction()
                .disableToolResultEviction()
                .disableAtPathExpansion()
                .skillsEnabled(false)
                .build();
    }

    private static String buildUserPrompt(AiPolishRequest request, String fieldType, String content) {
        String fieldLabel = "interviewAnswer".equals(fieldType) ? "面试回答（口述版）" : "标准答案";
        StringBuilder sb = new StringBuilder();
        sb.append("【润色字段】").append(fieldLabel);
        sb.append("\n【题目标题】").append(StringUtils.defaultIfBlank(request.getTitle(), "未填写"));
        sb.append("\n【分类】").append(StringUtils.defaultIfBlank(request.getCategoryName(), "未填写"));
        sb.append("\n\n请润色下面这段原文，只输出润色后的 Markdown：\n\n");
        sb.append(content);
        return sb.toString();
    }

    private static String normalizeField(String fieldType) {
        if ("interviewAnswer".equals(fieldType)) {
            return "interviewAnswer";
        }
        return "content";
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
