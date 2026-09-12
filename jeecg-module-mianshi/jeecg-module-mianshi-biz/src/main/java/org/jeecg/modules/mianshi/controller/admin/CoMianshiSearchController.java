package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.jeecg.modules.mianshi.service.CoCategoryService;
import org.jeecg.modules.mianshi.service.CoQuestionService;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 题库全量同步到 ES（经 MQ）
 */
@Slf4j
@Tag(name = "题库同步es")
@RestController
@RequestMapping("/mianshi/question")
@RequiredArgsConstructor
public class CoMianshiSearchController {

    private static final int PAGE_SIZE = 200;

    private final CoQuestionService questionService;
    private final CoCategoryService categoryService;
    private final SearchSyncProducer searchSyncProducer;

    @AutoLog(value = "题库-全量同步ES")
    @Operation(summary = "同步全部题目到 ES")
    @PostMapping("/syncEs")
    public Result<String> syncEs() {
        Map<String, String> catNames = loadCategoryNames();
        long total = 0;
        long pageNo = 1;
        while (true) {
            IPage<CoQuestion> page = questionService.page(new Page<>(pageNo, PAGE_SIZE));
            List<CoQuestion> rows = page.getRecords();
            if (rows == null || rows.isEmpty()) {
                break;
            }
            for (CoQuestion q : rows) {
                if (q == null || StringUtils.isBlank(q.getId())) {
                    continue;
                }
                String catName = StringUtils.defaultIfBlank(q.getCategoryName(),
                        catNames.getOrDefault(q.getCategoryId(), ""));
                searchSyncProducer.sendSave(SearchSyncMessages.question(
                        q.getId(), q.getTitle(), q.getContent(), q.getTags(), catName, q.getStatus()));
                total++;
            }
            if (pageNo >= page.getPages()) {
                break;
            }
            pageNo++;
        }
        log.info("题库全量同步 ES 完成，投递 {} 条", total);
        return Result.OK("已投递 " + total + " 道题目到搜索同步队列");
    }

    private Map<String, String> loadCategoryNames() {
        Map<String, String> names = new HashMap<>();
        for (CoCategory cat : categoryService.list()) {
            names.put(cat.getId(), cat.getName());
        }
        return names;
    }
}
