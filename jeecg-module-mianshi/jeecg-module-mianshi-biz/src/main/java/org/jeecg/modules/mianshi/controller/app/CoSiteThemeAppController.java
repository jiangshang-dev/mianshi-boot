package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.SiteThemeSettingService;
import org.jeecg.modules.mianshi.vo.SiteThemePublicVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-站点主题")
@RestController
@RequestMapping("/api/site/theme")
@RequiredArgsConstructor
public class CoSiteThemeAppController {

    private final SiteThemeSettingService settingService;

    @Operation(summary = "PC 站点读取灰色主题与背景音乐")
    @GetMapping
    public Result<SiteThemePublicVo> theme() {
        return Result.OK(settingService.publicSetting());
    }
}
