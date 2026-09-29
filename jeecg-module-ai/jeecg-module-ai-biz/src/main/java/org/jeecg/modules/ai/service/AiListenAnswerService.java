package org.jeecg.modules.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.harness.agent.HarnessAgent;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.ai.api.IQuestionContextProvider;
import org.jeecg.modules.ai.api.IResumeContextProvider;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.api.dto.AiListenMatchRequest;
import org.jeecg.modules.ai.api.dto.AiListenMatchVo;
import org.jeecg.modules.ai.api.dto.AiListenSessionRequest;
import org.jeecg.modules.ai.api.dto.AiListenTurnRequest;
import org.jeecg.modules.ai.config.AgentScopeProperties;
import org.jeecg.modules.ai.config.PromptLoader;
import org.jeecg.modules.ai.entity.CoAiChatMessage;
import org.jeecg.modules.ai.entity.CoAiChatSession;
import org.jeecg.modules.ai.entity.CoListenTurn;
import org.jeecg.modules.ai.mapper.CoAiChatMessageMapper;
import org.jeecg.modules.ai.mapper.CoAiChatSessionMapper;
import org.jeecg.modules.ai.mapper.CoListenTurnMapper;
import org.jeecg.modules.ai.util.ClientDeviceUtil;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * AI 辅助面试：只根据面试官原话，给候选人一段可以照着说的回答。
 * 不调用模拟面试的 {@link AiInterviewService}。
 */
@Slf4j
@Service
public class AiListenAnswerService {

    public static final String QUESTION_ID = "listen";
    public static final String SETTING_KEY = "listen_ai_enabled";
    private static final double HIT_SCORE = 0.72;
    private static final double WEAK_SCORE = 0.45;

    private final AgentScopeProperties properties;
    private final PromptLoader promptLoader;
    private final AgentStateStore agentStateStore;
    private final CoAiChatSessionMapper sessionMapper;
    private final CoAiChatMessageMapper messageMapper;
    private final CoListenTurnMapper turnMapper;
    private final AliyunContentModerationService moderationService;
    private final AiUserGuardService userGuardService;
    private final ObjectProvider<IResumeContextProvider> resumeContextProvider;
    private final ObjectProvider<IQuestionContextProvider> questionContextProvider;
    private final ObjectProvider<AiQuotaFacade> quotaFacade;
    private final ObjectProvider<StringRedisTemplate> redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final Path harnessWorkspace;

    public AiListenAnswerService(
            AgentScopeProperties properties,
            PromptLoader promptLoader,
            AgentStateStore agentStateStore,
            CoAiChatSessionMapper sessionMapper,
            CoAiChatMessageMapper messageMapper,
            CoListenTurnMapper turnMapper,
            AliyunContentModerationService moderationService,
            AiUserGuardService userGuardService,
            ObjectProvider<IResumeContextProvider> resumeContextProvider,
            ObjectProvider<IQuestionContextProvider> questionContextProvider,
            ObjectProvider<AiQuotaFacade> quotaFacade,
            ObjectProvider<StringRedisTemplate> redisTemplate,
            JdbcTemplate jdbcTemplate) {
        this.properties = properties;
        this.promptLoader = promptLoader;
        this.agentStateStore = agentStateStore;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.turnMapper = turnMapper;
        this.moderationService = moderationService;
        this.userGuardService = userGuardService;
        this.resumeContextProvider = resumeContextProvider;
        this.questionContextProvider = questionContextProvider;
        this.quotaFacade = quotaFacade;
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.harnessWorkspace = Path.of(System.getProperty("java.io.tmpdir"), "mianshi-harness-listen");
        try {
            Files.createDirectories(this.harnessWorkspace);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建助答工作目录: " + this.harnessWorkspace, e);
        }
    }

    /** 会员次数原来是不限。和模拟面试一样改成每天有上限，已经改成正数的不覆盖。 */
    @PostConstruct
    public void capListenMemberQuota() {
        try {
            int rows = jdbcTemplate.update(
                    "update co_ai_quota_rule set member_quota = 100 where scene = 'listen_ai' and member_quota < 0");
            if (rows > 0) {
                log.info("AI辅助面试会员次数已改为每天 100 次");
            }
        } catch (Exception e) {
            log.warn("更新 AI辅助面试会员次数失败: {}", e.getMessage());
        }
    }

