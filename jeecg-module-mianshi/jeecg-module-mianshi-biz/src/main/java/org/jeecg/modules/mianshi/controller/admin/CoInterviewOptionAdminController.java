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
import org.jeecg.modules.mianshi.entity.CoInterviewOption;
import org.jeecg.modules.mianshi.service.CoInterviewOptionService;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;
import java.util.Date;

@Slf4j
@Tag(name = "码上Offer-面试选项")
@RestController
@RequestMapping("/mianshi/interviewOption")
public class CoInterviewOptionAdminController extends JeecgController<CoInterviewOption, CoInterviewOptionService> {

    @Operation(summary = "面试选项-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoInterviewOption>> list(CoInterviewOption query,
                                                 @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                 @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                 HttpServletRequest req) {
        QueryWrapper<CoInterviewOption> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "面试选项-添加")
    @Operation(summary = "面试选项-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoInterviewOption entity) {
        fillDefaults(entity, true);
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "面试选项-编辑")
    @Operation(summary = "面试选项-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoInterviewOption entity) {
        fillDefaults(entity, false);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "面试选项-删除")
    @Operation(summary = "面试选项-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "面试选项-批量删除")
    @Operation(summary = "面试选项-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "面试选项-详情")
    @GetMapping("/queryById")
    public Result<CoInterviewOption> queryById(@RequestParam String id) {
        CoInterviewOption entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoInterviewOption query) {
        return super.exportXls(request, query, CoInterviewOption.class, "面试选项");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoInterviewOption.class);
    }

    private void fillDefaults(CoInterviewOption entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(MianshiIds.snowflake());
        }
        if (StringUtils.isBlank(entity.getOptionType())) {
            entity.setOptionType(CoInterviewOptionService.TYPE_ROLE);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getOrderNum() == null) {
            entity.setOrderNum(0);
        }
        if (entity.getIsDefault() == null) {
            entity.setIsDefault(0);
        }
        if (CoInterviewOptionService.TYPE_ROLE.equals(entity.getOptionType())
                && StringUtils.isBlank(entity.getInterviewerTitle())
                && StringUtils.isNotBlank(entity.getName())) {
            entity.setInterviewerTitle("资深" + entity.getName() + "面试官");
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
        }
        entity.setUpdateTime(now);
    }
}
