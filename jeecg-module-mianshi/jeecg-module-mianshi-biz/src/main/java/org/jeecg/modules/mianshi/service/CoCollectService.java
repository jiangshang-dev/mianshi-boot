package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.mianshi.collect.CollectContext;
import org.jeecg.modules.mianshi.collect.CollectHttp;
import org.jeecg.modules.mianshi.collect.CollectRawItem;
import org.jeecg.modules.mianshi.collect.CollectTextUtil;
import org.jeecg.modules.mianshi.collect.CsdnCollector;
import org.jeecg.modules.mianshi.collect.GithubInterviewCollector;
import org.jeecg.modules.mianshi.collect.LeetCodeCollector;
import org.jeecg.modules.mianshi.collect.NowcoderCollector;
import org.jeecg.modules.mianshi.collect.QuestionCollector;
import org.jeecg.modules.mianshi.config.CoCollectProperties;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoCollectTask;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.jeecg.modules.mianshi.mapper.CoCollectTaskMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.CoCollectRunRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CoCollectService extends ServiceImpl<CoCollectTaskMapper, CoCollectTask> {

    private static final Set<String> ALLOWED_SOURCES = Set.of("github", "leetcode", "nowcoder", "csdn");

    private final CoCategoryService categoryService;
    private final CoQuestionService questionService;
    private final CoCollectProperties properties;
    private final Map<String, QuestionCollector> collectors;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "co-collect");
        t.setDaemon(true);
        return t;
    });

    public CoCollectService(CoCategoryService categoryService,
                            CoQuestionService questionService,
                            CoCollectProperties properties) {
        this.categoryService = categoryService;
        this.questionService = questionService;
        this.properties = properties;
        this.collectors = Map.of(
                "github", new GithubInterviewCollector(),
                "leetcode", new LeetCodeCollector(),
                "nowcoder", new NowcoderCollector(),
                "csdn", new CsdnCollector()
        );
    }

    public CoCollectTask start(CoCollectRunRequest req, String username) {
        if (req == null || StringUtils.isBlank(req.getCategoryId())) {
            throw new JeecgBootException("请先选择要写入的分类");
        }
        CoCategory category = categoryService.getById(req.getCategoryId());
        if (category == null) {
            throw new JeecgBootException("分类不存在");
        }
        List<String> sources = normalizeSources(req.getSources());
        if (sources.isEmpty()) {
            throw new JeecgBootException("请至少选择一个数据源");
        }
        if (count(new LambdaQueryWrapper<CoCollectTask>().eq(CoCollectTask::getStatus, CoCollectTask.RUNNING)) > 0) {
            throw new JeecgBootException("已有采集任务正在运行，请稍后再试");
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
        task.setSources(String.join(",", sources));
        task.setKeyword(StringUtils.trimToEmpty(req.getKeyword()));
        task.setLimitNum(clampLimit(req.getLimitNum()));
        task.setPublishStatus(req.getPublishStatus() != null && req.getPublishStatus() == 1 ? 1 : 0);
        task.setStatus(CoCollectTask.RUNNING);
        task.setRawCount(0);
        task.setInsertedCount(0);
        task.setSkippedCount(0);
        task.setMessage("正在采集…");
        task.setStartedAt(now);
        save(task);

        executor.submit(() -> runTask(task.getId(), category, sources, username));
        return task;
    }

    public CoCollectTask latest() {
        return getOne(new LambdaQueryWrapper<CoCollectTask>()
                .orderByDesc(CoCollectTask::getCreateTime)
                .last("LIMIT 1"), false);
    }

    private void runTask(String taskId, CoCategory category, List<String> sources, String username) {
        CoCollectTask task = getById(taskId);
        if (task == null) {
            return;
        }
        CollectHttp http = new CollectHttp(properties);
        CollectContext ctx = CollectContext.builder()
                .category(category)
                .keyword(task.getKeyword())
                .limit(task.getLimitNum())
                .http(http)
                .properties(properties)
                .notes(new ArrayList<>())
                .build();
        List<CollectRawItem> rawItems = new ArrayList<>();
        Map<String, Integer> sourceStats = new LinkedHashMap<>();
        try {
            for (String source : sources) {
                QuestionCollector collector = collectors.get(source);
                if (collector == null) {
                    continue;
                }
                log.info("智能采集开始 source={} category={}", source, category.getName());
                List<CollectRawItem> got = collector.collect(ctx);
                sourceStats.put(source, got.size());
                rawItems.addAll(got);
            }
            int inserted = 0;
            int skipped = 0;
            Set<String> seen = new LinkedHashSet<>();
            Date now = new Date();
            int status = task.getPublishStatus() == null ? 0 : task.getPublishStatus();
            for (CollectRawItem item : rawItems) {
                String title = CollectTextUtil.cleanTitle(item.getTitle());
                String content = CollectTextUtil.cleanMarkdown(item.getContent());
                if (title.length() < 6 || content.length() < 30) {
                    skipped++;
                    continue;
                }
                if (!"leetcode".equals(item.getSource()) && !"github".equals(item.getSource())
                        && !CollectTextUtil.looksLikeQuestion(title)) {
                    skipped++;
                    continue;
                }
                String dedupe = category.getId() + ":" + CollectTextUtil.normalizeTitleKey(title);
                if (!seen.add(dedupe)) {
                    skipped++;
                    continue;
                }
                long exists = questionService.count(new LambdaQueryWrapper<CoQuestion>()
                        .eq(CoQuestion::getCategoryId, category.getId())
                        .eq(CoQuestion::getTitle, title));
                if (exists > 0) {
                    skipped++;
                    continue;
                }
                CoQuestion question = new CoQuestion();
                question.setId(MianshiIds.snowflake());
                question.setCreateBy(StringUtils.defaultIfBlank(username, "collector"));
                question.setCreateTime(now);
                question.setTitle(title);
                question.setCategoryId(category.getId());
                question.setCategoryName(category.getName());
                List<String> tags = new ArrayList<>(item.getTags());
                tags.add(category.getName());
                question.setTags(CollectTextUtil.dumpsJsonList(tags, 500));
                String difficulty = CollectTextUtil.mapDifficulty(item.getDifficulty(), title, item.isHot());
                question.setDifficulty(difficulty);
                question.setHot(item.isHot() || "高频".equals(difficulty) ? 1 : 0);
                question.setContent(content);
                question.setInterviewAnswer(CollectTextUtil.spokenAnswer(content));
                List<String> kps = item.getKnowledgePoints().isEmpty() ? tags : item.getKnowledgePoints();
                question.setKnowledgePoints(CollectTextUtil.dumpsJsonList(kps, 1000));
                question.setViewCount(0);
                question.setStatus(status);
                questionService.save(question);
                inserted++;
            }
            if (inserted > 0) {
                categoryService.refreshArticleCount(category.getId());
            }
            task.setRawCount(rawItems.size());
            task.setInsertedCount(inserted);
            task.setSkippedCount(skipped);
            task.setStatus(CoCollectTask.SUCCESS);
            task.setFinishedAt(new Date());
            task.setUpdateTime(task.getFinishedAt());
            task.setMessage(buildMessage(category, sourceStats, inserted, skipped, rawItems.size(), ctx.getNotes()));
            updateById(task);
        } catch (Exception e) {
            log.error("智能采集失败 task={}", taskId, e);
            task.setRawCount(rawItems.size());
            task.setStatus(CoCollectTask.FAIL);
            task.setFinishedAt(new Date());
            task.setUpdateTime(task.getFinishedAt());
            task.setMessage(StringUtils.abbreviate("采集失败：" + e.getMessage(), 500));
            updateById(task);
        }
    }

    private String buildMessage(CoCategory category, Map<String, Integer> sourceStats, int inserted, int skipped, int raw, List<String> notes) {
        String stats = sourceStats.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("，"));
        String hint;
        if (inserted > 0) {
            hint = "。默认下架，请到「题目管理」按分类筛选后启用。";
        } else if (raw > 0) {
            hint = "。抓到了但没入库：不是问答格式、教程被过滤，或同分类已有相同标题。";
        } else {
            hint = "。没有抓到题目，数据库未新增。前端/Java 请勾选开源题库；力扣只适合算法分类。";
        }
        String extra = (notes == null || notes.isEmpty()) ? "" : " " + String.join("；", notes);
        return "写入「" + category.getName() + "」" + inserted + " 题，跳过 " + skipped
                + "，原始 " + raw + "（" + stats + "）" + hint + extra;
    }

    private List<String> normalizeSources(List<String> sources) {
        if (sources == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String source : sources) {
            if (ALLOWED_SOURCES.contains(source) && !out.contains(source)) {
                out.add(source);
            }
        }
        return out;
    }

    private int clampLimit(Integer limit) {
        if (limit == null) {
            return 30;
        }
        return Math.max(5, Math.min(80, limit));
    }
}
