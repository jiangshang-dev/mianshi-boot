package org.jeecg.modules.book.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.book.entity.CoBook;
import org.jeecg.modules.book.entity.CoBookCategory;
import org.jeecg.modules.book.service.CoBookCategoryService;
import org.jeecg.modules.book.service.CoBookService;
import org.jeecg.modules.book.util.BookIds;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Tag(name = "码上Offer-技术图书")
@RestController
@RequestMapping("/mianshi/book")
public class CoBookAdminController extends JeecgController<CoBook, CoBookService> {

    @Autowired
    private CoBookCategoryService categoryService;

    /** 图书增删改后发 MQ，供 ES 搜索索引消费 */
    @Autowired
    private SearchSyncProducer searchSyncProducer;

    @Operation(summary = "图书-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoBook>> list(CoBook query,
                                      @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                      @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                      HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getTitle()) && !query.getTitle().contains("*")) {
            query.setTitle("*" + query.getTitle().trim() + "*");
        }
        QueryWrapper<CoBook> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoBook> page = service.page(new Page<>(pageNo, pageSize), qw);
        fillCategoryNames(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "图书-添加")
    @Operation(summary = "图书-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoBook entity) {
        fillDefaults(entity, true);
        service.save(entity);
        // 新增图书后同步搜索索引
        publishBookSearch(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "图书-编辑")
    @Operation(summary = "图书-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoBook entity) {
        if (StringUtils.isBlank(entity.getId())) {
            throw new JeecgBootException("缺少图书ID");
        }
        CoBook db = service.getById(entity.getId());
        if (db == null) {
            throw new JeecgBootException("图书不存在");
        }
        if (StringUtils.isBlank(entity.getTitle())) {
            if (entity.getRecommend() != null) {
                db.setRecommend(entity.getRecommend() == 1 ? 1 : 0);
            }
            if (entity.getFeatured() != null) {
                db.setFeatured(entity.getFeatured() == 1 ? 1 : 0);
            }
            if (entity.getStatus() != null) {
                db.setStatus(entity.getStatus());
            }
            db.setUpdateTime(new Date());
            service.updateById(db);
            // 局部字段更新也要同步 ES（尤其是上下架）
            publishBookSearch(db);
            return Result.OK("更新成功!");
        }
        fillDefaults(entity, false);
        if (entity.getRecommend() == null) {
            entity.setRecommend(db.getRecommend());
        }
        if (entity.getFeatured() == null) {
            entity.setFeatured(db.getFeatured());
        }
        service.updateById(entity);
        // 完整编辑后同步搜索索引
        publishBookSearch(service.getById(entity.getId()));
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "图书-删除")
    @Operation(summary = "图书-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        // 删除图书：通知 ES 删文档
        searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_BOOK, id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "图书-批量删除")
    @Operation(summary = "图书-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        java.util.List<String> idList = Arrays.asList(ids.split(","));
        service.removeByIds(idList);
        // 批量删除逐条发 MQ
        for (String id : idList) {
            searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_BOOK, id);
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "图书-详情")
    @GetMapping("/queryById")
    public Result<CoBook> queryById(@RequestParam String id) {
        CoBook entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        fillCategoryNames(List.of(entity));
        return Result.OK(entity);
    }

    private void fillDefaults(CoBook entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(BookIds.snowflake());
        }
        if (StringUtils.isBlank(entity.getTitle())) {
            throw new JeecgBootException("请填写书名");
        }
        if (StringUtils.isBlank(entity.getCategoryId())) {
            throw new JeecgBootException("请选择分类");
        }
        if (categoryService.getById(entity.getCategoryId()) == null) {
            throw new JeecgBootException("分类不存在");
        }
        if (StringUtils.isBlank(entity.getPdfUrl())) {
            throw new JeecgBootException("请上传图书文件");
        }
        entity.setPdfUrl(firstFile(entity.getPdfUrl()));
        if (StringUtils.isBlank(entity.getAuthorName())) {
            entity.setAuthorName("码上 Offer");
        }
        if (entity.getRecommend() == null) {
            entity.setRecommend(0);
        }
        if (entity.getFeatured() == null) {
            entity.setFeatured(1);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getSortNo() == null) {
            entity.setSortNo(0);
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
            entity.setViewCount(0);
            entity.setLikeCount(0);
            if (entity.getPageCount() == null) {
                entity.setPageCount(0);
            }
        }
        if (StringUtils.isNotBlank(entity.getCoverUrl())) {
            entity.setCoverUrl(firstFile(entity.getCoverUrl()));
        }
        entity.setUpdateTime(now);
    }

    private static String firstFile(String raw) {
        if (StringUtils.isBlank(raw)) {
            return raw;
        }
        String text = raw.trim();
        if (text.startsWith("[") && text.contains("url")) {
            int i = text.indexOf("\"url\"");
            if (i < 0) {
                i = text.indexOf("url");
            }
            int colon = text.indexOf(':', i);
            int q1 = text.indexOf('"', colon + 1);
            int q2 = q1 >= 0 ? text.indexOf('"', q1 + 1) : -1;
            if (q1 >= 0 && q2 > q1) {
                return text.substring(q1 + 1, q2);
            }
        }
        if (text.contains(",")) {
            return text.split(",")[0].trim();
        }
        return text;
    }

    private void fillCategoryNames(List<CoBook> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<String, String> names = new HashMap<>();
        for (CoBookCategory cat : categoryService.list()) {
            names.put(cat.getId(), cat.getName());
        }
        for (CoBook row : rows) {
            row.setCategoryName(names.getOrDefault(row.getCategoryId(), ""));
        }
    }

    /**
     * 组装图书搜索消息并投递 MQ
     */
    private void publishBookSearch(CoBook book) {
        // 空对象不处理
        if (book == null || StringUtils.isBlank(book.getId())) {
            return;
        }
        // 解析分类名
        String catName = book.getCategoryName();
        if (StringUtils.isBlank(catName) && StringUtils.isNotBlank(book.getCategoryId())) {
            CoBookCategory cat = categoryService.getById(book.getCategoryId());
            catName = cat != null ? cat.getName() : "";
        }
        // 发 SAVE（status!=1 时消费端会转删除）
        searchSyncProducer.sendSave(SearchSyncMessages.book(
                book.getId(), book.getTitle(), book.getSubtitle(), book.getAuthorName(),
                catName, book.getCoverUrl(), book.getTag(), book.getStatus()));
    }
}
