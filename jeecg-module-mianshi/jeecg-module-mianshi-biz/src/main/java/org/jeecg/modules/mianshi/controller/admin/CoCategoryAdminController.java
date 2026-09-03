package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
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
import org.jeecg.modules.mianshi.service.CoCategoryGroupService;
import org.jeecg.modules.mianshi.service.CoCategoryService;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-题库分类")
@RestController
@RequestMapping("/mianshi/category")
public class CoCategoryAdminController extends JeecgController<CoCategory, CoCategoryService> {

    @Autowired
    private CoCategoryGroupService categoryGroupService;

    @Operation(summary = "题库分类-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoCategory>> list(CoCategory query, @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize, HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getName()) && !query.getName().contains("*")) {
            query.setName("*" + query.getName().trim() + "*");
        }
        QueryWrapper<CoCategory> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoCategory> page = service.page(new Page<>(pageNo, pageSize), qw);
        service.fillArticleCounts(page.getRecords());
        return Result.OK(page);
    }

    @GetMapping("/listAll")
    public Result<java.util.List<CoCategory>> listAll(@RequestParam(name = "groupName", required = false) String groupName) {
        return Result.OK(service.list(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CoCategory>()
                .eq(CoCategory::getStatus, 1)
                .eq(StringUtils.isNotBlank(groupName), CoCategory::getGroupName, groupName)
                .orderByAsc(CoCategory::getGroupName)
                .orderByAsc(CoCategory::getOrderNum)));
    }

    @AutoLog(value = "题库分类-添加")
    @Operation(summary = "题库分类-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoCategory entity) {
        fillDefaults(entity, true);
        service.save(entity);
        categoryGroupService.evictAppCategoryCache();
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "题库分类-编辑")
    @Operation(summary = "题库分类-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoCategory entity) {
        fillDefaults(entity, false);
        service.updateById(entity);
        categoryGroupService.evictAppCategoryCache();
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "题库分类-删除")
    @Operation(summary = "题库分类-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        categoryGroupService.evictAppCategoryCache();
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "题库分类-批量删除")
    @Operation(summary = "题库分类-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        categoryGroupService.evictAppCategoryCache();
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "题库分类-详情")
    @GetMapping("/queryById")
    public Result<CoCategory> queryById(@RequestParam String id) {
        CoCategory entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoCategory query) {
        return super.exportXls(request, query, CoCategory.class, "题库分类");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        Result<?> result = super.importExcel(request, response, CoCategory.class);
        categoryGroupService.evictAppCategoryCache();
        return result;
    }

    private void fillDefaults(CoCategory entity, boolean isAdd) {
        if (isAdd) {
            entity.setId(MianshiIds.snowflake());
        }
        if (StringUtils.isBlank(entity.getSource())) {
            entity.setSource("remote_api");
        }
        if (StringUtils.isBlank(entity.getPath())) {
            entity.setPath(entity.getId());
        }
        if (StringUtils.isBlank(entity.getGroupName())) {
            entity.setGroupName("技能");
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getOrderNum() == null) {
            entity.setOrderNum(0);
        }
        if (entity.getArticleCount() == null) {
            entity.setArticleCount(0);
        }
        entity.setParentId(null);
    }
}
