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
import org.jeecg.modules.ai.api.IQuestionContextProvider;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiChatRequest;
import org.jeecg.modules.ai.config.AgentScopeProperties;
import org.jeecg.modules.ai.config.PromptLoader;
import org.jeecg.modules.ai.entity.CoAiChatMessage;
import org.jeecg.modules.ai.entity.CoAiChatSession;
import org.jeecg.modules.ai.mapper.CoAiChatMessageMapper;
import org.jeecg.modules.ai.mapper.CoAiChatSessionMapper;
import org.jeecg.modules.ai.util.ClientDeviceUtil;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Date;

/**
 * 题目 AI 对话：对齐 ruankao-back KnowledgeAiService。
 * 每次请求新建 HarnessAgent，会话由 Redis AgentStateStore 按 (userId, sessionId) 恢复。
 */
@Slf4j
@Service
public class AiChatService {

    private final AliyunContentModerationService moderationService;
    private final AiUserGuardService userGuardService;
    private final AgentScopeProperties properties;
    private final PromptLoader promptLoader;
    private final AgentStateStore agentStateStore;
    private final CoAiChatSessionMapper sessionMapper;
    private final CoAiChatMessageMapper messageMapper;
    private final ObjectProvider<IQuestionContextProvider> questionContextProvider;
    private final ObjectProvider<AiQuotaFacade> quotaFacade;
    private final Path harnessWorkspace;

    public AiChatService(
            AgentScopeProperties properties,
            PromptLoader promptLoader,
            AgentStateStore agentStateStore,
            CoAiChatSessionMapper sessionMapper,
            CoAiChatMessageMapper messageMapper,
            AliyunContentModerationService moderationService,
            AiUserGuardService userGuardService,
            ObjectProvider<IQuestionContextProvider> questionContextProvider,
            ObjectProvider<AiQuotaFacade> quotaFacade) {
        this.properties = properties;
        this.promptLoader = promptLoader;
        this.agentStateStore = agentStateStore;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.questionContextProvider = questionContextProvider;
        this.moderationService = moderationService;
        this.userGuardService = userGuardService;
        this.quotaFacade = quotaFacade;
        this.harnessWorkspace = Path.of(System.getProperty("java.io.tmpdir"), "mianshi-harness");
        try {
            Files.createDirectories(this.harnessWorkspace);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建 HarnessAgent 工作目录: " + this.harnessWorkspace, e);
        }
    }

