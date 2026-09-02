package org.jeecg.modules.forum.controller.admin;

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
import org.jeecg.modules.forum.entity.CoForumCategory;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.forum.service.CoForumCategoryService;
import org.jeecg.modules.forum.service.CoForumPostService;
import org.jeecg.modules.forum.util.ForumIds;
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
@Tag(name = "码上Offer-广场分类")
@RestController
@RequestMapping("/mianshi/forumCategory")
public class CoForumCategoryAdminController extends JeecgController<CoForumCategory, CoForumCategoryService> {

    @Autowired
    private CoForumPostService postService;

    @Operation(summary = "广场分类-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoForumCategory>> list(CoForumCategory query,
                                               @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                               @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                               HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getName()) && !query.getName().contains("*")) {
            query.setName("*" + query.getName().trim() + "*");
        }
        QueryWrapper<CoForumCategory> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "广场分类-全部上架")
    @GetMapping("/listAll")
    public Result<List<CoForumCategory>> listAll() {
        return Result.OK(service.lambdaQuery()
                .eq(CoForumCategory::getStatus, 1)
                .orderByAsc(CoForumCategory::getSortNo)
                .list());
    }

    @AutoLog(value = "广场分类-添加")
    @Operation(summary = "广场分类-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoForumCategory entity) {
        fillDefaults(entity, true);
        service.save(entity);
        log.info("新增广场分类 id={} name={}", entity.getId(), entity.getName());
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "广场分类-编辑")
    @Operation(summary = "广场分类-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoForumCategory entity) {
        fillDefaults(entity, false);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "广场分类-删除")
    @Operation(summary = "广场分类-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        long used = postService.lambdaQuery().eq(CoForumPost::getCategoryId, id).count();
        if (used > 0) {
            throw new JeecgBootException("该分类下还有主帖，无法删除");
        }
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "广场分类-批量删除")
    @Operation(summary = "广场分类-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "广场分类-详情")
    @GetMapping("/queryById")
    public Result<CoForumCategory> queryById(@RequestParam String id) {
        CoForumCategory entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    private void fillDefaults(CoForumCategory entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(ForumIds.snowflake());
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
