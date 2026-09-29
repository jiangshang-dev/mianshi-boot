package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.mianshi.util.MianshiIds;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.jeecg.modules.mianshi.service.CoCategoryService;
import org.jeecg.modules.mianshi.service.CoQuestionService;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

import static org.jeecg.common.constant.RedisConstant.QUESTION_DETAIL;

@Slf4j
@Tag(name = "码上Offer-题目管理")
@RestController
@RequestMapping("/mianshi/question")
public class CoQuestionAdminController extends JeecgController<CoQuestion, CoQuestionService> {

    @Resource
    private RedisUtil redisUtil;
    @Autowired
    private CoCategoryService categoryService;

    /** 题目增删改后发 MQ 更新 ES */
    @Autowired
    private SearchSyncProducer searchSyncProducer;

    @Operation(summary = "题目管理-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoQuestion>> list(CoQuestion query,
                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                    HttpServletRequest req) {
        QueryWrapper<CoQuestion> qw = buildQuery(query, req);
        IPage<CoQuestion> page = service.page(new Page<>(pageNo, pageSize), qw);
        service.fillCategoryMeta(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "题目管理-添加")
    @Operation(summary = "题目管理-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoQuestion entity) {
        if (StringUtils.isBlank(entity.getId()) || !MianshiIds.isNumericId(entity.getId())) {
            entity.setId(MianshiIds.snowflake());
        }
        fillCategory(entity, true);
        service.save(entity);
        // 清除题目详情缓存
        redisUtil.removeAll(QUESTION_DETAIL + entity.getId());
        categoryService.refreshArticleCount(entity.getCategoryId());
        // 同步题目到搜索索引
        publishQuestionSearch(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "题目管理-编辑")
    @Operation(summary = "题目管理-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoQuestion entity) {
        CoQuestion old = service.getById(entity.getId());
        fillCategory(entity, false);
        service.updateById(entity);
        String catId = StringUtils.defaultIfBlank(entity.getCategoryId(), old != null ? old.getCategoryId() : null);
        categoryService.refreshArticleCount(catId);
        if (old != null && StringUtils.isNotBlank(old.getCategoryId())
                && StringUtils.isNotBlank(entity.getCategoryId())
                && !old.getCategoryId().equals(entity.getCategoryId())) {
            categoryService.refreshArticleCount(old.getCategoryId());
        }
        // 清除题目详情缓存
        redisUtil.removeAll(QUESTION_DETAIL + entity.getId());
        // 编辑后同步搜索索引
        publishQuestionSearch(service.getById(entity.getId()));
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "题目管理-删除")
    @Operation(summary = "题目管理-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        CoQuestion old = service.getById(id);
        service.removeById(id);
        // 清除题目详情缓存
        redisUtil.removeAll(QUESTION_DETAIL + id);
        if (old != null) {
            categoryService.refreshArticleCount(old.getCategoryId());
        }
        // 删除题目索引
        searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_QUESTION, id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "题目管理-批量删除")
    @Operation(summary = "题目管理-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        java.util.List<String> idList = Arrays.asList(ids.split(","));
        java.util.List<CoQuestion> olds = service.listByIds(idList);
        service.removeByIds(idList);
        olds.stream()
                .map(CoQuestion::getCategoryId)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .forEach(categoryService::refreshArticleCount);
        // 批量删除索引
        for (String id : idList) {
            searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_QUESTION, id);
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "题目管理-详情")
    @GetMapping("/queryById")
    public Result<CoQuestion> queryById(@RequestParam String id) {
        CoQuestion entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        service.fillCategoryMeta(entity);
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoQuestion query) {
        return super.exportXls(request, query, CoQuestion.class, "题目管理");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoQuestion.class);
    }

    private void fillCategory(CoQuestion entity, boolean isAdd) {
        if (isAdd) {
            if (entity.getStatus() == null) {
                entity.setStatus(1);
            }
            if (entity.getHot() == null) {
                entity.setHot(0);
            }
            if (entity.getViewCount() == null) {
                entity.setViewCount(0);
            }
        }
        if (StringUtils.isBlank(entity.getCategoryId())) {
            return;
        }
        CoCategory cat = categoryService.getById(entity.getCategoryId());
        if (cat != null) {
            entity.setCategoryName(cat.getName());
        }
    }

    /**
     * 题目写入/更新搜索索引 MQ
     */
    private void publishQuestionSearch(CoQuestion q) {
        if (q == null || StringUtils.isBlank(q.getId())) {
            return;
        }
        searchSyncProducer.sendSave(SearchSyncMessages.question(
                q.getId(), q.getTitle(), q.getContent(), q.getTags(), q.getCategoryName(), q.getStatus()));
    }

    private QueryWrapper<CoQuestion> buildQuery(CoQuestion query, HttpServletRequest req) {
        String group = query.getCategoryGroup();
        query.setCategoryGroup(null);

        if (StringUtils.isNotBlank(query.getTitle()) && !query.getTitle().contains("*")) {
            query.setTitle("*" + query.getTitle().trim() + "*");
        }
        QueryWrapper<CoQuestion> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        if (StringUtils.isNotBlank(group) && StringUtils.isBlank(query.getCategoryId())) {
            java.util.List<String> ids = categoryService.listIdsByGroup(group);
            if (ids.isEmpty()) {
                qw.eq("id", "0");
            } else {
                qw.in("category_id", ids);
            }
        }
        return qw;
    }
}
