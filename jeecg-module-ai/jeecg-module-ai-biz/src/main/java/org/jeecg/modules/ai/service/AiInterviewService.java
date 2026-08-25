package org.jeecg.modules.ai.service;

import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.AgentResultEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.event.ThinkingBlockDeltaEvent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.harness.agent.HarnessAgent;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiInterviewRequest;
import org.jeecg.modules.ai.config.AgentScopeProperties;
import org.jeecg.modules.ai.config.PromptLoader;
import org.jeecg.modules.ai.entity.CoAiChatMessage;
import org.jeecg.modules.ai.entity.CoAiChatSession;
import org.jeecg.modules.ai.mapper.CoAiChatMessageMapper;
import org.jeecg.modules.ai.mapper.CoAiChatSessionMapper;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 模拟面试流式对话：独立系统提示词，与题目讲解隔离。
 */
@Slf4j
@Service
public class AiInterviewService {

    private static final String QUESTION_ID = "interview";

    private final AgentScopeProperties properties;
    private final PromptLoader promptLoader;
    private final AgentStateStore agentStateStore;
    private final CoAiChatSessionMapper sessionMapper;
    private final CoAiChatMessageMapper messageMapper;
    private final Path harnessWorkspace;

    public AiInterviewService(
            AgentScopeProperties properties,
            PromptLoader promptLoader,
            AgentStateStore agentStateStore,
            CoAiChatSessionMapper sessionMapper,
            CoAiChatMessageMapper messageMapper) {
        this.properties = properties;
        this.promptLoader = promptLoader;
        this.agentStateStore = agentStateStore;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.harnessWorkspace = Path.of(System.getProperty("java.io.tmpdir"), "mianshi-harness");
        try {
            Files.createDirectories(this.harnessWorkspace);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建 HarnessAgent 工作目录: " + this.harnessWorkspace, e);
        }
    }

    public Flux<AiChatChunk> streamInterview(AiInterviewRequest request) {
        if (request == null) {
            return Flux.just(AiChatChunk.error(null, "请求不能为空", "", "", System.currentTimeMillis()));
        }
        if (!properties.isApiKeyConfigured()) {
            return Flux.just(AiChatChunk.error(null, "AI 服务未配置，请设置环境变量 LLM_API_KEY", "", "", System.currentTimeMillis()));
        }

        String action = StringUtils.defaultIfBlank(request.getAction(),
                StringUtils.isBlank(request.getMessage()) ? "start" : "chat");
        if ("chat".equals(action) && !StringUtils.isNotBlank(request.getMessage())) {
            return Flux.just(AiChatChunk.error(null, "message 不能为空", "", "", System.currentTimeMillis()));
        }

        String title = buildTitle(request);
        CoAiChatSession session = resolveSession(request, title);
        String persistUser = persistUserText(action, request.getMessage());
        saveMessage(session.getId(), "user", persistUser);

        String sys = promptLoader.load(properties.getInterviewSysPrompt());
        Msg userMsg = Msg.builder()
                .role(MsgRole.USER)
                .textContent(buildUserPrompt(request, action))
                .build();

        String userId = StringUtils.defaultIfBlank(request.getUserId(), "anonymous");
        String sessionId = session.getId();
        long createdAt = System.currentTimeMillis();
        StringBuilder acc = new StringBuilder();
        StringBuilder preview = new StringBuilder();

        HarnessAgent agent = buildInterviewHarness(sys);
        RuntimeContext runtimeContext = RuntimeContext.builder()
                .sessionId(sessionId)
                .userId(userId)
                .build();

        AtomicBoolean hadThink = new AtomicBoolean(false);
        AtomicBoolean thinkClosed = new AtomicBoolean(false);

        Flux<AiChatChunk> deltas = agent.streamEvents(userMsg, runtimeContext)
                .subscribeOn(Schedulers.boundedElastic())
                .doOnCancel(() -> log.info("模拟面试 AI 已取消, sessionId={}", sessionId))
                .<AiChatChunk>handle((event, sink) -> {
                    if (event instanceof ThinkingBlockDeltaEvent thinkingEvent) {
                        String delta = thinkingEvent.getDelta();
                        if (!StringUtils.isNotBlank(delta)) {
                            return;
                        }
                        hadThink.set(true);
                        preview.append(delta);
                        sink.next(AiChatChunk.think(sessionId, delta, acc.toString(), preview.toString(), createdAt));
                        return;
                    }
                    if (event instanceof TextBlockDeltaEvent textEvent) {
                        String delta = textEvent.getDelta();
                        if (!StringUtils.isNotBlank(delta)) {
                            return;
                        }
                        if (hadThink.get() && thinkClosed.compareAndSet(false, true)) {
                            sink.next(AiChatChunk.thinkEnd(sessionId, acc.toString(), preview.toString(), createdAt));
                        }
                        acc.append(delta);
                        sink.next(AiChatChunk.delta(sessionId, delta, acc.toString(), preview.toString(), createdAt));
                        return;
                    }
                    if (event instanceof AgentResultEvent resultEvent && acc.isEmpty()) {
                        String text = resultEvent.getResult() != null
                                ? resultEvent.getResult().getTextContent()
                                : null;
                        if (StringUtils.isNotBlank(text)) {
                            if (hadThink.get() && thinkClosed.compareAndSet(false, true)) {
                                sink.next(AiChatChunk.thinkEnd(sessionId, "", preview.toString(), createdAt));
                            }
                            acc.append(text);
                            sink.next(AiChatChunk.delta(sessionId, text, acc.toString(), preview.toString(), createdAt));
                        }
                    }
                });

        return Flux.concat(
                        Flux.just(AiChatChunk.thinkStart(sessionId, createdAt)),
                        deltas
                )
                .concatWith(Mono.fromSupplier(() -> {
                    String markdown = acc.toString().trim();
                    persistAssistantQuietly(sessionId, markdown);
                    return AiChatChunk.done(sessionId, markdown, preview.toString().trim(), createdAt);
                }))
                .timeout(Duration.ofSeconds(Math.max(30, properties.getTimeoutSeconds())))
                .onErrorResume(e -> {
                    log.error("模拟面试 AI 流式失败, sessionId={}", sessionId, e);
                    String markdown = acc.toString().trim();
                    persistAssistantQuietly(sessionId, markdown);
                    String msg = e.getMessage() == null ? "AI 生成失败" : e.getMessage();
                    return Flux.just(AiChatChunk.error(sessionId, msg, markdown, preview.toString().trim(), createdAt));
                });
    }

