package org.jeecg.modules.member.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.member.dto.AppMemberOrderCreateDTO;
import org.jeecg.modules.member.dto.IapVerifyDTO;
import org.jeecg.modules.member.dto.PcMemberOrderConfirmDTO;
import org.jeecg.modules.member.dto.PcMemberOrderCreateDTO;
import org.jeecg.modules.member.service.MemberAppService;
import org.jeecg.modules.pay.api.AppPayPrepare;
import org.jeecg.modules.member.vo.MemberMeVO;
import org.jeecg.modules.member.vo.MemberPlanVO;
import org.jeecg.modules.member.vo.PcMemberOrderVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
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

    @AutoLog(value = "App创建会员支付单")
    @Operation(summary = "App 创建会员支付单（当前支付宝，预留微信 / 华为）")
    @PostMapping("/app/order")
    public Result<AppPayPrepare> createAppOrder(@RequestHeader("Authorization") String authorization,
                                                @RequestBody AppMemberOrderCreateDTO dto) {
        return Result.ok(memberAppService.createAppOrder(authorization, dto));
    }

    @AutoLog(value = "App同步支付宝订单")
    @Operation(summary = "App 主动查询支付宝支付结果并开通")
    @PostMapping("/app/order/{orderId}/sync")
    public Result<PcMemberOrderVO> syncAppAlipay(@RequestHeader("Authorization") String authorization,
                                                 @PathVariable("orderId") String orderId) {
        return Result.ok(memberAppService.syncPcAlipayOrder(authorization, orderId));
    }

    @AutoLog(value = "PC创建会员支付单")
    @Operation(summary = "PC 创建会员支付单（支付宝 / Apple Pay）")
    @PostMapping("/pc/order")
    public Result<PcMemberOrderVO> createPcOrder(@RequestHeader("Authorization") String authorization,
                                                 @RequestBody PcMemberOrderCreateDTO dto) {
        return Result.ok(memberAppService.createPcOrder(authorization, dto));
    }

    @AutoLog(value = "PC查询会员支付单")
    @Operation(summary = "PC 查询会员支付单")
    @GetMapping("/pc/order/{orderId}")
    public Result<PcMemberOrderVO> getPcOrder(@RequestHeader("Authorization") String authorization,
                                              @PathVariable("orderId") String orderId) {
        return Result.ok(memberAppService.getPcOrder(authorization, orderId));
    }

    @AutoLog(value = "PC确认会员支付")
    @Operation(summary = "PC 确认会员支付并发货（支付宝走查单，勿传伪造凭证）")
    @PostMapping("/pc/order/confirm")
    public Result<MemberMeVO> confirmPcOrder(@RequestHeader("Authorization") String authorization,
                                             @RequestBody PcMemberOrderConfirmDTO dto) {
        return Result.ok(memberAppService.confirmPcOrder(authorization, dto));
    }

    @AutoLog(value = "PC同步支付宝订单")
    @Operation(summary = "PC 主动查询支付宝支付结果并开通")
    @PostMapping("/pc/order/{orderId}/sync")
    public Result<PcMemberOrderVO> syncPcAlipay(@RequestHeader("Authorization") String authorization,
                                                @PathVariable("orderId") String orderId) {
        return Result.ok(memberAppService.syncPcAlipayOrder(authorization, orderId));
    }

    @Operation(summary = "支付宝异步通知")
    @PostMapping("/alipay/notify")
    public String alipayNotify(@RequestParam Map<String, String> params) {
        log.info("收到支付宝异步通知 outTradeNo={} tradeStatus={}",
                params.get("out_trade_no"), params.get("trade_status"));
        try {
            return memberAppService.handleAlipayNotify(params == null ? new HashMap<>() : params);
        } catch (Exception e) {
            log.warn("支付宝通知处理失败: {}", e.getMessage());
            return "failure";
        }
    }
}