    public Result<CoAiChatSession> openSession(AiListenSessionRequest request, HttpServletRequest httpRequest) {
        if (request == null || StringUtils.isBlank(request.getUserId())) {
            return Result.error("请先登录后再使用 AI 辅助面试");
        }
        if (!listenEnabled()) {
            return Result.error("AI 辅助面试未开放");
        }
        if (!userGuardService.isEnabled(request.getUserId())) {
            return Result.error(userGuardService.disabledMessage());
        }
        fillResume(request);
        String ip = ClientDeviceUtil.ip(httpRequest);
        String device = ClientDeviceUtil.device(httpRequest, request.getUserDevice());
        CoAiChatSession session = new CoAiChatSession();
        session.setUserId(request.getUserId());
        session.setQuestionId(QUESTION_ID);
        session.setQuestionTitle("AI辅助面试");
        session.setCreateTime(new Date());
        session.setUpdateTime(new Date());
        if (StringUtils.isNotBlank(ip)) {
            session.setIpAddress(ip);
        }
        if (StringUtils.isNotBlank(device)) {
            session.setUserDevice(device);
        }
        sessionMapper.insert(session);
        return Result.OK(session);
    }

    public Result<AiListenMatchVo> match(AiListenMatchRequest request) {
        AiListenMatchVo empty = new AiListenMatchVo();
        if (request == null || StringUtils.isBlank(request.getText())) {
            return Result.OK(empty);
        }
        if (!listenEnabled()) {
            return Result.error("AI 辅助面试未开放");
        }
        if (StringUtils.isNotBlank(request.getUserId()) && !userGuardService.isEnabled(request.getUserId())) {
            return Result.error(userGuardService.disabledMessage());
        }
        ModerationResult moderate = moderationService.moderate(request.getText());
        if (moderate.isReject()) {
            String hint = userGuardService.onRejected(request.getUserId(), "与面试问题无关，请换个问题");
            return Result.error(hint);
        }
        return Result.OK(findBank(request.getText()));
    }

    public Flux<AiChatChunk> streamTurn(AiListenTurnRequest request, HttpServletRequest httpRequest) {
        if (request == null || StringUtils.isBlank(request.getUserId())) {
            return Flux.just(errorChunk(null, "请先登录后再使用 AI 辅助面试"));
        }
        if (!listenEnabled()) {
            return Flux.just(errorChunk(null, "AI 辅助面试未开放"));
        }
        if (!properties.isApiKeyConfigured()) {
            return Flux.just(errorChunk(null, "AI 服务未配置，请设置环境变量 LLM_API_KEY"));
        }
        String question = StringUtils.trimToEmpty(request.getQuestionText());
        if (question.isEmpty()) {
            return Flux.just(errorChunk(request.getSessionId(), "面试官的问题不能为空"));
        }
        CoAiChatSession session = sessionMapper.selectById(request.getSessionId());
        if (session == null || !QUESTION_ID.equals(session.getQuestionId())
                || !request.getUserId().equals(session.getUserId())) {
            return Flux.just(errorChunk(null, "辅助面试会话不存在"));
        }
        // 获取用户IP
        String ip = ClientDeviceUtil.ip(httpRequest);
        // 获取用户设备信息
        String device = ClientDeviceUtil.device(httpRequest, request.getUserDevice());
        if (!userGuardService.isEnabled(request.getUserId())) {
            return userGuardService.error(session.getId(), userGuardService.disabledMessage());
        }
        CoListenTurn cached = findTurn(request.getTurnId());
        if (cached != null && "ok".equals(cached.getStatus()) && StringUtils.isNotBlank(cached.getAnswerText())) {
            return streamPlain(session.getId(), cached.getAnswerText());
        }
        // 阿里云内容审核
        ModerationResult moderate = moderationService.moderate(question);
        if (moderate.isReject()) {
            // 违规
            String hint = userGuardService.onRejected(request.getUserId(), "与面试问题无关，请换个问题");
            saveTurn(request, session, "", null, 0, "rejected", 0);
            saveMessage(session.getId(), "user", question, ip, device);
            saveMessage(session.getId(), "assistant", hint, ip, device);
            return userGuardService.error(session.getId(), hint);
        }

        StoredResume stored = loadStoredResume(request.getUserId());
        request.setResumePreview(stored.body);
        if (!question.startsWith("不要回答这道题") && aboutOwnExperience(question) && !resumeUsable(stored.body)) {
            String answer = stored.uploaded
                    ? "简历已上传，但没有解析出正文。请到「我的」重新上传可选中文字的 PDF 或 Word，扫描件暂不支持。"
                    : "还没有可用的简历正文，不能按你的项目回答。请先到「我的」上传一份简历。";
            saveMessage(session.getId(), "user", question, ip, device);
            saveMessage(session.getId(), "assistant", answer, ip, device);
            saveTurn(request, session, answer, null, 0, "ok", 0);
            touchSession(session, ip, device);
            return streamPlain(session.getId(), answer);
        }
        if (!question.startsWith("不要回答这道题")) {
            AiQuotaFacade facade = quotaFacade.getIfAvailable();
            if (facade != null) {
                String quotaErr = facade.consume(request.getUserId(), AiQuotaFacade.SCENE_LISTEN_AI);
                if (quotaErr != null) {
                    saveTurn(request, session, quotaErr, null, 0, "quota", 0);
                    return Flux.just(errorChunk(session.getId(), quotaErr));
                }
            }
        }
        boolean forceLlm = Boolean.TRUE.equals(request.getForceLlm());
        boolean ownExperience = aboutOwnExperience(question);
        AiListenMatchVo bank = forceLlm || ownExperience ? new AiListenMatchVo() : findBank(question);
        long started = System.currentTimeMillis();
        if (!forceLlm && bank.isHit()) {
            String answer = StringUtils.defaultIfBlank(bank.getInterviewAnswer(), bank.getContent());
            saveMessage(session.getId(), "user", question, ip, device);
            saveMessage(session.getId(), "assistant", answer, ip, device);
            saveTurn(request, session, answer, bank.getQuestionId(), bank.getScore(), "ok",
                    (int) (System.currentTimeMillis() - started));
            touchSession(session, ip, device);
            return streamPlain(session.getId(), answer);
        }

        saveMessage(session.getId(), "user", question, ip, device);
        touchSession(session, ip, device);
        return streamLlm(request, session, question, bank, ip, device, started);
    }

