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
import org.jeecg.modules.mianshi.entity.CoUserQuestionProgress;
import org.jeecg.modules.mianshi.service.CoUserQuestionProgressService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-掌握进度")
@RestController
@RequestMapping("/mianshi/progress")
public class CoUserQuestionProgressAdminController extends JeecgController<CoUserQuestionProgress, CoUserQuestionProgressService> {

    @Operation(summary = "掌握进度-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoUserQuestionProgress>> list(CoUserQuestionProgress query,
                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                    HttpServletRequest req) {
        QueryWrapper<CoUserQuestionProgress> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "掌握进度-添加")
    @Operation(summary = "掌握进度-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoUserQuestionProgress entity) {
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "掌握进度-编辑")
    @Operation(summary = "掌握进度-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoUserQuestionProgress entity) {
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "掌握进度-删除")
    @Operation(summary = "掌握进度-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "掌握进度-批量删除")
    @Operation(summary = "掌握进度-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "掌握进度-详情")
    @GetMapping("/queryById")
    public Result<CoUserQuestionProgress> queryById(@RequestParam String id) {
        CoUserQuestionProgress entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoUserQuestionProgress query) {
        return super.exportXls(request, query, CoUserQuestionProgress.class, "掌握进度");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoUserQuestionProgress.class);
    }
}
