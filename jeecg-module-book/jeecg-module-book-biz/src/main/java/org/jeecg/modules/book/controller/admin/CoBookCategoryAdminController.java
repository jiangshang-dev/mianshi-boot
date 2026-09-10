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
import java.util.List;

@Slf4j
@Tag(name = "码上Offer-图书分类")
@RestController
@RequestMapping("/mianshi/bookCategory")
public class CoBookCategoryAdminController extends JeecgController<CoBookCategory, CoBookCategoryService> {

    @Autowired
    private CoBookService bookService;

    @Operation(summary = "图书分类-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoBookCategory>> list(CoBookCategory query,
                                              @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                              @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                              HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getName()) && !query.getName().contains("*")) {
            query.setName("*" + query.getName().trim() + "*");
        }
        QueryWrapper<CoBookCategory> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByAsc("sort_no");
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "图书分类-全部上架")
    @GetMapping("/listAll")
    public Result<List<CoBookCategory>> listAll() {
        return Result.OK(service.lambdaQuery()
                .eq(CoBookCategory::getStatus, 1)
                .orderByAsc(CoBookCategory::getSortNo)
                .list());
    }

    @AutoLog(value = "图书分类-添加")
    @Operation(summary = "图书分类-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoBookCategory entity) {
        fillDefaults(entity, true);
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "图书分类-编辑")
    @Operation(summary = "图书分类-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoBookCategory entity) {
        if (StringUtils.isBlank(entity.getName()) && StringUtils.isNotBlank(entity.getId())) {
            CoBookCategory db = service.getById(entity.getId());
            if (db == null) {
                throw new JeecgBootException("分类不存在");
            }
            if (entity.getStatus() != null) {
                db.setStatus(entity.getStatus());
            }
            db.setUpdateTime(new Date());
            service.updateById(db);
            return Result.OK("编辑成功!");
        }
        fillDefaults(entity, false);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "图书分类-删除")
    @Operation(summary = "图书分类-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        long used = bookService.lambdaQuery().eq(CoBook::getCategoryId, id).count();
        if (used > 0) {
            throw new JeecgBootException("该分类下还有图书，无法删除");
        }
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "图书分类-批量删除")
    @Operation(summary = "图书分类-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "图书分类-详情")
    @GetMapping("/queryById")
    public Result<CoBookCategory> queryById(@RequestParam String id) {
        CoBookCategory entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    private void fillDefaults(CoBookCategory entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(BookIds.snowflake());
        }
        if (StringUtils.isBlank(entity.getName())) {
            throw new JeecgBootException("请填写分类名");
        }
        if (entity.getSortNo() == null) {
            entity.setSortNo(0);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
        }
        entity.setUpdateTime(now);
    }
}
