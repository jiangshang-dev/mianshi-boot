package org.jeecg.modules.resource.controller.admin;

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
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.resource.entity.CoNavSite;
import org.jeecg.modules.resource.service.ICoNavCategoryService;
import org.jeecg.modules.resource.service.ICoNavSiteService;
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

@Slf4j
@Tag(name = "码上Offer-导航站点")
@RestController
@RequestMapping("/mianshi/navSite")
public class CoNavSiteAdminController extends JeecgController<CoNavSite, ICoNavSiteService> {

    @Autowired
    private ICoNavCategoryService categoryService;

    @Operation(summary = "导航站点-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoNavSite>> list(CoNavSite query,
                                         @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                         @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                         HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getName()) && !query.getName().contains("*")) {
            query.setName("*" + query.getName().trim() + "*");
        }
        QueryWrapper<CoNavSite> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByAsc("sort_no");
        IPage<CoNavSite> page = service.page(new Page<>(pageNo, pageSize), qw);
        java.util.Map<String, String> categoryNames = categoryService.list().stream()
                .collect(java.util.stream.Collectors.toMap(
                        org.jeecg.modules.resource.entity.CoNavCategory::getId,
                        org.jeecg.modules.resource.entity.CoNavCategory::getName,
                        (a, b) -> a));
        page.getRecords().forEach(site ->
                site.setCategoryName(categoryNames.getOrDefault(site.getCategoryId(), site.getCategoryId())));
        return Result.OK(page);
    }

    @AutoLog(value = "导航站点-添加")
    @Operation(summary = "导航站点-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoNavSite entity) {
        if (StringUtils.isBlank(entity.getId())) {
            entity.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        }
        if (entity.getStatus() == null) entity.setStatus(1);
        if (entity.getSortNo() == null) entity.setSortNo(0);
        entity.setCreateTime(new Date());
        entity.setUpdateTime(new Date());
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "导航站点-编辑")
    @Operation(summary = "导航站点-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoNavSite entity) {
        entity.setUpdateTime(new Date());
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "导航站点-删除")
    @Operation(summary = "导航站点-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "导航站点-批量删除")
    @Operation(summary = "导航站点-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "导航站点-详情")
    @GetMapping("/queryById")
    public Result<CoNavSite> queryById(@RequestParam String id) {
        CoNavSite entity = service.getById(id);
        return entity == null ? Result.error("未找到对应数据") : Result.OK(entity);
    }
}
