package org.jeecg.modules.book.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.book.entity.CoBook;
import org.jeecg.modules.book.entity.CoBookCategory;
import org.jeecg.modules.book.service.CoBookCategoryService;
import org.jeecg.modules.book.service.CoBookService;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 技术图书全量同步到 ES（经 MQ）
 */
@Slf4j
@Tag(name = "技术图书同步es")
@RestController
@RequestMapping("/mianshi/book")
@RequiredArgsConstructor
public class CoBookSearchController {

    private static final int PAGE_SIZE = 200;

    private final CoBookService bookService;
    private final CoBookCategoryService categoryService;
    private final SearchSyncProducer searchSyncProducer;

    @AutoLog(value = "图书-全量同步ES")
    @Operation(summary = "同步全部图书到 ES")
    @PostMapping("/syncEs")
    public Result<String> syncEs() {
        Map<String, String> catNames = loadCategoryNames();
        long total = 0;
        long pageNo = 1;
        while (true) {
            IPage<CoBook> page = bookService.page(new Page<>(pageNo, PAGE_SIZE));
            List<CoBook> rows = page.getRecords();
            if (rows == null || rows.isEmpty()) {
                break;
            }
            for (CoBook book : rows) {
                if (book == null || StringUtils.isBlank(book.getId())) {
                    continue;
                }
                String catName = StringUtils.defaultIfBlank(book.getCategoryName(),
                        catNames.getOrDefault(book.getCategoryId(), ""));
                searchSyncProducer.sendSave(SearchSyncMessages.book(
                        book.getId(), book.getTitle(), book.getSubtitle(), book.getAuthorName(),
                        catName, book.getCoverUrl(), book.getTag(), book.getStatus()));
                total++;
            }
            if (pageNo >= page.getPages()) {
                break;
            }
            pageNo++;
        }
        log.info("图书全量同步 ES 完成，投递 {} 条", total);
        return Result.OK("已投递 " + total + " 本图书到搜索同步队列");
    }

    private Map<String, String> loadCategoryNames() {
        Map<String, String> names = new HashMap<>();
        for (CoBookCategory cat : categoryService.list()) {
            names.put(cat.getId(), cat.getName());
        }
        return names;
    }
}
