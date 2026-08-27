package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.mianshi.entity.CoMaterial;
import org.jeecg.modules.mianshi.service.CoMaterialService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@Tag(name = "码上Offer-知识库")
@RestController
@RequestMapping("/mianshi/material")
public class CoMaterialAdminController {

    private final CoMaterialService materialService;

    public CoMaterialAdminController(CoMaterialService materialService) {
        this.materialService = materialService;
    }

    @Operation(summary = "知识库-分页")
    @GetMapping("/list")
    public Result<IPage<CoMaterial>> list(CoMaterial query,
                                          @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                          @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                          HttpServletRequest req) {
        QueryWrapper<CoMaterial> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(materialService.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "知识库-下拉选项")
    @GetMapping("/options")
    public Result<List<CoMaterial>> options() {
        return Result.OK(materialService.list(new LambdaQueryWrapper<CoMaterial>()
                .orderByDesc(CoMaterial::getCreateTime)
                .last("LIMIT 200")));
    }

    @Operation(summary = "知识库-详情")
    @GetMapping("/queryById")
    public Result<CoMaterial> queryById(@RequestParam String id) {
        CoMaterial entity = materialService.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @AutoLog(value = "知识库-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoMaterial entity) {
        materialService.saveMaterial(entity, currentUsername());
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "知识库-编辑")
    @PutMapping("/edit")
    public Result<String> edit(@RequestBody CoMaterial entity) {
        materialService.saveMaterial(entity, currentUsername());
        return Result.OK("编辑成功!");
    }

    @PostMapping("/edit")
    public Result<String> editPost(@RequestBody CoMaterial entity) {
        return edit(entity);
    }

    @AutoLog(value = "知识库-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        materialService.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "知识库-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        materialService.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    private String currentUsername() {
        Object principal = SecurityUtils.getSubject().getPrincipal();
        if (principal instanceof LoginUser user) {
            return user.getUsername();
        }
        return "admin";
    }
}