    private Flux<AiChatChunk> streamLlm(AiListenTurnRequest request, CoAiChatSession session, String question,
                                        AiListenMatchVo bank, String ip, String device, long started) {
        // 系统提示词
        String sys = promptLoader.load(properties.getListenSysPrompt());
        boolean ownExperience = aboutOwnExperience(question);
        Msg userMsg = Msg.builder().role(MsgRole.USER).textContent(buildUserPrompt(request, question, bank, ownExperience)).build();
        // 用户会话ID
        String sessionId = session.getId();
        long createdAt = System.currentTimeMillis();
        StringBuilder acc = new StringBuilder();
        StringBuilder preview = new StringBuilder();
        StringBuilder held = new StringBuilder();
        AtomicBoolean released = new AtomicBoolean(false);
        AtomicBoolean dropped = new AtomicBoolean(false);
        // 调用AI模型
        HarnessAgent agent = this.buildHarness(sys, 0.3);
        RuntimeContext runtimeContext = RuntimeContext.builder().sessionId(sessionId).userId(request.getUserId()).build();
        AtomicBoolean hadThink = new AtomicBoolean(false);
        AtomicBoolean thinkClosed = new AtomicBoolean(false);
        Flux<AiChatChunk> deltas = agent.streamEvents(userMsg, runtimeContext)
                .subscribeOn(Schedulers.boundedElastic())
                .concatMap(event -> {
                    List<AiChatChunk> mapped = AgentEventMapper.map(event, sessionId, createdAt, acc, preview, hadThink, thinkClosed);
                    return Flux.fromIterable(keepSpoken(mapped, sessionId, createdAt, acc, held, released, dropped));
                });
        return Flux.concat(Flux.just(AiChatChunk.thinkStart(sessionId, createdAt)), deltas)
                .concatWith(Mono.fromSupplier(() -> {
                    String markdown = spokenAnswer(acc.toString(), dropped.get());
                    saveMessage(sessionId, "assistant", markdown, ip, device);
                    saveTurn(request, session, markdown, null, bank.getScore(), "ok",
                            (int) (System.currentTimeMillis() - started));
                    return AiChatChunk.done(sessionId, markdown, "", createdAt);
                }))
                .timeout(Duration.ofSeconds(Math.max(30, properties.getTimeoutSeconds())))
                .onErrorResume(e -> {
                    log.error("AI辅助面试生成失败, sessionId={}", sessionId, e);
                    String markdown = acc.toString().trim();
                    String msg = e.getMessage() == null ? "AI 生成失败" : e.getMessage();
                    saveTurn(request, session, StringUtils.defaultIfBlank(markdown, msg), null, bank.getScore(), "error",
                            (int) (System.currentTimeMillis() - started));
                    return Flux.just(AiChatChunk.error(sessionId, msg, markdown, preview.toString().trim(), createdAt));
                });
    }

