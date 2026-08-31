package org.jeecg.modules.mianshi.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.mianshi.collect.CollectLlmClient;
import org.jeecg.modules.mianshi.collect.CollectRawItem;
import org.jeecg.modules.mianshi.collect.CollectTextUtil;
import org.jeecg.modules.mianshi.collect.MaterialFileLoader;
import org.jeecg.modules.mianshi.collect.MaterialParser;
import org.jeecg.modules.mianshi.config.CoCollectProgressHub;
import org.jeecg.modules.mianshi.config.CoCollectProperties;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoCollectTask;
import org.jeecg.modules.mianshi.entity.CoMaterial;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.jeecg.modules.mianshi.mapper.CoCollectTaskMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.CoCollectRunRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 智能采集：知识库文件 / 额外截图 → 结构化面试题 → 默认下架入库。不上网搜索。
 * <p>
 * 计数（管理端黄条「已入库 / 产出 / 跳过」）：
 * <ul>
 *   <li>inserted = 真正写入 co_question 的题数</li>
 *   <li>raw = 进入 {@link #acceptQuestions} 的条数（本地拆题 + 模型 JSON）</li>
 *   <li>skipped = 标题不合格、正文太短、本批重复、库里已有</li>
 * </ul>
 * 模型返回空 questions、或 JSON 被截断解析失败时，raw/skipped 都是 0。
 * 所以「第 2/4 段还在跑、产出 0」通常不是 PDF 没读到，而是文字段丢给模型后没解析出题。
 * 合集 PDF（如 Java集合面试题52道）必须先走本地编号拆题，不能只靠模型。
 */
@Slf4j
@Service
public class CoCollectService extends ServiceImpl<CoCollectTaskMapper, CoCollectTask> {

    /** 每段丢给模型的字数；太长容易把 JSON 截断，太短拆不开一道完整问答 */
    private static final int CHUNK_SIZE = 6000;
    /** 长合集只切前几段，避免一本 80 页把采集线程拖死 */
    private static final int MAX_CHUNKS = 8;
    private static final int MAX_IMAGE_BYTES = 4 * 1024 * 1024;
    /** 扫描件最多识这么多页；文字 PDF 不会走这一步。达到题目上限会提前停 */
    private static final int MAX_SCAN_PAGES = 16;
    /** 文本调用 maxTokens。2200 容易截断 questions 数组，parseJsonObject 会静默变 {} */
    private static final int TEXT_MAX_TOKENS = 4000;

    private final CoCategoryService categoryService;
    private final CoQuestionService questionService;
    private final CoMaterialService materialService;
    private final CoCollectProperties properties;
    private final CollectLlmClient llmClient;
    private final MaterialFileLoader fileLoader;
    private final CoCollectProgressHub progressHub;
    /** 本进程正在跑的任务；重启后为空，不扫库改历史状态 */
    private final AtomicReference<String> currentTaskId = new AtomicReference<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "co-collect");
        t.setDaemon(true);
        return t;
    });

    public CoCollectService(CoCategoryService categoryService,
                            CoQuestionService questionService,
                            CoMaterialService materialService,
                            CoCollectProperties properties,
                            CollectLlmClient llmClient,
                            MaterialFileLoader fileLoader,
                            CoCollectProgressHub progressHub) {
        this.categoryService = categoryService;
        this.questionService = questionService;
        this.materialService = materialService;
        this.properties = properties;
        this.llmClient = llmClient;
        this.fileLoader = fileLoader;
        this.progressHub = progressHub;
    }

    public CoCollectTask start(CoCollectRunRequest req, String username) {
        if (req == null || StringUtils.isBlank(req.getCategoryId())) {
            throw new JeecgBootException("请先选择要写入的分类");
        }
        CoCategory category = categoryService.getById(req.getCategoryId());
        if (category == null) {
            throw new JeecgBootException("分类不存在");
        }
        List<String> extra = splitFiles(req.getExtraFiles());
        List<String> materialIds = req.getMaterialIds() == null ? List.of() : req.getMaterialIds();
        if (materialIds.isEmpty() && extra.isEmpty()) {
            throw new JeecgBootException("请选择知识库文件，或额外上传截图");
        }
        if (!llmClient.configured()) {
            throw new JeecgBootException("未配置 LLM_API_KEY，无法生成题库");
        }
        Date now = new Date();
        CoCollectTask task = new CoCollectTask();
        task.setId(MianshiIds.snowflake());
        task.setCreateBy(username);
        task.setCreateTime(now);
        task.setUpdateTime(now);
        task.setGroupName(StringUtils.defaultIfBlank(req.getGroupName(), category.getGroupName()));
        task.setCategoryId(category.getId());
        task.setCategoryName(category.getName());
        task.setSources("kb+upload");
        task.setKeyword(buildKeyword(materialIds.size(), extra.size()));
        task.setLimitNum(clampLimit(req.getLimitNum()));
        task.setPublishStatus(req.getPublishStatus() != null && req.getPublishStatus() == 1 ? 1 : 0);
        task.setStatus(CoCollectTask.RUNNING);
        task.setRawCount(0);
        task.setInsertedCount(0);
        task.setSkippedCount(0);
        task.setMessage("正在根据素材生成题目…");
        task.setStartedAt(now);
        if (!currentTaskId.compareAndSet(null, task.getId())) {
            throw new JeecgBootException("已有生成任务正在运行，请稍后再试");
        }
        try {
            save(task);
            progressHub.push(task);
            int followUpNum = clampFollowUp(req.getFollowUpNum());
            boolean extract = req.getExtractFromMaterial() == null || req.getExtractFromMaterial();
            boolean expand = req.getExpandFromMaterial() == null || req.getExpandFromMaterial();
            executor.submit(() -> {
                try {
                    runTask(task.getId(), category, username, materialIds, extra, followUpNum, extract, expand);
                } finally {
                    currentTaskId.compareAndSet(task.getId(), null);
                }
            });
            return task;
        } catch (RuntimeException e) {
            currentTaskId.compareAndSet(task.getId(), null);
            throw e;
        }
    }

    public CoCollectTask latest() {
        CoCollectTask task = getOne(new LambdaQueryWrapper<CoCollectTask>()
                .orderByDesc(CoCollectTask::getCreateTime)
                .last("LIMIT 1"), false);
        if (task != null) {
            task.setAlive(Objects.equals(task.getId(), currentTaskId.get()));
        }
        return task;
    }

    public boolean isAlive(String taskId) {
        return StringUtils.isNotBlank(taskId) && Objects.equals(taskId, currentTaskId.get());
    }

    private void runTask(String taskId, CoCategory category, String username,
                         List<String> materialIds, List<String> extraFiles,
                         int followUpNum, boolean extract, boolean expand) {
        CoCollectTask task = getById(taskId);
        if (task == null) {
            return;
        }
        RunCtx ctx = new RunCtx(task, category, username, followUpNum, extract, expand);
        try {
            for (String id : materialIds) {
                if (ctx.full()) {
                    break;
                }
                CoMaterial material = materialService.getById(id);
                if (material == null || StringUtils.isBlank(material.getFileUrl())) {
                    ctx.skipped++;
                    continue;
                }
                consumeFile(ctx, material.getName(), material.getFileUrl());
            }
            for (String url : extraFiles) {
                if (ctx.full()) {
                    break;
                }
                consumeFile(ctx, "额外截图", url);
            }
            if (ctx.inserted > 0) {
                categoryService.refreshArticleCount(category.getId());
            }
            task.setRawCount(ctx.raw);
            task.setInsertedCount(ctx.inserted);
            task.setSkippedCount(ctx.skipped);
            task.setStatus(ctx.inserted > 0 ? CoCollectTask.SUCCESS : CoCollectTask.FAIL);
            task.setFinishedAt(new Date());
            task.setUpdateTime(task.getFinishedAt());
            task.setMessage(buildMessage(category, ctx.inserted, ctx.skipped, ctx.raw, ctx.notes));
            updateById(task);
            progressHub.push(task);
        } catch (Exception e) {
            log.error("智能采集失败 task={}", taskId, e);
            task.setRawCount(ctx.raw);
            task.setInsertedCount(ctx.inserted);
            task.setSkippedCount(ctx.skipped);
            task.setStatus(CoCollectTask.FAIL);
            task.setFinishedAt(new Date());
            task.setUpdateTime(task.getFinishedAt());
            task.setMessage(StringUtils.abbreviate("生成失败：" + e.getMessage(), 500));
            updateById(task);
            progressHub.push(task);
        }
    }

    /**
     * 单份素材入口。读盘成功后按类型分流：
     * 图 → 视觉出题；PDF → {@link #consumePdf}；Word/txt/md → 抽字再 {@link #consumeTextChunks}。
     */
    private void consumeFile(RunCtx ctx, String label, String stored) {
        MaterialFileLoader.LoadedFile file = fileLoader.load(stored);
        if (file == null) {
            ctx.notes.add(label + " 文件读不到（OSS/本地路径无效）");
            persistProgress(ctx, label + " 读不到文件");
            return;
        }
        ctx.notes.add(file.name() + " 已读取 " + file.data().length + " 字节");
        persistProgress(ctx, "已读到「" + file.name() + "」" + file.data().length + " 字节");
        if (MaterialParser.isImage(file.name())) {
            consumeImage(ctx, file.name(), file.data(), MaterialParser.imageMime(file.name()));
            return;
        }
        if (MaterialParser.looksLikePdf(file.name(), file.data())) {
            consumePdf(ctx, file);
            return;
        }
        String text = MaterialParser.extractText(file.name(), file.data());
        if (StringUtils.length(text) < 40) {
            ctx.notes.add(file.name() + " 没有抽出可用正文");
            persistProgress(ctx, file.name() + " 没有抽出可用正文");
            return;
        }
        consumeTextChunks(ctx, file.name(), text);
    }

    /**
     * PDF 分路：
     * <ol>
     *   <li>前 3 页几乎没字 → 扫描件，逐页转 JPEG 识图</li>
     *   <li>能抽出字但几乎没有中文（乱码/水印）→ 当弱文本，改识图</li>
     *   <li>正常文字 PDF（Java集合面试题52道这类）→ 本地拆编号原题 + 按需丢模型</li>
     *   <li>文字路径整份 0 入库 → 再回退识图，避免黄条一直「产出 0」</li>
     * </ol>
     */
    private void consumePdf(RunCtx ctx, MaterialFileLoader.LoadedFile file) {
        persistProgress(ctx, "正在打开 PDF「" + file.name() + "」，判断是否扫描件…");
        try (MaterialParser.OpenPdf pdf = MaterialParser.openPdf(file.data())) {
            String sample = pdf.sampleText();
            log.info("PDF {} 共 {} 页，前3页文字 {} 字", file.name(), pdf.pageCount(), StringUtils.length(sample));
            if (pdf.scanned()) {
                ctx.notes.add(file.name() + " 扫描件 " + pdf.pageCount() + " 页，走视觉识图");
                consumeScannedPdf(ctx, file.name(), pdf);
                return;
            }
            String full = pdf.fullText();
            if (MaterialParser.OpenPdf.weakText(full)) {
                ctx.notes.add(file.name() + " 抽出的文字几乎没有中文，改走识图");
                consumeScannedPdf(ctx, file.name(), pdf);
                return;
            }
            int before = ctx.inserted;
            consumeTextChunks(ctx, file.name(), full);
            if (ctx.inserted == before && !ctx.full()) {
                ctx.notes.add(file.name() + " 文字路径没有入库，回退扫描识图");
                persistProgress(ctx, "「" + file.name() + "」文字没抽出题，改识图");
                consumeScannedPdf(ctx, file.name(), pdf);
            }
        } catch (Exception e) {
            log.warn("打开 PDF 失败 {}: {}", file.name(), e.getMessage());
            ctx.notes.add(file.name() + " 打开失败：" + e.getMessage());
            persistProgress(ctx, file.name() + " 打开失败");
        }
    }

    /** 扫描件 / 弱文本 PDF：逐页转压缩 JPEG，再走视觉模型。页数受 MAX_SCAN_PAGES 和题目上限限制。 */
    private void consumeScannedPdf(RunCtx ctx, String name, MaterialParser.OpenPdf pdf) {
        int total = pdf.pageCount();
        int maxPages = Math.min(total, Math.min(MAX_SCAN_PAGES, Math.max(1, properties.getMaxPages())));
        persistProgress(ctx, "「" + name + "」扫描件共 " + total + " 页，本次识图 " + maxPages + " 页");
        int before = ctx.inserted;
        for (int i = 0; i < maxPages; i++) {
            if (ctx.full()) {
                break;
            }
            persistProgress(ctx, "正在把「" + name + "」第 " + (i + 1) + "/" + maxPages
                    + " 页转成图片，已入库 " + ctx.inserted + "/" + ctx.task.getLimitNum());
            byte[] jpeg = pdf.pageJpeg(i);
            if (jpeg.length == 0) {
                ctx.notes.add(name + " 第" + (i + 1) + "页转图失败");
                continue;
            }
            persistProgress(ctx, "正在识别「" + name + "」第 " + (i + 1) + "/" + maxPages + " 页，已入库 " + ctx.inserted + "/" + ctx.task.getLimitNum());
            consumeImage(ctx, name + " 第" + (i + 1) + "页", jpeg, "image/jpeg");
        }
        ctx.notes.add(name + " 扫描件入库 " + (ctx.inserted - before) + " 题");
    }

    /**
     * 文字素材（Word/txt/可抽字的 PDF）：
     * <ol>
     *   <li>勾了「提取原题」时，先本地拆题（独立问句 / 编号问答 / 问：），不依赖模型</li>
     *   <li>勾了「扩展新题」，或本地一题都没拆到，再把正文切段丢给 LLM</li>
     * </ol>
     * 界面出现「第 X/4 段」只说明走了切段，不代表已经识别出题。
     */
    private void consumeTextChunks(RunCtx ctx, String name, String text) {
        if (StringUtils.length(text) < 40) {
            ctx.notes.add(name + " 没有抽出可用正文");
            persistProgress(ctx, name + " 没有抽出可用正文");
            return;
        }
        int before = ctx.inserted;
        int localGot = 0;
        if (ctx.extract) {
            List<CollectRawItem> local = CollectTextUtil.extractInterviewItems(
                    text, "kb", name, "", Math.min(40, Math.max(1, ctx.remain())));
            if (!local.isEmpty()) {
                persistProgress(ctx, "「" + name + "」本地拆出 " + local.size() + " 道原题，开始入库");
                log.info("采集本地拆题 file={} items={} textLen={}", name, local.size(), StringUtils.length(text));
                acceptQuestions(ctx, rawItemsToQuestions(local));
                localGot = ctx.inserted - before;
                ctx.notes.add(name + " 本地拆出原题入库 " + localGot + " 道");
            } else {
                log.info("采集本地拆题为空 file={} textLen={}", name, StringUtils.length(text));
            }
        }
        if (ctx.full()) {
            ctx.notes.add(name + " 文本入库 " + (ctx.inserted - before) + " 题");
            return;
        }
        boolean needLlm = ctx.expand || localGot == 0;
        if (needLlm) {
            List<String> chunks = chunk(text);
            for (int i = 0; i < chunks.size(); i++) {
                if (ctx.full()) {
                    break;
                }
                persistProgress(ctx, "正在处理「" + name + "」第" + (i + 1) + "/" + chunks.size()
                        + "段，已入库 " + ctx.inserted + "/" + ctx.task.getLimitNum());
                acceptQuestions(ctx, askText(ctx, name + " 第" + (i + 1) + "/" + chunks.size() + "段", chunks.get(i)));
            }
        }
        ctx.notes.add(name + " 文本入库 " + (ctx.inserted - before) + " 题");
    }

    /** 截图或扫描页：视觉模型出 JSON。空结果只记 notes，不增加 raw。 */
    private void consumeImage(RunCtx ctx, String label, byte[] image, String mime) {
        if (ctx.full()) {
            return;
        }
        if (image.length > MAX_IMAGE_BYTES) {
            ctx.notes.add(label + " 图片过大，已跳过");
            return;
        }
        int maxQ = ctx.maxQuestionsThisCall();
        JSONObject json = llmClient.chatVisionJson(
                generateSys(ctx.category.getName(), ctx.followUpNum, ctx.extract, ctx.expand, maxQ),
                "这是面试资料截图/扫描页。目标分类：" + ctx.category.getName() + "。还差 " + ctx.remain() + " 道入库。请识别题目并整理成题库。",
                image,
                StringUtils.defaultIfBlank(mime, "image/jpeg"),
                TEXT_MAX_TOKENS);
        List<JSONObject> rows = CollectLlmClient.jsonArray(json, "questions");
        if (rows.isEmpty()) {
            ctx.notes.add(label + " 视觉模型没有返回题目");
        }
        acceptQuestions(ctx, rows);
        persistProgress(ctx, "已处理「" + label + "」，入库 " + ctx.inserted + "/" + ctx.task.getLimitNum());
    }

    /** 一段正文调一次模型。空结果或坏 JSON 不会增加 raw，调用方只记 notes。 */
    private List<JSONObject> askText(RunCtx ctx, String label, String snippet) {
        int maxQ = ctx.maxQuestionsThisCall();
        String raw = llmClient.chat(properties.getStrongModel(),
                generateSys(ctx.category.getName(), ctx.followUpNum, ctx.extract, ctx.expand, maxQ),
                "目标分类：" + ctx.category.getName() + "\n还差 " + ctx.remain() + " 道入库。\n素材「" + label + "」：\n" + snippet,
                TEXT_MAX_TOKENS);
        JSONObject json = CollectLlmClient.parseJsonObject(raw);
        List<JSONObject> rows = CollectLlmClient.jsonArray(json, "questions");
        if (rows.isEmpty()) {
            log.warn("采集文本段无题目 label={} raw={}", label, StringUtils.abbreviate(StringUtils.defaultString(raw), 160));
            ctx.notes.add(label + " 模型没有返回题目：" + StringUtils.abbreviate(StringUtils.defaultString(raw), 80));
        }
        return rows;
    }

    /** 本地拆出的原题转成和 LLM 相同的 JSON，走同一条 {@link #acceptQuestions}。 */
    private List<JSONObject> rawItemsToQuestions(List<CollectRawItem> items) {
        List<JSONObject> rows = new ArrayList<>();
        for (CollectRawItem item : items) {
            JSONObject q = new JSONObject();
            q.put("title", item.getTitle());
            q.put("content", item.getContent());
            q.put("sourceType", "extracted");
            if (StringUtils.isNotBlank(item.getDifficulty())) {
                q.put("difficulty", item.getDifficulty());
            }
            if (item.getTags() != null && !item.getTags().isEmpty()) {
                q.put("tags", item.getTags());
            }
            if (item.getKnowledgePoints() != null && !item.getKnowledgePoints().isEmpty()) {
                q.put("knowledgePoints", item.getKnowledgePoints());
            }
            rows.add(q);
        }
        return rows;
    }

    /**
     * 过滤并入库。标题最短 4 字，与 {@link CollectTextUtil#looksLikeQuestion} 对齐，
     * 避免「什么是集合」这种合集原题被当成废题跳过。
     */
    private void acceptQuestions(RunCtx ctx, List<JSONObject> rows) {
        Date now = new Date();
        int status = ctx.task.getPublishStatus() == null ? 0 : ctx.task.getPublishStatus();
        for (JSONObject q : rows) {
            if (ctx.full()) {
                return;
            }
            ctx.raw++;
            String title = CollectTextUtil.cleanTitle(q.getString("title"));
            String content = mergeContent(q);
            if (title.length() < 4 || content.length() < 20 || !CollectTextUtil.looksLikeQuestion(title)
                    || CollectTextUtil.looksLikeEmbeddedExample(title, content)) {
                ctx.skipped++;
                continue;
            }
            String key = ctx.category.getId() + ":" + CollectTextUtil.normalizeTitleKey(title);
            if (!ctx.seen.add(key)) {
                ctx.skipped++;
                continue;
            }
            long exists = questionService.count(new LambdaQueryWrapper<CoQuestion>()
                    .eq(CoQuestion::getCategoryId, ctx.category.getId())
                    .eq(CoQuestion::getTitle, title));
            if (exists > 0) {
                ctx.skipped++;
                continue;
            }
            CoQuestion question = new CoQuestion();
            question.setId(MianshiIds.snowflake());
            question.setCreateBy(StringUtils.defaultIfBlank(ctx.username, "collector"));
            question.setCreateTime(now);
            question.setTitle(title);
            question.setCategoryId(ctx.category.getId());
            question.setCategoryName(ctx.category.getName());
            List<String> tags = stringList(q.get("tags"));
            tags.add(ctx.category.getName());
            String sourceType = q.getString("sourceType");
            if ("extracted".equals(sourceType)) {
                tags.add("素材原题");
            } else if ("generated".equals(sourceType)) {
                tags.add("AI扩展");
            }
            question.setTags(CollectTextUtil.dumpsJsonList(tags, 500));
            question.setDifficulty(CollectTextUtil.mapDifficulty(q.getString("difficulty"), title, false));
            question.setHot("高频".equals(question.getDifficulty()) ? 1 : 0);
            question.setContent(content);
            String spoken = CollectTextUtil.cleanMarkdown(q.getString("interviewAnswer"));
            question.setInterviewAnswer(spoken.length() >= 12 ? spoken : CollectTextUtil.spokenAnswer(content));
            List<String> kps = stringList(q.get("knowledgePoints"));
            question.setKnowledgePoints(CollectTextUtil.dumpsJsonList(kps.isEmpty() ? tags : kps, 1000));
            question.setViewCount(0);
            question.setStatus(status);
            questionService.save(question);
            ctx.inserted++;
        }
    }

    /** 写库并 SSE 推管理端。黄条文案来自 live；已入库/产出/跳过来自 task 三个计数。 */
    private void persistProgress(RunCtx ctx, String live) {
        ctx.task.setRawCount(ctx.raw);
        ctx.task.setInsertedCount(ctx.inserted);
        ctx.task.setSkippedCount(ctx.skipped);
        ctx.task.setMessage(StringUtils.abbreviate(live, 1000));
        ctx.task.setUpdateTime(new Date());
        updateById(ctx.task);
        progressHub.push(ctx.task);
        log.info("采集进度 task={} inserted={}/{} raw={} skipped={} msg={}", ctx.task.getId(), ctx.inserted, ctx.task.getLimitNum(), ctx.raw, ctx.skipped, live);
    }

    private String generateSys(String categoryName, int followUpNum, boolean extract, boolean expand, int maxQuestions) {
        String mode;
        if (extract && expand) {
            mode = "先提取素材里已有的面试题，再根据素材知识点扩展新题。";
        } else if (extract) {
            mode = "只提取素材里已经出现的面试题，不要编造新题。";
        } else {
            mode = "不要照抄原题，根据素材知识点扩展新的面试题。";
        }
        return """
                你是面试题库编辑。根据用户提供的学习素材，为目标分类「%s」生成结构化面试题。
                %s
                只输出 JSON：{"questions":[{"title":"面试题题干","content":"标准答案Markdown","interviewAnswer":"30秒口述版","difficulty":"初级|中级|高级|高频","tags":["标签"],"knowledgePoints":["知识点"],"sourceType":"extracted或generated","followUps":[{"question":"追问","answer":"追问答案"}]}]}
                要求：
                1. 题干要像面试官在问，能单独拿来面试。
                2. 答案要正确、结构清楚，不要广告和目录。
                3. 每题生成 %d 个面试官追问及答案。
                4. 无关该分类的题丢掉。
                5. 本段最多 %d 道。没有合格题就返回 {"questions":[]}。
                6. 素材里「1. 什么是集合」这种编号问答，title 用原题干，content 用紧随其后的答案，sourceType=extracted。
                7. 不要把答案、示例、提示模板、伪代码里的「问题：…回答：…」拆成独立面试题，那是举例不是原题。
                8. 如果素材是单独成行、以问号结尾的题干（如「什么是 Advanced RAG？」），title 用该行原文，content 用下一题之前的正文。
                """.formatted(categoryName, mode, followUpNum, maxQuestions);
    }

    private String mergeContent(JSONObject q) {
        String content = CollectTextUtil.cleanMarkdown(q.getString("content"));
        JSONArray followUps = q.getJSONArray("followUps");
        if (followUps == null || followUps.isEmpty()) {
            return content;
        }
        StringBuilder sb = new StringBuilder(content);
        sb.append("\n\n## 面试官可能追问\n");
        for (int i = 0; i < followUps.size(); i++) {
            JSONObject item = followUps.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String fq = StringUtils.trimToEmpty(item.getString("question"));
            String fa = CollectTextUtil.cleanMarkdown(item.getString("answer"));
            if (fq.isEmpty()) {
                continue;
            }
            sb.append("\n**").append(fq).append("**\n\n").append(fa).append("\n");
        }
        return sb.toString();
    }

    /** 按 CHUNK_SIZE 切段，段与段重叠 200 字，避免一道问答被从中间切断。 */
    private List<String> chunk(String text) {
        List<String> out = new ArrayList<>();
        String body = text.trim();
        int from = 0;
        while (from < body.length() && out.size() < MAX_CHUNKS) {
            int to = Math.min(body.length(), from + CHUNK_SIZE);
            out.add(body.substring(from, to));
            if (to >= body.length()) {
                break;
            }
            from = to - 200;
        }
        return out;
    }

    private List<String> stringList(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o != null && StringUtils.isNotBlank(o.toString())) {
                    out.add(o.toString().trim());
                }
            }
        }
        return out;
    }

    private List<String> splitFiles(String extraFiles) {
        List<String> out = new ArrayList<>();
        if (StringUtils.isBlank(extraFiles)) {
            return out;
        }
        for (String part : extraFiles.split("[,，]")) {
            String url = part.trim();
            if (!url.isEmpty()) {
                out.add(url);
            }
        }
        return out;
    }

    private String buildKeyword(int kbCount, int extraCount) {
        return "知识库" + kbCount + "个 + 额外截图" + extraCount + "张";
    }

    private String buildMessage(CoCategory category, int inserted, int skipped, int raw, List<String> notes) {
        String hint = inserted > 0
                ? "。默认下架，请到「题目管理」抽检后再启用。"
                : "。没有入库。";
        String extra = notes == null || notes.isEmpty() ? "" : " " + String.join("；", notes);
        return "写入「" + category.getName() + "」" + inserted + " 题，跳过 " + skipped
                + "，模型产出 " + raw + hint + extra;
    }

    private int clampLimit(Integer limit) {
        if (limit == null) {
            return 20;
        }
        return Math.max(5, Math.min(80, limit));
    }

    private int clampFollowUp(Integer n) {
        if (n == null) {
            return 3;
        }
        return Math.max(0, Math.min(5, n));
    }

    /** 单次采集任务的运行时状态。extract/expand 对应管理端两个勾选。 */
    private static final class RunCtx {
        final CoCollectTask task;
        final CoCategory category;
        final String username;
        final int followUpNum;
        /** 从素材里抠已有原题（本地正则 + 模型 extracted） */
        final boolean extract;
        /** 按素材知识点让模型扩新题 */
        final boolean expand;
        final Set<String> seen = new LinkedHashSet<>();
        final List<String> notes = new ArrayList<>();
        /** 进入验收的条数，对应界面「产出」 */
        int raw;
        int inserted;
        int skipped;

        RunCtx(CoCollectTask task, CoCategory category, String username,
               int followUpNum, boolean extract, boolean expand) {
            this.task = task;
            this.category = category;
            this.username = username;
            this.followUpNum = followUpNum;
            this.extract = extract;
            this.expand = expand;
        }

        boolean full() {
            return inserted >= task.getLimitNum();
        }

        int remain() {
            return Math.max(0, task.getLimitNum() - inserted);
        }

        int maxQuestionsThisCall() {
            return Math.min(10, Math.max(1, remain()));
        }
    }
}