    public Flux<AiChatChunk> streamChat(AiChatRequest request, HttpServletRequest httpRequest) {
        if (request == null || !StringUtils.isNotBlank(request.getMessage())) {
            return Flux.just(AiChatChunk.error(null, "message 不能为空", "", "", System.currentTimeMillis()));
        }
        if (!properties.isApiKeyConfigured()) {
            return Flux.just(AiChatChunk.error(null, "AI 服务未配置，请设置环境变量 LLM_API_KEY", "", "", System.currentTimeMillis()));
        }
        if (StringUtils.isBlank(request.getUserId())) {
            return Flux.just(AiChatChunk.error(null, "请先登录后再使用 AI", "", "", System.currentTimeMillis()));
        }
        String quotaErr = consumeQuota(request.getUserId(), AiQuotaFacade.SCENE_QUESTION_AI);
        if (quotaErr != null) {
            return Flux.just(AiChatChunk.error(null, quotaErr, "", "", System.currentTimeMillis()));
        }
        String ip = ClientDeviceUtil.ip(httpRequest);
        String device = resolveDevice(httpRequest, request.getUserDevice(), request.getUserId());
        if (!userGuardService.isEnabled(request.getUserId())) {
            String hint = userGuardService.disabledMessage();
            IQuestionContextProvider.QuestionContext question = resolveQuestion(request.getQuestionId());
            String title = StringUtils.defaultIfBlank(request.getTitle(),
                    question != null ? question.title() : "面试题");
            CoAiChatSession session = resolveSession(request, title, ip, device);
            persistRejectedQuietly(session.getId(), request.getMessage(), hint, ip, device);
            return userGuardService.error(session.getId(), hint);
        }

        ModerationResult moderate = moderationService.moderate(request.getMessage());
        if (moderate.isReject()) {
            String hint = userGuardService.onRejected(request.getUserId(), "与本题问题无关，请换个问题");
            IQuestionContextProvider.QuestionContext question = resolveQuestion(request.getQuestionId());
            String title = StringUtils.defaultIfBlank(request.getTitle(), question != null ? question.title() : "面试题");
            CoAiChatSession session = resolveSession(request, title, ip, device);
            persistRejectedQuietly(session.getId(), request.getMessage(), hint, ip, device);
            return userGuardService.error(session.getId(), hint);
        }

        IQuestionContextProvider.QuestionContext question = resolveQuestion(request.getQuestionId());
        String title = StringUtils.defaultIfBlank(request.getTitle(), question != null ? question.title() : "面试题");
        CoAiChatSession session = resolveSession(request, title, ip, device);
        saveMessage(session.getId(), "user", request.getMessage(), ip, device);

        String sys = promptLoader.load(properties.getSysPrompt());
        Msg userMsg = Msg.builder()
                .role(MsgRole.USER)
                .textContent(buildUserPrompt(question, title, request.getMessage()))
                .build();

        String userId = StringUtils.defaultIfBlank(request.getUserId(), "anonymous");
        String sessionId = session.getId();
        long createdAt = System.currentTimeMillis();
        StringBuilder acc = new StringBuilder();
        StringBuilder preview = new StringBuilder();

        HarnessAgent agent = buildChatHarness(sys);
        RuntimeContext runtimeContext = RuntimeContext.builder()
                .sessionId(sessionId)
                .userId(userId)
                .build();

        java.util.concurrent.atomic.AtomicBoolean hadThink = new java.util.concurrent.atomic.AtomicBoolean(false);
        java.util.concurrent.atomic.AtomicBoolean thinkClosed = new java.util.concurrent.atomic.AtomicBoolean(false);

        Flux<AiChatChunk> deltas = agent.streamEvents(userMsg, runtimeContext)
                .subscribeOn(Schedulers.boundedElastic())
                .doOnCancel(() -> log.info("题目 AI 已取消, sessionId={}", sessionId))
                .concatMap(event -> Flux.fromIterable(
                        AgentEventMapper.map(event, sessionId, createdAt, acc, preview, hadThink, thinkClosed)));

        return Flux.concat(
                        Flux.just(AiChatChunk.thinkStart(sessionId, createdAt)),
                        deltas
                )
                .concatWith(Mono.fromSupplier(() -> {
                    String markdown = acc.toString().trim();
                    persistAssistantQuietly(sessionId, markdown, ip, device);
                    return AiChatChunk.done(sessionId, markdown, preview.toString().trim(), createdAt);
                }))
                .timeout(Duration.ofSeconds(Math.max(30, properties.getTimeoutSeconds())))
                .onErrorResume(e -> {
                    log.error("题目 AI 流式失败, sessionId={}", sessionId, e);
                    String markdown = acc.toString().trim();
                    persistAssistantQuietly(sessionId, markdown, ip, device);
                    String msg = e.getMessage() == null ? "AI 生成失败" : e.getMessage();
                    return Flux.just(AiChatChunk.error(sessionId, msg, markdown, preview.toString().trim(), createdAt));
                });
    }

