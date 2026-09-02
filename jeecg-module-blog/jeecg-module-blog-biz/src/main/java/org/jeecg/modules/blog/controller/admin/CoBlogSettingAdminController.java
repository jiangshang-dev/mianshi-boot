package org.jeecg.modules.blog.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.blog.service.BlogSettingService;
import org.jeecg.modules.blog.vo.BlogSettingVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-专栏阅读规则")
@RestController
@RequestMapping("/mianshi/blogSetting")
@RequiredArgsConstructor
public class CoBlogSettingAdminController {

    private final BlogSettingService settingService;

    @Operation(summary = "读取阅读规则")
    @GetMapping
    public Result<BlogSettingVo> get() {
        return Result.OK(settingService.getRules());
    }

    @Operation(summary = "保存阅读规则")
    @PostMapping
    public Result<BlogSettingVo> save(@RequestBody BlogSettingVo req) {
        BlogSettingVo vo = settingService.saveRules(req);
        log.info("更新专栏阅读规则 pts={} cap={} vipChars={}",
                vo.getReadPoints(), vo.getReadDailyCap(), vo.getVipPreviewChars());
        return Result.OK(vo);
    }
}
