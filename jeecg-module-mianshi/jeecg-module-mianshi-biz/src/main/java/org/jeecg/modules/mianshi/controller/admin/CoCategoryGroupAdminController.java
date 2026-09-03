package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.jeecg.modules.mianshi.entity.CoCategoryGroup;
import org.jeecg.modules.mianshi.service.CoCategoryGroupService;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;
import java.util.Date;

@Slf4j
@Tag(name = "码上Offer-分类分区")
@RestController
@RequestMapping("/mianshi/categoryGroup")
public class CoCategoryGroupAdminController extends JeecgController<CoCategoryGroup, CoCategoryGroupService> {

    @Operation(summary = "分类分区-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoCategoryGroup>> list(CoCategoryGroup query,
                                               @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                               @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                               HttpServletRequest req) {
        QueryWrapper<CoCategoryGroup> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @GetMapping("/listAll")
    public Result<java.util.List<CoCategoryGroup>> listAll() {
        return Result.OK(service.listEnabled());
    }

    @AutoLog(value = "分类分区-添加")
    @Operation(summary = "分类分区-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoCategoryGroup entity) {
        fillDefaults(entity, true);
        assertNameUnique(entity.getName(), null);
        service.save(entity);
        service.evictAppCategoryCache();
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "分类分区-编辑")
    @Operation(summary = "分类分区-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoCategoryGroup entity) {
        CoCategoryGroup old = service.getById(entity.getId());
        if (old == null) {
            return Result.error("未找到对应数据");
        }
        entity.setUpdateTime(new Date());
        if (StringUtils.isNotBlank(entity.getName())) {
            assertNameUnique(entity.getName(), entity.getId());
        }
        service.updateById(entity);
        if (StringUtils.isNotBlank(entity.getName()) && !StringUtils.equals(old.getName(), entity.getName())) {
            service.renameAndCascade(old.getName(), entity.getName());
        }
        service.evictAppCategoryCache();
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "分类分区-删除")
    @Operation(summary = "分类分区-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        CoCategoryGroup old = service.getById(id);
        if (old != null) {
            service.assertDeletable(old.getName());
        }
        service.removeById(id);
        service.evictAppCategoryCache();
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "分类分区-批量删除")
    @Operation(summary = "分类分区-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        for (String id : ids.split(",")) {
            CoCategoryGroup old = service.getById(id);
            if (old != null) {
                service.assertDeletable(old.getName());
            }
        }
        service.removeByIds(Arrays.asList(ids.split(",")));
        service.evictAppCategoryCache();
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "分类分区-详情")
    @GetMapping("/queryById")
    public Result<CoCategoryGroup> queryById(@RequestParam String id) {
        CoCategoryGroup entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoCategoryGroup query) {
        return super.exportXls(request, query, CoCategoryGroup.class, "分类分区");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        Result<?> result = super.importExcel(request, response, CoCategoryGroup.class);
        service.evictAppCategoryCache();
        return result;
    }

    private void fillDefaults(CoCategoryGroup entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(MianshiIds.snowflake());
        }
        if (StringUtils.isBlank(entity.getTitle())) {
            entity.setTitle(entity.getName());
        }
        if (StringUtils.isBlank(entity.getBgColor())) {
            entity.setBgColor(CoCategoryGroupService.DEFAULT_BG);
        }
        if (StringUtils.isBlank(entity.getTextColor())) {
            entity.setTextColor(CoCategoryGroupService.DEFAULT_TEXT);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getOrderNum() == null) {
            entity.setOrderNum(0);
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
        }
        entity.setUpdateTime(now);
    }

    private void assertNameUnique(String name, String excludeId) {
        if (StringUtils.isBlank(name)) {
            throw new org.jeecg.common.exception.JeecgBootException("分区编码不能为空");
        }
        long n = service.count(new LambdaQueryWrapper<CoCategoryGroup>()
                .eq(CoCategoryGroup::getName, name.trim())
                .ne(StringUtils.isNotBlank(excludeId), CoCategoryGroup::getId, excludeId));
        if (n > 0) {
            throw new org.jeecg.common.exception.JeecgBootException("分区编码已存在：" + name);
        }
    }
}
