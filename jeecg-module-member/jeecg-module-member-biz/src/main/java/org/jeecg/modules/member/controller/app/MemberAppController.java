package org.jeecg.modules.member.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.member.dto.IapVerifyDTO;
import org.jeecg.modules.member.service.MemberAppService;
import org.jeecg.modules.member.vo.MemberMeVO;
import org.jeecg.modules.member.vo.MemberPlanVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@Tag(name = "码上Offer-会员")
@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberAppController {

    private final MemberAppService memberAppService;

    @AutoLog(value = "App当前会员状态与 AI 额度")

    @Operation(summary = "当前会员状态与 AI 额度")
    @GetMapping("/me")
    public Result<MemberMeVO> me(@RequestHeader("Authorization") String authorization) {
        return Result.ok(memberAppService.me(authorization));
    }

    @AutoLog(value = "App上架套餐")

    @Operation(summary = "上架套餐")
    @GetMapping("/plans")
    public Result<List<MemberPlanVO>> plans() {
        return Result.ok(memberAppService.listOnSalePlans());
    }

    @AutoLog(value = "App华为 IAP 验单发货")

    @Operation(summary = "华为 IAP 验单发货")
    @PostMapping("/iap/verify")
    public Result<MemberMeVO> verify(@RequestHeader("Authorization") String authorization,
                                     @RequestBody IapVerifyDTO dto) {
        log.info("IAP 验单 productId={}", dto == null ? "" : dto.getProductId());
        return Result.ok(memberAppService.verify(authorization, dto));
    }

    @AutoLog(value = "App恢复购买")

    @Operation(summary = "恢复购买")
    @PostMapping("/iap/restore")
    public Result<MemberMeVO> restore(@RequestHeader("Authorization") String authorization,
                                      @RequestBody IapVerifyDTO dto) {
        if (dto != null) {
            dto.setSource("restore");
        }
        return Result.ok(memberAppService.verify(authorization, dto));
    }

    @AutoLog(value = "App华为 IAP 关键事件通知")

    @Operation(summary = "华为 IAP 关键事件通知")
    @PostMapping("/iap/notify")
    public Result<String> notify(@RequestBody(required = false) Map<String, Object> body) {
        String jws = "";
        if (body != null && body.get("jwsNotification") != null) {
            jws = String.valueOf(body.get("jwsNotification"));
        }
        log.info("收到 IAP 通知 jwsLen={}", jws.length());
        memberAppService.handleNotification(jws);
        return Result.ok("ok");
    }
}
