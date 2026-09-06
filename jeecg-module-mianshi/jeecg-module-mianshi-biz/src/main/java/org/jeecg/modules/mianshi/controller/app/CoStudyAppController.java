package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.mianshi.service.CoStudyService;
import org.jeecg.modules.mianshi.vo.StudyViewRequest;
import org.jeecg.modules.mianshi.vo.TodayStudyVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class CoStudyAppController {

    private final CoStudyService studyService;

    @AutoLog(value = "App学习-今日统计")
    @Operation(summary = "今日学习统计")
    @GetMapping("/today")
    public Result<TodayStudyVo> today(@RequestParam(required = false) String userId) {
        return Result.OK(studyService.getToday(userId));
    }

    @AutoLog(value = "App学习-浏览题目")
    @Operation(summary = "记录浏览题目")
    @PostMapping("/view")
    public Result<TodayStudyVo> view(@RequestBody StudyViewRequest req) {
        String userId = req == null ? null : req.getUserId();
        String questionId = req == null ? null : req.getQuestionId();
        return Result.OK(studyService.recordView(userId, questionId));
    }
}
