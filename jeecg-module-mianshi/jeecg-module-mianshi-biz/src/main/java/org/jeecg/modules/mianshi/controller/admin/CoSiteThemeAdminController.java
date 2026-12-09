package org.jeecg.modules.mianshi.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.SiteThemeSettingService;
import org.jeecg.modules.mianshi.vo.SiteThemeSettingVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-站点主题与背景音乐")
@RestController
@RequestMapping("/mianshi/siteTheme")
@RequiredArgsConstructor
public class CoSiteThemeAdminController {

    private final SiteThemeSettingService settingService;

    @Operation(summary = "读取站点主题与背景音乐配置")
    @GetMapping
    public Result<SiteThemeSettingVo> get() {
        return Result.OK(settingService.getSetting());
    }

    @Operation(summary = "保存站点主题与背景音乐配置")
    @PostMapping
    public Result<SiteThemeSettingVo> save(@RequestBody SiteThemeSettingVo req) {
        return Result.OK(settingService.save(req));
    }
}
