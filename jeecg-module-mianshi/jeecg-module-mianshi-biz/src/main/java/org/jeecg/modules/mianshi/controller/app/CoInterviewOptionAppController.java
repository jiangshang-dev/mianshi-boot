package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoInterviewOptionService;
import org.jeecg.modules.mianshi.vo.AppInterviewOptionsVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interview/options")
@RequiredArgsConstructor
public class CoInterviewOptionAppController {

    private final CoInterviewOptionService optionService;

    @AutoLog(value = "AppAI面试选项")

    @Operation(summary = "AI面试选项")
    @GetMapping
    public Result<AppInterviewOptionsVo> list() {
        return Result.OK(optionService.listAppOptions());
    }
}