    /**
     * 问答场景关掉沙箱/技能/压缩等重能力，只保留 Harness 流式 + Redis 会话。
     * 与 ruankao-back KnowledgeAiService.buildTutorHarness 一致。
     */
    private HarnessAgent buildChatHarness(String sysPrompt) {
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

        return HarnessAgent.builder()
                .name(properties.getAgentName())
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

    private IQuestionContextProvider.QuestionContext resolveQuestion(String questionId) {
        if (StringUtils.isBlank(questionId)) {
            return null;
        }
        IQuestionContextProvider provider = questionContextProvider.getIfAvailable();
        if (provider == null) {
            return null;
        }
        try {
            return provider.find(questionId);
        } catch (Exception e) {
            log.warn("加载题目上下文失败, questionId={}", questionId, e);
            return null;
        }
    }

    private CoAiChatSession resolveSession(AiChatRequest request, String title, String ip, String device) {
        if (StringUtils.isNotBlank(request.getSessionId())) {
            CoAiChatSession existing = sessionMapper.selectById(request.getSessionId());
            if (existing != null) {
                existing.setUpdateTime(new Date());
                applyClientTrace(existing, ip, device);
                sessionMapper.updateById(existing);
                return existing;
            }
        }
        CoAiChatSession session = new CoAiChatSession();
        session.setUserId(StringUtils.defaultIfBlank(request.getUserId(), "anonymous"));
        session.setQuestionId(StringUtils.defaultIfBlank(request.getQuestionId(), "unknown"));
        session.setQuestionTitle(title);
        session.setCreateTime(new Date());
        session.setUpdateTime(new Date());
        applyClientTrace(session, ip, device);
        sessionMapper.insert(session);
        return session;
    }

    private String resolveDevice(HttpServletRequest httpRequest, String fromBody, String userId) {
        String device = ClientDeviceUtil.device(httpRequest, fromBody);
        if (StringUtils.isNotBlank(device)) {
            return device;
        }
        if (StringUtils.isBlank(userId)) {
            return "";
        }
        return ClientDeviceUtil.normalize(sessionMapper.findLoginDevice(userId));
    }

    private void applyClientTrace(CoAiChatSession session, String ip, String device) {
        if (StringUtils.isNotBlank(ip)) {
            session.setIpAddress(ip);
        }
        if (StringUtils.isNotBlank(device)) {
            session.setUserDevice(device);
        }
    }

    private void saveMessage(String sessionId, String role, String content, String ip, String device) {
        CoAiChatMessage msg = new CoAiChatMessage();
        msg.setSessionId(sessionId);
        msg.setRole(role);
        msg.setContent(StringUtils.defaultString(content));
        msg.setCreateTime(new Date());
        msg.setUpdateTime(new Date());
        if (StringUtils.isNotBlank(ip)) {
            msg.setIpAddress(ip);
        }
        if (StringUtils.isNotBlank(device)) {
            msg.setUserDevice(device);
        }
        messageMapper.insert(msg);
    }

    /** 流式线程没有 Shiro Subject，写库失败不能把已经推出去的 token 打断 */
    private void persistAssistantQuietly(String sessionId, String markdown, String ip, String device) {
        try {
            saveMessage(sessionId, "assistant", markdown, ip, device);
        } catch (Exception e) {
            log.warn("保存 AI 回复失败, sessionId={}", sessionId, e);
        }
    }

    private void persistRejectedQuietly(String sessionId, String userText, String hint, String ip, String device) {
        try {
            saveMessage(sessionId, "user", userText, ip, device);
            saveMessage(sessionId, "assistant", hint, ip, device);
        } catch (Exception e) {
            log.warn("保存违规问答失败, sessionId={}", sessionId, e);
        }
    }

    private String buildUserPrompt(IQuestionContextProvider.QuestionContext question, String title, String userMessage) {
        StringBuilder sb = new StringBuilder();
        sb.append("【当前题目】").append(title);
        if (question != null) {
            if (StringUtils.isNotBlank(question.categoryName())) {
                sb.append("\n【分类】").append(question.categoryName());
            }
            if (StringUtils.isNotBlank(question.content())) {
                sb.append("\n【参考答案】").append(question.content());
            }
            if (StringUtils.isNotBlank(question.interviewAnswer())) {
                sb.append("\n【面试推荐回答】").append(question.interviewAnswer());
            }
        }
        sb.append("\n\n用户提问：").append(userMessage);
        return sb.toString();
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private String consumeQuota(String userId, String scene) {
        AiQuotaFacade facade = quotaFacade.getIfAvailable();
        if (facade == null) {
            return null;
        }
        return facade.consume(userId, scene);
    }
}