    private String buildUserPrompt(AiListenTurnRequest request, String question, AiListenMatchVo bank,
                                   boolean ownExperience) {
        StringBuilder sb = new StringBuilder();
        boolean followList = question.startsWith("不要回答这道题");
        sb.append(followList ? "任务：\n" : "面试官问：\n").append(question);
        String resume = StringUtils.trimToEmpty(request.getResumePreview());
        boolean usable = resumeUsable(resume);
        if (resume.length() > 4000) {
            resume = resume.substring(0, 4000) + "…";
        }
        sb.append("\n\n简历正文：\n").append(usable ? resume : "无");
        if (!ownExperience && !followList && bank.getScore() >= WEAK_SCORE && bank.getScore() < HIT_SCORE
                && StringUtils.isNotBlank(bank.getQuestionId())) {
            IQuestionContextProvider provider = questionContextProvider.getIfAvailable();
            if (provider != null) {
                IQuestionContextProvider.QuestionContext ctx = provider.find(bank.getQuestionId());
                if (ctx != null && StringUtils.isNotBlank(ctx.interviewAnswer())) {
                    String hint = ctx.interviewAnswer();
                    if (hint.length() > 500) {
                        hint = hint.substring(0, 500) + "…";
                    }
                    sb.append("\n\n技术事实参考，不是候选人的经历：\n").append(hint);
                }
            }
        }
        List<CoListenTurn> recent = turnMapper.selectList(new LambdaQueryWrapper<CoListenTurn>()
                .eq(CoListenTurn::getSessionId, request.getSessionId())
                .eq(CoListenTurn::getStatus, "ok")
                .orderByDesc(CoListenTurn::getSeq)
                .last("LIMIT 3"));
        if (!recent.isEmpty() && !followList) {
            sb.append("\n\n本场已经问过：");
            for (int i = recent.size() - 1; i >= 0; i--) {
                sb.append("\n- ").append(StringUtils.abbreviate(recent.get(i).getQuestionText(), 80));
            }
        }
        if (followList) {
            sb.append("\n\n只输出追问和知识点。");
        } else if (ownExperience) {
            sb.append("\n\n只根据上面的简历正文说项目和职责。简历里没有的不要编。");
        } else {
            sb.append("\n\n直接回答这道题。举例时的项目必须写在简历正文里。");
        }
        return sb.toString();
    }

    private HarnessAgent buildHarness(String sysPrompt, double temperature) {
        AgentScopeProperties.Llm llm = properties.getLlm();
        OpenAIChatModel model = OpenAIChatModel.builder()
                .apiKey(llm.getApiKey())
                .baseUrl(trimTrailingSlash(llm.getBaseUrl()))
                .modelName(llm.getModelName())
                .stream(true)
                .generateOptions(GenerateOptions.builder()
                        .temperature(temperature)
                        .maxTokens(800)
                        .build())
                .build();
        String agentName = StringUtils.defaultIfBlank(properties.getListenAgentName(), "mianshi-listen-candidate");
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

    private AiListenMatchVo findBank(String question) {
        AiListenMatchVo vo = new AiListenMatchVo();
        String keyword = keywordOf(question);
        if (keyword.length() < 2) {
            return vo;
        }
        String like = "%" + keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        List<BankRow> rows;
        try {
            rows = jdbcTemplate.query(
                    "SELECT id, title, content, interview_answer FROM co_question "
                            + "WHERE status = 1 AND (title LIKE ? OR tags LIKE ?) ORDER BY hot DESC LIMIT 8",
                    (rs, i) -> new BankRow(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)),
                    like, like);
        } catch (Exception e) {
            log.warn("题库匹配失败: {}", e.getMessage());
            return vo;
        }
        BankRow best = null;
        double bestScore = 0;
        for (BankRow row : rows) {
            double score = overlap(question, row.title);
            if (score > bestScore) {
                bestScore = score;
                best = row;
            }
        }
        if (best == null) {
            return vo;
        }
        vo.setQuestionId(best.id);
        vo.setTitle(best.title);
        vo.setContent(StringUtils.defaultString(best.content));
        vo.setInterviewAnswer(StringUtils.defaultString(best.interviewAnswer));
        vo.setScore(bestScore);
        boolean hasBody = StringUtils.isNotBlank(best.interviewAnswer) || StringUtils.isNotBlank(best.content);
        vo.setHit(bestScore >= HIT_SCORE && hasBody);
        return vo;
    }

