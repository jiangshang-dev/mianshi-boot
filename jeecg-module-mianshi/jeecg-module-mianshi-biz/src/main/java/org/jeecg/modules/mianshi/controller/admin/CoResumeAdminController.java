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
import org.jeecg.modules.mianshi.entity.CoResume;
import org.jeecg.modules.mianshi.service.CoResumeService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-简历管理")
@RestController
@RequestMapping("/mianshi/resume")
public class CoResumeAdminController extends JeecgController<CoResume, CoResumeService> {

    @Operation(summary = "简历管理-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoResume>> list(CoResume query,
                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                    HttpServletRequest req) {
        QueryWrapper<CoResume> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "简历管理-添加")
    @Operation(summary = "简历管理-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoResume entity) {
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "简历管理-编辑")
    @Operation(summary = "简历管理-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoResume entity) {
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "简历管理-删除")
    @Operation(summary = "简历管理-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "简历管理-批量删除")
    @Operation(summary = "简历管理-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "简历管理-详情")
    @GetMapping("/queryById")
    public Result<CoResume> queryById(@RequestParam String id) {
        CoResume entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoResume query) {
        return super.exportXls(request, query, CoResume.class, "简历管理");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoResume.class);
    }
}
