package org.jeecg.modules.forum.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.forum.service.ForumSettingService;
import org.jeecg.modules.forum.vo.ForumSettingVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-广场发帖规则")
@RestController
@RequestMapping("/mianshi/forumSetting")
@RequiredArgsConstructor
public class CoForumSettingAdminController {

    private final ForumSettingService settingService;

    @Operation(summary = "读取发帖规则")
    @GetMapping
    public Result<ForumSettingVo> get() {
        return Result.OK(settingService.getRules());
    }

    @Operation(summary = "保存发帖规则")
    @PostMapping
    public Result<ForumSettingVo> save(@RequestBody ForumSettingVo req) {
        ForumSettingVo vo = settingService.saveRules(req);
        log.info("更新广场发帖规则 pts={}", vo.getPostPoints());
        return Result.OK(vo);
    }
}
