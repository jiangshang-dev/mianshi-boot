package org.jeecg.modules.mall.controller.admin;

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
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.mall.entity.CoMallCategory;
import org.jeecg.modules.mall.entity.CoMallProduct;
import org.jeecg.modules.mall.service.CoMallCategoryService;
import org.jeecg.modules.mall.service.CoMallProductService;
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
@Tag(name = "码上Offer-商城商品分类")
@RestController
@RequestMapping("/mianshi/mallCategory")
public class CoMallCategoryAdminController extends JeecgController<CoMallCategory, CoMallCategoryService> {

    @Autowired
    private CoMallProductService productService;

    @Operation(summary = "商品分类-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoMallCategory>> list(CoMallCategory query,
                                              @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                              @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                              HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getName()) && !query.getName().contains("*")) {
            query.setName("*" + query.getName().trim() + "*");
        }
        QueryWrapper<CoMallCategory> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByAsc("sort_no");
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "商品分类-全部上架")
    @GetMapping("/listAll")
    public Result<List<CoMallCategory>> listAll() {
        return Result.OK(service.listOnSale());
    }

    @AutoLog(value = "商品分类-添加")
    @Operation(summary = "商品分类-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoMallCategory entity) {
        fillDefaults(entity, true);
        service.save(entity);
        log.info("新增商城分类 id={} name={}", entity.getId(), entity.getName());
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "商品分类-编辑")
    @Operation(summary = "商品分类-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoMallCategory entity) {
        fillDefaults(entity, false);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "商品分类-删除")
    @Operation(summary = "商品分类-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        long used = productService.lambdaQuery().eq(CoMallProduct::getCategoryId, id).count();
        if (used > 0) {
            throw new JeecgBootException("该分类下还有商品，无法删除");
        }
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "商品分类-批量删除")
    @Operation(summary = "商品分类-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        for (String id : ids.split(",")) {
            if (StringUtils.isBlank(id)) {
                continue;
            }
            long used = productService.lambdaQuery().eq(CoMallProduct::getCategoryId, id.trim()).count();
            if (used > 0) {
                throw new JeecgBootException("分类下还有商品，无法删除");
            }
        }
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "商品分类-详情")
    @GetMapping("/queryById")
    public Result<CoMallCategory> queryById(@RequestParam String id) {
        CoMallCategory entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    private void fillDefaults(CoMallCategory entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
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
