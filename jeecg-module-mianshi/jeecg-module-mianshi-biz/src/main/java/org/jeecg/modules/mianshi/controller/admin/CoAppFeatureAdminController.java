package org.jeecg.modules.mianshi.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoAppSettingService;
import org.jeecg.modules.mianshi.vo.AppFeatureVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-App功能开关")
@RestController
@RequestMapping("/mianshi/appFeature")
@RequiredArgsConstructor
public class CoAppFeatureAdminController {

    private final CoAppSettingService appSettingService;

    @Operation(summary = "读取 App 功能开关")
    @GetMapping
    public Result<AppFeatureVo> get() {
        return Result.OK(appSettingService.getFeatures());
    }

    @Operation(summary = "更新 App 功能开关")
    @PostMapping
    public Result<AppFeatureVo> save(@RequestBody AppFeatureVo req) {
        AppFeatureVo vo = appSettingService.saveFeatures(req);
        log.info("更新 App 功能开关 comment={} qAi={} ivAi={} listenAi={} member={} blog={} forum={}",
                vo.isCommentEnabled(), vo.isQuestionAiEnabled(), vo.isInterviewAiEnabled(),
                vo.isListenAiEnabled(), vo.isMemberEnabled(), vo.isBlogEnabled(), vo.isForumEnabled());
        return Result.OK(vo);
    }
}