    private void saveTurn(AiListenTurnRequest request, CoAiChatSession session, String answer, String questionId,
                          double score, String status, int latencyMs) {
        if (request == null || StringUtils.isBlank(request.getTurnId())) {
            return;
        }
        try {
            CoListenTurn existing = findTurn(request.getTurnId());
            CoListenTurn row = existing == null ? new CoListenTurn() : existing;
            if (existing == null) {
                row.setCreateTime(new Date());
                row.setTurnId(request.getTurnId());
            }
            row.setSessionId(session.getId());
            row.setUserId(session.getUserId());
            row.setSeq(request.getSeq() == null ? nextSeq(session.getId()) : request.getSeq());
            row.setQuestionText(StringUtils.abbreviate(request.getQuestionText(), 2000));
            row.setAnswerText(StringUtils.defaultString(answer));
            if ("ok".equals(status) && StringUtils.isNotBlank(questionId)) {
                row.setSource("bank");
            } else if ("ok".equals(status)) {
                row.setSource("llm");
            } else {
                row.setSource("");
            }
            row.setQuestionId(questionId);
            row.setMatchScore(score);
            row.setLatencyMs(latencyMs);
            row.setStatus(status);
            row.setUpdateTime(new Date());
            if (existing == null) {
                turnMapper.insert(row);
            } else {
                turnMapper.updateById(row);
            }
            titleSession(session, request);
            remember(request.getTurnId());
        } catch (Exception e) {
            log.warn("保存辅助面试回合失败 sessionId={}", session.getId(), e);
        }
    }

    private void titleSession(CoAiChatSession session, AiListenTurnRequest request) {
        if (session == null || request == null || request.getSeq() == null || request.getSeq() > 1) {
            return;
        }
        if (StringUtils.isNotBlank(session.getQuestionTitle()) && !"AI辅助面试".equals(session.getQuestionTitle())) {
            return;
        }
        String title = StringUtils.abbreviate(StringUtils.defaultString(request.getQuestionText()).trim(), 40);
        if (StringUtils.isBlank(title)) {
            return;
        }
        try {
            session.setQuestionTitle(title);
            session.setUpdateTime(new Date());
            sessionMapper.updateById(session);
        } catch (Exception e) {
            log.debug("更新辅助面试标题失败: {}", e.getMessage());
        }
    }

    private int nextSeq(String sessionId) {
        Long count = turnMapper.selectCount(new LambdaQueryWrapper<CoListenTurn>()
                .eq(CoListenTurn::getSessionId, sessionId));
        return count == null ? 1 : count.intValue() + 1;
    }

    private CoListenTurn findTurn(String turnId) {
        if (StringUtils.isBlank(turnId)) {
            return null;
        }
        return turnMapper.selectOne(new LambdaQueryWrapper<CoListenTurn>()
                .eq(CoListenTurn::getTurnId, turnId)
                .last("LIMIT 1"));
    }

    private void remember(String turnId) {
        StringRedisTemplate redis = redisTemplate.getIfAvailable();
        if (redis == null || StringUtils.isBlank(turnId)) {
            return;
        }
        try {
            String prefix = properties.getRedis() == null ? "jeecg-ai:session:" : properties.getRedis().getKeyPrefix();
            redis.opsForValue().set(prefix + "listen:turn:" + turnId, "1", 1, TimeUnit.DAYS);
        } catch (Exception e) {
            log.debug("助答 turn 标记失败: {}", e.getMessage());
        }
    }

