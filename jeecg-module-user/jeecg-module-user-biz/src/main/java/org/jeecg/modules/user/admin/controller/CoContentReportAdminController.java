package org.jeecg.modules.user.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.user.entity.CoContentReport;
import org.jeecg.modules.user.service.CoContentReportService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

@Slf4j
@Tag(name = "内容举报管理")
@RestController
@RequestMapping("/sys/co/contentReport")
@RequiredArgsConstructor
public class CoContentReportAdminController {

    private final CoContentReportService service;

    @Operation(summary = "内容举报-分页")
    @GetMapping("/list")
    public Result<IPage<CoContentReport>> list(CoContentReport query,
                                               @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                               @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                               HttpServletRequest req) {
        QueryWrapper<CoContentReport> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoContentReport> page = service.page(new Page<>(pageNo, pageSize), qw);
        service.fillUsers(page.getRecords());
        return Result.OK(page);
    }

    @Operation(summary = "内容举报-详情")
    @GetMapping("/queryById")
    public Result<CoContentReport> queryById(@RequestParam String id) {
        CoContentReport row = service.getById(id);
        if (row == null) {
            return Result.error("记录不存在");
        }
        service.fillUsers(List.of(row));
        return Result.OK(row);
    }

    @AutoLog(value = "内容举报-改状态")
    @Operation(summary = "内容举报-改状态")
    @PutMapping("/updateStatus")
    public Result<String> updateStatus(@RequestParam String id, @RequestParam Integer status) {
        CoContentReport row = service.getById(id);
        if (row == null) {
            return Result.error("记录不存在");
        }
        row.setStatus(status);
        row.setUpdateTime(new Date());
        service.updateById(row);
        log.info("内容举报改状态 id={} status={}", id, status);
        return Result.OK("ok");
    }

    @AutoLog(value = "内容举报-删除")
    @Operation(summary = "内容举报-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功");
    }

    @AutoLog(value = "内容举报-批量删除")
    @Operation(summary = "内容举报-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功");
    }
}
