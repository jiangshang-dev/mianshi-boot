package org.jeecg.modules.pay.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.pay.service.WalletAppService;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "码上Offer-创作者钱包")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WalletAppController {

    private final WalletAppService walletAppService;
    private final IFdUserService userService;

    @Operation(summary = "我的钱包")
    @GetMapping("/wallet/me")
    public Result<Map<String, Object>> me(@RequestHeader("Authorization") String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(walletAppService.me(user.getId()));
    }

    @Operation(summary = "提现申请")
    @PostMapping("/wallet/withdraw")
    public Result<Map<String, Object>> withdraw(@RequestHeader("Authorization") String authorization,
                                                @RequestBody Map<String, Object> body) {
        FdUser user = userService.requireActiveUser(authorization);
        Integer amount = body.get("amountFen") instanceof Number ? ((Number) body.get("amountFen")).intValue() : null;
        String name = body.get("accountName") == null ? null : String.valueOf(body.get("accountName"));
        String no = body.get("accountNo") == null ? null : String.valueOf(body.get("accountNo"));
        return Result.OK(walletAppService.withdraw(user.getId(), amount, name, no));
    }

    @Operation(summary = "我的收益")
    @GetMapping("/earnings/me")
    public Result<Map<String, Object>> earnings(@RequestHeader("Authorization") String authorization,
                                                @RequestParam(defaultValue = "1") Integer pageNo,
                                                @RequestParam(defaultValue = "20") Integer pageSize) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(walletAppService.earnings(user.getId(), pageNo, pageSize));
    }
}
