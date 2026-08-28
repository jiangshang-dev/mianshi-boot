package org.jeecg.modules.mianshi.controller.app;

import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoAppSettingService;
import org.jeecg.modules.mianshi.vo.AppFeatureVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/features")
@RequiredArgsConstructor
public class CoAppFeatureAppController {

    private final CoAppSettingService appSettingService;

    @GetMapping
    public Result<AppFeatureVo> features() {
        return Result.OK(appSettingService.getFeatures());
    }
}
