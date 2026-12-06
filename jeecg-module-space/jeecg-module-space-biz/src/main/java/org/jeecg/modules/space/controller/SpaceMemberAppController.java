package org.jeecg.modules.space.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.space.dto.SpaceMemberPlanDTO;
import org.jeecg.modules.space.service.SpaceMemberPlanAppService;
import org.jeecg.modules.space.vo.SpaceMemberSettingVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 博主空间会员价格设置。
 */
@Tag(name = "码上Offer-空间会员")
@RestController
@RequestMapping("/api/space/member")
@RequiredArgsConstructor
public class SpaceMemberAppController {

    private final SpaceMemberPlanAppService planService;

    @Operation(summary = "我的空间会员设置")
    @GetMapping("/plans")
    public Result<SpaceMemberSettingVo> plans(@RequestHeader("Authorization") String authorization) {
        return Result.OK(planService.setting(authorization));
    }

    @Operation(summary = "新增/编辑会员套餐")
    @PostMapping("/plans")
    public Result<SpaceMemberSettingVo> savePlan(@RequestHeader("Authorization") String authorization,
                                                 @RequestBody SpaceMemberPlanDTO dto) {
        return Result.OK(planService.savePlan(authorization, dto));
    }

    @Operation(summary = "删除会员套餐")
    @PostMapping("/plans/{id}/delete")
    public Result<SpaceMemberSettingVo> deletePlan(@RequestHeader("Authorization") String authorization,
                                                   @PathVariable String id) {
        return Result.OK(planService.deletePlan(authorization, id));
    }

    @Operation(summary = "开启/关闭空间会员")
    @PostMapping("/enable")
    public Result<SpaceMemberSettingVo> enable(@RequestHeader("Authorization") String authorization,
                                               @RequestBody java.util.Map<String, Object> body) {
        Object enabled = body == null ? null : body.get("enabled");
        Integer value = enabled == null ? 0 : Integer.valueOf(String.valueOf(enabled));
        return Result.OK(planService.enable(authorization, value));
    }
}
