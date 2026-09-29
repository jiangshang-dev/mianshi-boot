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
import org.jeecg.modules.ai.api.IResumeContextProvider;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiInterviewRequest;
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
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 模拟面试流式对话：独立系统提示词，与题目讲解隔离。
 */
@Slf4j
@Service
public class AiInterviewService {

    private static final String QUESTION_ID = "interview";

    private final AliyunContentModerationService moderationService;
    private final AiUserGuardService userGuardService;
    private final AgentScopeProperties properties;
    private final PromptLoader promptLoader;
    private final AgentStateStore agentStateStore;
    private final CoAiChatSessionMapper sessionMapper;
    private final CoAiChatMessageMapper messageMapper;
    private final ObjectProvider<IResumeContextProvider> resumeContextProvider;
    private final ObjectProvider<AiQuotaFacade> quotaFacade;
    private final Path harnessWorkspace;

    public AiInterviewService(
            AgentScopeProperties properties,
            PromptLoader promptLoader,
            AgentStateStore agentStateStore,
            CoAiChatSessionMapper sessionMapper,
            CoAiChatMessageMapper messageMapper,
            AliyunContentModerationService moderationService,
            AiUserGuardService userGuardService,
            ObjectProvider<IResumeContextProvider> resumeContextProvider,
            ObjectProvider<AiQuotaFacade> quotaFacade) {
        this.properties = properties;
        this.promptLoader = promptLoader;
        this.agentStateStore = agentStateStore;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.resumeContextProvider = resumeContextProvider;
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

    public Flux<AiChatChunk> streamInterview(AiInterviewRequest request, HttpServletRequest httpRequest) {
        if (request == null) {
            return Flux.just(AiChatChunk.error(null, "请求不能为空", "", "", System.currentTimeMillis()));
        }
        if (!properties.isApiKeyConfigured()) {
            return Flux.just(AiChatChunk.error(null, "AI 服务未配置，请设置环境变量 LLM_API_KEY", "", "", System.currentTimeMillis()));
        }
        if (StringUtils.isBlank(request.getUserId())) {
            return Flux.just(AiChatChunk.error(null, "请先登录后再使用 AI 面试", "", "", System.currentTimeMillis()));
        }
        String ip = ClientDeviceUtil.ip(httpRequest);
        String device = resolveDevice(httpRequest, request.getUserDevice(), request.getUserId());
        if (!userGuardService.isEnabled(request.getUserId())) {
            String hint = userGuardService.disabledMessage();
            String title = buildTitle(request);
            CoAiChatSession session = resolveSession(request, title, ip, device);
            String action = StringUtils.defaultIfBlank(request.getAction(),
                    StringUtils.isBlank(request.getMessage()) ? "start" : "chat");
            persistRejectedQuietly(session.getId(), persistUserText(action, request.getMessage()), hint, ip, device);
            return userGuardService.error(session.getId(), hint);
        }

        if (StringUtils.isNotBlank(request.getMessage())) {
            ModerationResult moderate = moderationService.moderate(request.getMessage());
            if (moderate.isReject()) {
                String hint = userGuardService.onRejected(request.getUserId(), "与面试问题无关，请换个问题");
                String title = buildTitle(request);
                CoAiChatSession session = resolveSession(request, title, ip, device);
                persistRejectedQuietly(session.getId(), request.getMessage(), hint, ip, device);
                return userGuardService.error(session.getId(), hint);
            }
        }

        String action = StringUtils.defaultIfBlank(request.getAction(),
                StringUtils.isBlank(request.getMessage()) ? "start" : "chat");
        if ("start".equals(action)) {
            AiQuotaFacade facade = quotaFacade.getIfAvailable();
            if (facade != null) {
                String quotaErr = facade.consume(request.getUserId(), AiQuotaFacade.SCENE_INTERVIEW_AI);
                if (quotaErr != null) {
                    return Flux.just(AiChatChunk.error(null, quotaErr, "", "", System.currentTimeMillis()));
                }
            }
        }
        if ("chat".equals(action) && !StringUtils.isNotBlank(request.getMessage())) {
            return Flux.just(AiChatChunk.error(null, "message 不能为空", "", "", System.currentTimeMillis()));
        }

        fillGlobalResume(request);

        String title = buildTitle(request);
        CoAiChatSession session = resolveSession(request, title, ip, device);
        String persistUser = persistUserText(action, request.getMessage());
        saveMessage(session.getId(), "user", persistUser, ip, device);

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
                    log.error("模拟面试 AI 流式失败, sessionId={}", sessionId, e);
                    String markdown = acc.toString().trim();
                    persistAssistantQuietly(sessionId, markdown, ip, device);
                    String msg = e.getMessage() == null ? "AI 生成失败" : e.getMessage();
                    return Flux.just(AiChatChunk.error(sessionId, msg, markdown, preview.toString().trim(), createdAt));
                });
    }

    /** 模拟面试按 co_resume 里已解析的正文出题。前端占位文案不会当成简历。 */
    private void fillGlobalResume(AiInterviewRequest request) {
        IResumeContextProvider provider = resumeContextProvider.getIfAvailable();
        if (provider == null) {
            return;
        }
        String userId = request.getUserId();
        if (StringUtils.isBlank(userId) || "anonymous".equals(userId)) {
            return;
        }
        IResumeContextProvider.ResumeContext ctx = provider.findCurrent(userId);
        if (ctx != null) {
            request.setResumeId(ctx.id());
            if (StringUtils.isNotBlank(ctx.fileName())) {
                request.setResumeFileName(ctx.fileName());
            }
            String body = StringUtils.trimToEmpty(ctx.textContent());
            if (body.length() >= 40 && !body.contains("服务端将解析") && !body.contains("没有解析出简历正文")
                    && !body.contains("扫描件")) {
                request.setResumePreview(body);
                return;
            }
        }
        String preview = StringUtils.defaultString(request.getResumePreview());
        if (preview.contains("服务端将解析") || preview.contains("没有解析出简历正文") || preview.contains("扫描件")
                || preview.length() < 40) {
            request.setResumePreview("");
        }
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

    private CoAiChatSession resolveSession(AiInterviewRequest request, String title, String ip, String device) {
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
        session.setQuestionId(QUESTION_ID);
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

    private void persistAssistantQuietly(String sessionId, String markdown, String ip, String device) {
        try {
            saveMessage(sessionId, "assistant", markdown, ip, device);
        } catch (Exception e) {
            log.warn("保存模拟面试回复失败, sessionId={}", sessionId, e);
        }
    }

    private void persistRejectedQuietly(String sessionId, String userText, String hint, String ip, String device) {
        try {
            saveMessage(sessionId, "user", userText, ip, device);
            saveMessage(sessionId, "assistant", hint, ip, device);
        } catch (Exception e) {
            log.warn("保存违规面试问答失败, sessionId={}", sessionId, e);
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
        String resumeStatus;
        if (StringUtils.isNotBlank(request.getResumePreview())
                && !request.getResumePreview().contains("服务端将解析")) {
            resumeStatus = "已解析正文";
        } else if (StringUtils.isNotBlank(request.getResumeFileName())) {
            resumeStatus = "仅有文件、正文未解析";
        } else {
            resumeStatus = "未上传";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("【面试官身份】").append(StringUtils.defaultIfBlank(request.getInterviewerTitle(),
                defaultInterviewer(request.getRole())));
        sb.append("\n【岗位】").append(StringUtils.defaultIfBlank(request.getRole(), "未指定"));
        sb.append("\n【经验】").append(StringUtils.defaultIfBlank(request.getLevel(), "未指定"));
        sb.append("\n【难度】").append(StringUtils.defaultIfBlank(request.getDifficulty(), "中等"));
        sb.append("\n【考察方向】").append(StringUtils.defaultIfBlank(request.getFocus(), "按岗位通用考点"));
        sb.append("\n【简历状态】").append(resumeStatus);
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
            sb.append("\n【简历摘要】无");
        }
        sb.append("\n【本轮指令】").append(action);
        if ("start".equals(action)) {
            sb.append("\n\n请以【面试官身份】开场：说明本场岗位与考察方向。");
            if ("已解析正文".equals(resumeStatus)) {
                sb.append("必须点出简历里的项目或技术栈，禁止说没看到简历。");
            } else if ("仅有文件、正文未解析".equals(resumeStatus)) {
                sb.append("已上传简历文件但正文未解析，不要说没简历，请对方结合简历项目做自我介绍。");
            }
            sb.append("然后请候选人做约 1 分钟自我介绍。不要一次抛多道题。");
        } else if ("finish".equals(action)) {
            sb.append("\n\n请结束本场模拟面试。先用两三句口头收束，然后必须在全文最后单独输出综合评分，格式严格如下，不要省略标记：");
            sb.append("\n<<<REPORT>>>");
            sb.append("\n{\"score\":78,\"accuracy\":80,\"depth\":72,\"expression\":76,\"advantages\":[\"短句\"],\"problems\":[\"短句\"],\"suggestions\":[\"短句\"]}");
            sb.append("\n<<<END>>>");
            sb.append("\nscore、accuracy、depth、expression 都是 0 到 100 的整数。综合评分要对照候选人的回答，以及简历里真实写过的项目。advantages、problems、suggestions 各 2 到 4 条短句。");
            if (StringUtils.isNotBlank(request.getMessage())) {
                sb.append("\n候选人最后补充：").append(request.getMessage());
            }
        } else {
            sb.append("\n\n候选人刚才的回答如下，请按面试官身份简短点评，必要时追问一层，否则进入下一题。不要一次抛多道题。");
            if ("已解析正文".equals(resumeStatus)) {
                sb.append("下一题要落到简历正文里的项目或技术点，不要问简历里没有的经历。");
            }
            sb.append("\n\n候选人：").append(StringUtils.defaultString(request.getMessage()));
        }
        return sb.toString();
    }

    /** 按岗位自动生成人设，新增岗位无需改这段代码。 */
    static String defaultInterviewer(String role) {
        String trimmed = StringUtils.trimToEmpty(role);
        if (trimmed.isEmpty()) {
            return "资深面试官";
        }
        if (trimmed.endsWith("面试官")) {
            return trimmed;
        }
        return "资深" + trimmed + "面试官";
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
