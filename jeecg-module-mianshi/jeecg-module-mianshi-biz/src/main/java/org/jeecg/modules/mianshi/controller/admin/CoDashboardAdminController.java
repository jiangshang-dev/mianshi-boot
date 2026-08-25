package org.jeecg.modules.mianshi.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoDashboardService;
import org.jeecg.modules.mianshi.vo.dashboard.CoDashboardOverviewVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoRankItemVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoTrendPointVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoWorkbenchVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "码上Offer-运营看板")
@RestController
@RequestMapping("/mianshi/dashboard")
@RequiredArgsConstructor
public class CoDashboardAdminController {

    private final CoDashboardService dashboardService;

    @Operation(summary = "运营概览")
    @GetMapping("/overview")
    public Result<CoDashboardOverviewVO> overview() {
        return Result.OK(dashboardService.getOverview());
    }

    @Operation(summary = "工作台")
    @GetMapping("/workbench")
    public Result<CoWorkbenchVO> workbench() {
        return Result.OK(dashboardService.getWorkbench());
    }

    @Operation(summary = "用户增长")
    @GetMapping("/userTrend")
    public Result<List<CoTrendPointVO>> userTrend(@RequestParam(defaultValue = "7") Integer days) {
        return Result.OK(dashboardService.getUserTrend(days));
    }

    @Operation(summary = "学习活跃")
    @GetMapping("/studyTrend")
    public Result<List<CoTrendPointVO>> studyTrend(@RequestParam(defaultValue = "7") Integer days) {
        return Result.OK(dashboardService.getStudyTrend(days));
    }

    @Operation(summary = "模拟面试趋势")
    @GetMapping("/interviewTrend")
    public Result<List<CoTrendPointVO>> interviewTrend(@RequestParam(defaultValue = "7") Integer days) {
        return Result.OK(dashboardService.getInterviewTrend(days));
    }

    @Operation(summary = "热门分类")
    @GetMapping("/hotCategories")
    public Result<List<CoRankItemVO>> hotCategories(@RequestParam(defaultValue = "7") Integer limit) {
        return Result.OK(dashboardService.getHotCategories(limit));
    }

    @Operation(summary = "薄弱知识点")
    @GetMapping("/weakTopics")
    public Result<List<CoRankItemVO>> weakTopics(@RequestParam(defaultValue = "7") Integer limit) {
        return Result.OK(dashboardService.getWeakTopics(limit));
    }
}
