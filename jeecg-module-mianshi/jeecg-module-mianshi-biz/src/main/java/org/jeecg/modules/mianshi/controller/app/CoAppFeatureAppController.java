package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoAppSettingService;
import org.jeecg.modules.mianshi.vo.AppFeatureVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-App功能开关")
@RestController
@RequestMapping("/api/app/features")
@RequiredArgsConstructor
public class CoAppFeatureAppController {

    private final CoAppSettingService appSettingService;

    @AutoLog(value = "AppApp 读取功能开关")

    @Operation(summary = "App 读取功能开关")
    @GetMapping
    public Result<AppFeatureVo> features() {
        AppFeatureVo vo = appSettingService.getFeatures();
        log.info("App 拉取功能开关 comment={} qAi={} ivAi={} listenAi={} member={} blog={} forum={}",
                vo.isCommentEnabled(), vo.isQuestionAiEnabled(), vo.isInterviewAiEnabled(),
                vo.isListenAiEnabled(), vo.isMemberEnabled(), vo.isBlogEnabled(), vo.isForumEnabled());
        return Result.OK(vo);
    }
}
