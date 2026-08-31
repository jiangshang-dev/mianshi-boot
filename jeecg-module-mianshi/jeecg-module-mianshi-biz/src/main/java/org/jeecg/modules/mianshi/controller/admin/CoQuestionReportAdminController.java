package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.modules.mianshi.entity.CoQuestionReport;
import org.jeecg.modules.mianshi.service.CoQuestionReportService;
import org.jeecg.modules.mianshi.service.CoUserLookupService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-题目纠错")
@RestController
@RequestMapping("/mianshi/questionReport")
@RequiredArgsConstructor
public class CoQuestionReportAdminController extends JeecgController<CoQuestionReport, CoQuestionReportService> {

    private final CoUserLookupService userLookupService;

    @Operation(summary = "题目纠错-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoQuestionReport>> list(CoQuestionReport query,
                                                @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                HttpServletRequest req) {
        return Result.OK(userLookupService.queryPage(query, pageNo, pageSize, req, service));
    }

    @Operation(summary = "题目纠错-详情")
    @GetMapping("/queryById")
    public Result<CoQuestionReport> queryById(@RequestParam String id) {
        CoQuestionReport entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        userLookupService.fillUsernames(java.util.List.of(entity));
        return Result.OK(entity);
    }

    @AutoLog(value = "题目纠错-改状态")
    @Operation(summary = "题目纠错-改状态")
    @PutMapping("/updateStatus")
    public Result<String> updateStatus(@RequestParam String id,
                                       @RequestParam Integer status,
                                       @RequestParam(required = false) String remark) {
        service.updateStatus(id, status, remark);
        return Result.OK("状态更新成功");
    }

    @AutoLog(value = "题目纠错-编辑")
    @Operation(summary = "题目纠错-编辑")
    @PostMapping("/edit")
    public Result<String> edit(@RequestBody CoQuestionReport entity) {
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "题目纠错-删除")
    @Operation(summary = "题目纠错-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "题目纠错-批量删除")
    @Operation(summary = "题目纠错-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }
}
