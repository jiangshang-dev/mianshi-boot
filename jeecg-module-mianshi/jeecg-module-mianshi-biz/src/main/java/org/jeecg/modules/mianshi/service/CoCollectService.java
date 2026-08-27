package org.jeecg.modules.mianshi.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.mianshi.collect.CollectLlmClient;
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
 * 知识库 + 额外截图 → 大模型出题/答案/追问 → 下架入库。不上网搜索。
 * 边生成边入库，达到数量上限立刻停；进度通过 SSE 推给管理端。
 */
@Slf4j
@Service
public class CoCollectService extends ServiceImpl<CoCollectTaskMapper, CoCollectTask> {

    private static final int CHUNK_SIZE = 6000;
    private static final int MAX_CHUNKS = 4;
    private static final int MAX_IMAGE_BYTES = 4 * 1024 * 1024;
    /** 扫描件最多识这么多页，达到题目上限会提前停 */
    private static final int MAX_SCAN_PAGES = 16;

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
            consumeTextChunks(ctx, file.name(), pdf.fullText());
        } catch (Exception e) {
            log.warn("打开 PDF 失败 {}: {}", file.name(), e.getMessage());
            ctx.notes.add(file.name() + " 打开失败：" + e.getMessage());
            persistProgress(ctx, file.name() + " 打开失败");
        }
    }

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

    private void consumeTextChunks(RunCtx ctx, String name, String text) {
        if (StringUtils.length(text) < 40) {
            ctx.notes.add(name + " 没有抽出可用正文");
            persistProgress(ctx, name + " 没有抽出可用正文");
            return;
        }
        List<String> chunks = chunk(text);
        int before = ctx.inserted;
        for (int i = 0; i < chunks.size(); i++) {
            if (ctx.full()) {
                break;
            }
            persistProgress(ctx, "正在处理「" + name + "」第" + (i + 1) + "/" + chunks.size()
                    + "段，已入库 " + ctx.inserted + "/" + ctx.task.getLimitNum());
            acceptQuestions(ctx, askText(ctx, name + " 第" + (i + 1) + "/" + chunks.size() + "段", chunks.get(i)));
        }
        ctx.notes.add(name + " 文本入库 " + (ctx.inserted - before) + " 题");
    }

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
                2200);
        List<JSONObject> rows = CollectLlmClient.jsonArray(json, "questions");
        if (rows.isEmpty()) {
            ctx.notes.add(label + " 视觉模型没有返回题目");
        }
        acceptQuestions(ctx, rows);
        persistProgress(ctx, "已处理「" + label + "」，入库 " + ctx.inserted + "/" + ctx.task.getLimitNum());
    }

    private List<JSONObject> askText(RunCtx ctx, String label, String snippet) {
        int maxQ = ctx.maxQuestionsThisCall();
        String raw = llmClient.chat(properties.getStrongModel(),
                generateSys(ctx.category.getName(), ctx.followUpNum, ctx.extract, ctx.expand, maxQ),
                "目标分类：" + ctx.category.getName() + "\n还差 " + ctx.remain() + " 道入库。\n素材「" + label + "」：\n" + snippet,
                2200);
        JSONObject json = CollectLlmClient.parseJsonObject(raw);
        List<JSONObject> rows = CollectLlmClient.jsonArray(json, "questions");
        if (rows.isEmpty()) {
            ctx.notes.add(label + " 模型没有返回题目：" + StringUtils.abbreviate(StringUtils.defaultString(raw), 80));
        }
        return rows;
    }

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
            if (title.length() < 6 || content.length() < 30 || !CollectTextUtil.looksLikeQuestion(title)) {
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

    private static final class RunCtx {
        final CoCollectTask task;
        final CoCategory category;
        final String username;
        final int followUpNum;
        final boolean extract;
        final boolean expand;
        final Set<String> seen = new LinkedHashSet<>();
        final List<String> notes = new ArrayList<>();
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