    private boolean listenEnabled() {
        try {
            List<String> values = jdbcTemplate.query(
                    "SELECT setting_value FROM co_app_setting WHERE setting_key = ? LIMIT 1",
                    (rs, i) -> rs.getString(1), SETTING_KEY);
            if (values.isEmpty() || StringUtils.isBlank(values.get(0))) {
                return true;
            }
            String value = values.get(0).trim();
            return !"0".equals(value) && !"false".equalsIgnoreCase(value) && !"off".equalsIgnoreCase(value);
        } catch (Exception e) {
            log.warn("读取 AI 辅助面试开关失败，默认开放: {}", e.getMessage());
            return true;
        }
    }

    private void fillResume(AiListenSessionRequest request) {
        StoredResume stored = loadStoredResume(request.getUserId());
        request.setResumePreview(stored.body);
        if (StringUtils.isNotBlank(stored.id)) {
            request.setResumeId(stored.id);
        }
        if (StringUtils.isNotBlank(stored.fileName)) {
            request.setResumeFileName(stored.fileName);
        }
    }

    /** 只读 co_resume 里已解析的正文，忽略前端传来的简历参数。 */
    private StoredResume loadStoredResume(String userId) {
        IResumeContextProvider provider = resumeContextProvider.getIfAvailable();
        if (provider == null || StringUtils.isBlank(userId)) {
            return StoredResume.empty();
        }
        IResumeContextProvider.ResumeContext ctx = provider.findCurrent(userId);
        if (ctx == null) {
            return StoredResume.empty();
        }
        String body = resumeUsable(ctx.textContent()) ? ctx.textContent().trim() : "";
        boolean uploaded = StringUtils.isNotBlank(ctx.fileName()) || StringUtils.isNotBlank(ctx.id());
        return new StoredResume(body, uploaded, ctx.id(), ctx.fileName());
    }

    private static final class StoredResume {
        private final String body;
        private final boolean uploaded;
        private final String id;
        private final String fileName;

        private StoredResume(String body, boolean uploaded, String id, String fileName) {
            this.body = body;
            this.uploaded = uploaded;
            this.id = id;
            this.fileName = fileName;
        }

        private static StoredResume empty() {
            return new StoredResume("", false, "", "");
        }
    }