    private HarnessAgent buildInterviewHarness(String sysPrompt) {
        AgentScopeProperties.Llm llm = properties.getLlm();
        OpenAIChatModel model = OpenAIChatModel.builder()
                .apiKey(llm.getApiKey())
                .baseUrl(trimTrailingSlash(llm.getBaseUrl()))
                .modelName(llm.getModelName())
                .stream(true)
                .generateOptions(GenerateOptions.builder()
                        .temperature(llm.getTemperature())
                        .maxTokens(llm.getMaxTokens())
                        .build())
                .build();

        String agentName = StringUtils.defaultIfBlank(properties.getInterviewAgentName(), "mianshi-interview-interviewer");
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

    private CoAiChatSession resolveSession(AiInterviewRequest request, String title) {
        if (StringUtils.isNotBlank(request.getSessionId())) {
            CoAiChatSession existing = sessionMapper.selectById(request.getSessionId());
            if (existing != null) {
                existing.setUpdateTime(new Date());
                sessionMapper.updateById(existing);
                return existing;
            }
        }
        CoAiChatSession session = new CoAiChatSession();
        session.setUserId(request.getUserId());
        session.setQuestionId(QUESTION_ID);
        session.setQuestionTitle(title);
        session.setCreateTime(new Date());
        session.setUpdateTime(new Date());
        sessionMapper.insert(session);
        return session;
    }

    private void saveMessage(String sessionId, String role, String content) {
        CoAiChatMessage msg = new CoAiChatMessage();
        msg.setSessionId(sessionId);
        msg.setRole(role);
        msg.setContent(StringUtils.defaultString(content));
        msg.setCreateTime(new Date());
        msg.setUpdateTime(new Date());
        messageMapper.insert(msg);
    }

    private void persistAssistantQuietly(String sessionId, String markdown) {
        try {
            saveMessage(sessionId, "assistant", markdown);
        } catch (Exception e) {
            log.warn("保存模拟面试回复失败, sessionId={}", sessionId, e);
        }
    }

    private static String persistUserText(String action, String message) {
        if ("start".equals(action)) {
            return "（开始面试）";
        }
        if ("finish".equals(action)) {
            return StringUtils.isNotBlank(message) ? message : "（结束面试）";
        }
        return StringUtils.defaultString(message);
    }

    private static String buildTitle(AiInterviewRequest request) {
        String role = StringUtils.defaultIfBlank(request.getRole(), "模拟面试");
        String level = StringUtils.defaultIfBlank(request.getLevel(), "");
        if (StringUtils.isNotBlank(level)) {
            return role + " · " + level;
        }
        return role;
    }

    private static String buildUserPrompt(AiInterviewRequest request, String action) {
        StringBuilder sb = new StringBuilder();
        sb.append("【岗位】").append(StringUtils.defaultIfBlank(request.getRole(), "未指定"));
        sb.append("\n【经验】").append(StringUtils.defaultIfBlank(request.getLevel(), "未指定"));
        sb.append("\n【难度】").append(StringUtils.defaultIfBlank(request.getDifficulty(), "中等"));
        if (StringUtils.isNotBlank(request.getResumeFileName())) {
            sb.append("\n【简历文件】").append(request.getResumeFileName());
        }
        if (StringUtils.isNotBlank(request.getResumePreview())) {
            String preview = request.getResumePreview();
            if (preview.length() > 4000) {
                preview = preview.substring(0, 4000) + "…";
            }
            sb.append("\n【简历摘要】\n").append(preview);
        } else {
            sb.append("\n【简历摘要】无（未上传或未解析）");
        }
        sb.append("\n【本轮指令】").append(action);
        if ("start".equals(action)) {
            sb.append("\n\n请开始本场模拟面试：先做简短开场，再请候选人自我介绍。不要一次抛多道题。");
        } else if ("finish".equals(action)) {
            sb.append("\n\n请结束本场模拟面试，口头收束，并在末尾输出报告块。");
            if (StringUtils.isNotBlank(request.getMessage())) {
                sb.append("\n候选人最后补充：").append(request.getMessage());
            }
        } else {
            sb.append("\n\n候选人刚才的回答如下，请按面试官身份简短点评，必要时追问，否则进入下一题。不要一次抛多道题。");
            sb.append("\n\n候选人：").append(StringUtils.defaultString(request.getMessage()));
        }
        return sb.toString();
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
