package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mianshi.entity.CoAppUser;
import org.jeecg.modules.mianshi.service.CoAppUserService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-App用户")
@RestController
@RequestMapping("/mianshi/appUser")
public class CoAppUserAdminController extends JeecgController<CoAppUser, CoAppUserService> {

    @Operation(summary = "App用户-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoAppUser>> list(CoAppUser query,
                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                    HttpServletRequest req) {
        QueryWrapper<CoAppUser> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "App用户-添加")
    @Operation(summary = "App用户-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoAppUser entity) {
        if (entity.getAiEnabled() == null) {
            entity.setAiEnabled(1);
        }
        if (entity.getAiViolateCount() == null) {
            entity.setAiViolateCount(0);
        }
        if (entity.getCommentEnabled() == null) {
            entity.setCommentEnabled(1);
        }
        if (entity.getCommentViolateCount() == null) {
            entity.setCommentViolateCount(0);
        }
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "App用户-编辑")
    @Operation(summary = "App用户-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoAppUser entity) {
        if (entity.getAiEnabled() != null && entity.getAiEnabled() == 1) {
            entity.setAiViolateCount(0);
        }
        if (entity.getCommentEnabled() != null && entity.getCommentEnabled() == 1) {
            entity.setCommentViolateCount(0);
        }
        service.applyMemberPatch(entity);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "App用户-删除")
    @Operation(summary = "App用户-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "App用户-批量删除")
    @Operation(summary = "App用户-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "App用户-详情")
    @GetMapping("/queryById")
    public Result<CoAppUser> queryById(@RequestParam String id) {
        CoAppUser entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoAppUser query) {
        return super.exportXls(request, query, CoAppUser.class, "App用户");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoAppUser.class);
    }
}
