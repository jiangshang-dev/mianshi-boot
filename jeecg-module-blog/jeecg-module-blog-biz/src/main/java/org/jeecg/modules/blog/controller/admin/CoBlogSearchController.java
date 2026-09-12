package org.jeecg.modules.blog.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.blog.entity.CoBlogArticle;
import org.jeecg.modules.blog.entity.CoBlogCategory;
import org.jeecg.modules.blog.service.CoBlogArticleService;
import org.jeecg.modules.blog.service.CoBlogCategoryService;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 专栏文章全量同步到 ES（经 MQ）
 */
@Slf4j
@Tag(name = "专栏同步es")
@RestController
@RequestMapping("/mianshi/blogArticle")
@RequiredArgsConstructor
public class CoBlogSearchController {

    private static final int PAGE_SIZE = 200;

    private final CoBlogArticleService articleService;
    private final CoBlogCategoryService categoryService;
    private final SearchSyncProducer searchSyncProducer;

    @AutoLog(value = "专栏-全量同步ES")
    @Operation(summary = "同步全部专栏文章到 ES")
    @PostMapping("/syncEs")
    public Result<String> syncEs() {
        Map<String, String> catNames = loadCategoryNames();
        long total = 0;
        long pageNo = 1;
        while (true) {
            IPage<CoBlogArticle> page = articleService.page(new Page<>(pageNo, PAGE_SIZE));
            List<CoBlogArticle> rows = page.getRecords();
            if (rows == null || rows.isEmpty()) {
                break;
            }
            for (CoBlogArticle article : rows) {
                if (article == null || StringUtils.isBlank(article.getId())) {
                    continue;
                }
                String catName = StringUtils.defaultIfBlank(article.getCategoryName(),
                        catNames.getOrDefault(article.getCategoryId(), ""));
                searchSyncProducer.sendSave(SearchSyncMessages.blog(
                        article.getId(), article.getTitle(), article.getSummary(), article.getAuthorName(),
                        catName, article.getCoverUrl(), article.getStatus()));
                total++;
            }
            if (pageNo >= page.getPages()) {
                break;
            }
            pageNo++;
        }
        log.info("专栏全量同步 ES 完成，投递 {} 条", total);
        return Result.OK("已投递 " + total + " 篇专栏到搜索同步队列");
    }

    private Map<String, String> loadCategoryNames() {
        Map<String, String> names = new HashMap<>();
        for (CoBlogCategory cat : categoryService.list()) {
            names.put(cat.getId(), cat.getName());
        }
        return names;
    }
}
