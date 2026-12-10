package org.jeecg.modules.space.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.space.dto.SpaceMemberOrderCreateDTO;
import org.jeecg.modules.space.dto.SpaceMemberPlanDTO;
import org.jeecg.modules.space.service.SpaceMemberPlanAppService;
import org.jeecg.modules.space.service.SpaceMemberSubscribeService;
import org.jeecg.modules.space.vo.SpaceMemberOrderVo;
import org.jeecg.modules.space.vo.SpaceMemberPublicVo;
import org.jeecg.modules.space.vo.SpaceMemberSettingVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 博主空间会员价格设置与开通。
 */
@Slf4j
@Tag(name = "码上Offer-空间会员")
@RestController
@RequestMapping("/api/space/member")
@RequiredArgsConstructor
public class SpaceMemberAppController {

    private final SpaceMemberPlanAppService planService;
    private final SpaceMemberSubscribeService subscribeService;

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

    @Operation(summary = "博主空间会员公开信息")
    @GetMapping("/public/{ownerUserId}")
    public Result<SpaceMemberPublicVo> publicInfo(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long ownerUserId) {
        return Result.OK(subscribeService.publicInfo(authorization, ownerUserId));
    }

    @Operation(summary = "创建空间会员支付单（支付宝扫码）")
    @PostMapping("/order")
    public Result<SpaceMemberOrderVo> createOrder(@RequestHeader("Authorization") String authorization,
                                                  @RequestBody SpaceMemberOrderCreateDTO dto) {
        if (dto == null || dto.getOwnerUserId() == null || dto.getPlanId() == null) {
            return Result.error("参数不完整");
        }
        return Result.OK(subscribeService.createOrder(authorization, dto.getOwnerUserId(), dto.getPlanId(), dto.getChannel()));
    }

    @Operation(summary = "查询空间会员支付单")
    @GetMapping("/order/{orderId}")
    public Result<SpaceMemberOrderVo> getOrder(@RequestHeader("Authorization") String authorization,
                                               @PathVariable String orderId) {
        return Result.OK(subscribeService.getOrder(authorization, orderId));
    }

    @Operation(summary = "主动查询支付宝支付结果并开通空间会员")
    @PostMapping("/order/{orderId}/sync")
    public Result<SpaceMemberOrderVo> syncOrder(@RequestHeader("Authorization") String authorization,
                                                @PathVariable String orderId) {
        return Result.OK(subscribeService.syncOrder(authorization, orderId));
    }

    @Operation(summary = "空间会员支付宝异步通知")
    @PostMapping("/alipay/notify")
    public String alipayNotify(@RequestParam Map<String, String> params) {
        log.info("收到空间会员支付宝通知 outTradeNo={} tradeStatus={}",
                params.get("out_trade_no"), params.get("trade_status"));
        try {
            return subscribeService.handleAlipayNotify(params == null ? new HashMap<>() : params);
        } catch (Exception e) {
            log.warn("空间会员支付宝通知处理失败: {}", e.getMessage());
            return "failure";
        }
    }
}