    private void touchSession(CoAiChatSession session, String ip, String device) {
        session.setUpdateTime(new Date());
        if (StringUtils.isNotBlank(ip)) {
            session.setIpAddress(ip);
        }
        if (StringUtils.isNotBlank(device)) {
            session.setUserDevice(device);
        }
        sessionMapper.updateById(session);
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

    private static Flux<AiChatChunk> streamPlain(String sessionId, String text) {
        long createdAt = System.currentTimeMillis();
        String body = StringUtils.defaultString(text);
        List<AiChatChunk> chunks = new ArrayList<>();
        StringBuilder acc = new StringBuilder();
        int step = 24;
        if (body.isEmpty()) {
            chunks.add(AiChatChunk.delta(sessionId, "", "", "", createdAt));
        }
        for (int i = 0; i < body.length(); i += step) {
            String piece = body.substring(i, Math.min(body.length(), i + step));
            acc.append(piece);
            chunks.add(AiChatChunk.delta(sessionId, piece, acc.toString(), "", createdAt));
        }
        return Flux.fromIterable(chunks)
                .concatWith(Mono.just(AiChatChunk.done(sessionId, body, "", createdAt)));
    }

    private static AiChatChunk errorChunk(String sessionId, String message) {
        return AiChatChunk.error(sessionId, message, message, "", System.currentTimeMillis());
    }

    private static List<AiChatChunk> keepSpoken(List<AiChatChunk> mapped, String sessionId, long createdAt,
                                                StringBuilder acc, StringBuilder held, AtomicBoolean released,
                                                AtomicBoolean dropped) {
        List<AiChatChunk> out = new ArrayList<>();
        for (AiChatChunk chunk : mapped) {
            if (!"delta".equals(chunk.getType())) {
                out.add(chunk);
                continue;
            }
            if (dropped.get()) {
                continue;
            }
            String full = acc.toString();
            if (leaksPrompt(full)) {
                dropped.set(true);
                acc.setLength(0);
                held.setLength(0);
                continue;
            }
            if (released.get()) {
                out.add(chunk);
                continue;
            }
            held.append(StringUtils.defaultString(chunk.getDelta()));
            if (leaksPrompt(held.toString())) {
                dropped.set(true);
                acc.setLength(0);
                held.setLength(0);
                continue;
            }
            if (held.length() < 12) {
                continue;
            }
            if (startsLikePrompt(held.toString()) && held.length() < 80) {
                continue;
            }
            if (startsLikePrompt(held.toString()) && leaksPrompt(held.toString())) {
                dropped.set(true);
                acc.setLength(0);
                held.setLength(0);
                continue;
            }
            released.set(true);
            String spoken = held.toString();
            out.add(AiChatChunk.delta(sessionId, spoken, spoken, "", createdAt));
        }
        return out;
    }

    static String spokenAnswer(String raw, boolean dropped) {
        String text = StringUtils.trimToEmpty(raw);
        if (dropped || leaksPrompt(text) || text.isEmpty()) {
            return "请再说一遍这道题，我按问题直接讲。";
        }
        return text;
    }

    static boolean leaksPrompt(String text) {
        if (StringUtils.isBlank(text)) {
            return false;
        }
        return text.contains("不扮演面试官")
                || text.contains("经历约束")
                || text.contains("简历摘要")
                || text.contains("面试官原话")
                || text.contains("码上 Offer")
                || text.contains("不要复述")
                || text.contains("系统提示")
                || text.contains("<<<REPORT>>>");
    }

    static boolean startsLikePrompt(String text) {
        String trimmed = StringUtils.stripStart(StringUtils.defaultString(text), " \n\t");
        return trimmed.startsWith("你在")
                || trimmed.startsWith("【")
                || trimmed.startsWith("输出要求")
                || trimmed.startsWith("经历约束")
                || trimmed.startsWith("系统")
                || trimmed.startsWith("输入只有");
    }

    /** 问的是候选人本人的项目、职责或工作内容，不能用题库里的别人经历来答。 */
    static boolean aboutOwnExperience(String question) {
        String text = StringUtils.trimToEmpty(question).replaceAll("\\s+", "");
        if (text.isEmpty()) {
            return false;
        }
        String[] cues = {
                "做过哪些项目", "做过什么项目", "做过的项目", "哪些项目", "什么项目",
                "项目经历", "项目经验", "负责什么", "负责哪些", "主要做什么", "主要负责",
                "你的工作", "工作内容", "工作职责", "自我介绍", "介绍一下你", "介绍下你",
                "介绍一下自己", "介绍下自己", "你做过", "你负责", "你参与", "参与过什么",
                "简历", "这段经历", "上一家", "当前工作", "做过什么", "干过什么"
        };
        for (String cue : cues) {
            if (text.contains(cue)) {
                return true;
            }
        }
        return false;
    }

    /** 上传提示、过短正文都不能当成简历项目来源。 */
    static boolean resumeUsable(String preview) {
        String text = StringUtils.trimToEmpty(preview);
        if (text.length() < 40 || "无".equals(text)) {
            return false;
        }
        return !text.contains("服务端将解析")
                && !text.contains("没有解析出简历正文")
                && !text.contains("未能抽出正文")
                && !text.contains("未能解析出正文")
                && !text.contains("扫描件");
    }

    static String keywordOf(String question) {
        String text = StringUtils.trimToEmpty(question)
                .replace("请你", "")
                .replace("请说一下", "")
                .replace("说一下", "")
                .replace("介绍一下", "")
                .replace("怎么理解", "")
                .replace("能否", "")
                .replace("可以", "")
                .replace("吗", "")
                .replace("呢", "")
                .replace("？", "")
                .replace("?", "")
                .replaceAll("\\s+", "");
        if (text.length() > 40) {
            text = text.substring(0, 40);
        }
        return text;
    }

    static double overlap(String question, String title) {
        String q = keywordOf(question);
        String t = keywordOf(title);
        if (q.length() < 2 || t.length() < 2) {
            return 0;
        }
        if (q.contains(t) || t.contains(q)) {
            return 0.9;
        }
        int window = Math.min(4, t.length());
        int total = 0;
        int hit = 0;
        for (int i = 0; i + window <= t.length(); i += 2) {
            total++;
            if (q.contains(t.substring(i, i + window))) {
                hit++;
            }
        }
        return total == 0 ? 0 : (double) hit / total;
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private record BankRow(String id, String title, String content, String interviewAnswer) {
    }
}
