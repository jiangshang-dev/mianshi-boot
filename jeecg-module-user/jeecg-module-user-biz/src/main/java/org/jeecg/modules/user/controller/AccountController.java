package org.jeecg.modules.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.user.dto.DeleteAccountDTO;
import org.jeecg.modules.user.dto.ChangePasswordDTO;
import org.jeecg.modules.user.service.IFdUserService;
import org.jeecg.modules.user.vo.AccountDeletePreviewVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "账号管理")
@RestController
@RequestMapping("/user/account")
public class AccountController {

    @Resource
    private IFdUserService userService;

    @AutoLog(value = "App注销前验证信息预览")

    @Operation(summary = "注销前验证信息预览")
    @GetMapping("/deletePreview")
    public Result<AccountDeletePreviewVO> deletePreview(@RequestHeader("Authorization") String authorization) {
        return Result.ok(userService.getAccountDeletePreview(authorization));
    }

    @AutoLog(value = "App发送注销验证码")

    @Operation(summary = "发送注销验证码")
    @PostMapping("/sendDeleteCode")
    public Result<String> sendDeleteCode(@RequestHeader("Authorization") String authorization) {
        userService.sendAccountDeleteCode(authorization);
        return Result.ok("验证码发送成功");
    }

    @AutoLog(value = "App申请注销账号")

    @Operation(summary = "申请注销账号")
    @PostMapping("/delete")
    public Result<String> deleteAccount(@RequestHeader("Authorization") String authorization,
                                        @Validated @RequestBody DeleteAccountDTO dto) {
        userService.deleteAccount(authorization, dto.getCode());
        return Result.ok("账号已注销");
    }

    @AutoLog(value = "App修改密码")

    @Operation(summary = "修改密码")
    @PostMapping("/changePassword")
    public Result<String> changePassword(@RequestHeader("Authorization") String authorization,
                                         @Validated @RequestBody ChangePasswordDTO dto) {
        userService.changePassword(authorization, dto);
        return Result.ok("密码修改成功");
    }
}
