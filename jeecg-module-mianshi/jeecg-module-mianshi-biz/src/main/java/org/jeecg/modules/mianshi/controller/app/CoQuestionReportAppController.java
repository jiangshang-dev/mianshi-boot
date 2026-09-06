package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoQuestionReportService;
import org.jeecg.modules.mianshi.vo.QuestionReportSubmitRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-题目纠错")
@RestController
@RequestMapping("/api/question-reports")
@RequiredArgsConstructor
public class CoQuestionReportAppController {

    private final CoQuestionReportService reportService;

    @AutoLog(value = "App题目纠错-提交")

    @Operation(summary = "题目纠错-提交")
    @PostMapping
    public Result<String> submit(@RequestBody QuestionReportSubmitRequest req) {
        reportService.submit(req);
        return Result.OK("提交成功");
    }
}
