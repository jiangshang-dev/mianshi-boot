package org.jeecg.modules.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.constant.CommonConstant;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.user.dto.EmailLoginDTO;
import org.jeecg.modules.user.dto.HuaweiLoginDTO;
import org.jeecg.modules.user.dto.PasswordLoginDTO;
import org.jeecg.modules.user.dto.ResetPasswordDTO;
import org.jeecg.modules.user.dto.SendEmailCodeDTO;
import org.jeecg.modules.user.dto.SendResetPasswordCodeDTO;
import org.jeecg.modules.user.dto.ThirdPartyLoginDTO;
import org.jeecg.modules.user.service.IFdUserService;
import org.jeecg.modules.user.service.IVerificationCodeService;
import org.jeecg.modules.user.vo.LoginResultVO;
import org.jeecg.modules.user.vo.UserInfoVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @Description: 用户登录控制器
 * @Author: jeecg-boot
 * @Date:   2024-01-01
 * @Version: V1.0
 */
@Slf4j
@Tag(name = "用户登录")
@RestController
@RequestMapping("/user/auth")
public class UserLoginController {

    @Resource
    private IFdUserService userService;

    @Resource
    private IVerificationCodeService verificationCodeService;

    @GetMapping("/test")
    public Result<?> test() {
        return Result.ok("test");
    }

    /**
     * 发送邮箱验证码
     */
    @AutoLog(value = "App发送邮箱验证码")
    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/sendEmailCode")
    public Result<?> sendEmailCode(@Validated @RequestBody SendEmailCodeDTO dto) {
        log.info("发送邮箱验证码请求, email: {}, scene: {}", dto.getEmail(), dto.getScene());
        
        try {
            verificationCodeService.sendEmailCode(dto.getEmail(), dto.getScene());
            return Result.ok("验证码发送成功");
        } catch (Exception e) {
            log.error("发送邮箱验证码失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 邮箱验证码登录
     */
    @AutoLog(value = "App邮箱验证码登录", logType = CommonConstant.LOG_TYPE_1)
    @Operation(summary = "邮箱验证码登录")
    @PostMapping("/emailLogin")
    public Result<LoginResultVO> emailLogin(@Validated @RequestBody EmailLoginDTO loginDTO) {
        log.info("邮箱验证码登录请求, email: {}", loginDTO.getEmail());
        
        try {
            LoginResultVO result = userService.emailLogin(loginDTO);
            return Result.ok(result);
        } catch (Exception e) {
            log.error("邮箱验证码登录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 账号密码登录
     * 支持用户名、手机号、邮箱作为账号
     */
    @AutoLog(value = "App账号密码登录", logType = CommonConstant.LOG_TYPE_1)
    @Operation(summary = "账号密码登录")
    @PostMapping({"/passwordLogin", "/login"})
    public Result<LoginResultVO> passwordLogin(@Validated @RequestBody PasswordLoginDTO loginDTO) {
        log.info("账号密码登录请求, account: {}", loginDTO.getAccount());
        
        try {
            LoginResultVO result = userService.passwordLogin(loginDTO);
            return Result.ok(result);
        } catch (Exception e) {
            log.error("账号密码登录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 用户名密码注册（PC / App 共用）
     */
    @AutoLog(value = "App用户名密码注册", logType = CommonConstant.LOG_TYPE_1)
    @Operation(summary = "用户名密码注册")
    @PostMapping("/register")
    public Result<String> register(@Validated @RequestBody org.jeecg.modules.user.dto.RegisterDTO registerDTO) {
        log.info("用户名密码注册请求, username: {}", registerDTO.getUsername());
        try {
            userService.register(registerDTO);
            return Result.ok("注册成功");
        } catch (Exception e) {
            log.error("用户名密码注册失败", e);
            return Result.error(e.getMessage());
        }
    }

    @AutoLog(value = "App发送重置密码验证码")
    @Operation(summary = "发送重置密码验证码")
    @PostMapping("/sendResetPasswordCode")
    public Result<String> sendResetPasswordCode(@Validated @RequestBody SendResetPasswordCodeDTO dto) {
        try {
            userService.sendResetPasswordCode(dto);
            return Result.ok("验证码发送成功");
        } catch (Exception e) {
            log.error("发送重置密码验证码失败", e);
            return Result.error(e.getMessage());
        }
    }

    @AutoLog(value = "App重置密码")
    @Operation(summary = "重置密码")
    @PostMapping("/resetPassword")
    public Result<String> resetPassword(@Validated @RequestBody ResetPasswordDTO dto) {
        try {
            userService.resetPassword(dto);
            return Result.ok("密码重置成功");
        } catch (Exception e) {
            log.error("重置密码失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 华为账号一键登录（HarmonyOS Account Kit）
     */
    @AutoLog(value = "App华为账号一键登录", logType = CommonConstant.LOG_TYPE_1)
    @Operation(summary = "华为账号一键登录")
    @PostMapping("/huaweiLogin")
    public Result<LoginResultVO> huaweiLogin(@Validated @RequestBody HuaweiLoginDTO loginDTO, HttpServletRequest request) {
        log.info("华为账号登录请求");
        try {
            LoginResultVO result = userService.huaweiLogin(loginDTO, request);
            return Result.ok(result);
        } catch (Exception e) {
            log.error("华为账号登录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 第三方登录
     * 支持 APPLE、GOOGLE、ALIPAY、WECHAT 等登录方式
     */
    @AutoLog(value = "App第三方登录", logType = CommonConstant.LOG_TYPE_1)
    @Operation(summary = "第三方登录")
    @PostMapping("/thirdPartyLogin")
    public Result<LoginResultVO> thirdPartyLogin(@Validated @RequestBody ThirdPartyLoginDTO loginDTO, HttpServletRequest request) {
        log.info("第三方登录请求, identityType: {}, identifier: {}", loginDTO.getIdentityType(), loginDTO.getIdentifier());
        
        try {
            LoginResultVO result = userService.thirdPartyLogin(loginDTO, request);
            return Result.ok(result);
        } catch (Exception e) {
            log.error("第三方登录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取当前用户信息
     */
    @AutoLog(value = "App获取当前用户信息")
    @Operation(summary = "获取当前用户信息")
    @GetMapping("/info")
    public Result<UserInfoVO> getUserInfo(@RequestHeader(value = "Authorization", required = false) String authorization) {
        try {
            return Result.ok(userService.getUserInfo(authorization));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 绑定新的第三方账号
     */
    @AutoLog(value = "App绑定新的第三方账号")
    @Operation(summary = "绑定新的第三方账号")
    @PostMapping("/bind")
    public Result<?> bindThirdPartyAccount(@Validated @RequestBody ThirdPartyLoginDTO loginDTO) {
        // TODO: 实现绑定新的第三方账号功能
        return Result.ok();
    }

    /**
     * 解绑第三方账号
     */
    @AutoLog(value = "App解绑第三方账号")
    @Operation(summary = "解绑第三方账号")
    @DeleteMapping("/unbind/{identityType}")
    public Result<?> unbindThirdPartyAccount(@PathVariable String identityType) {
        // TODO: 实现解绑第三方账号功能
        return Result.ok();
    }
}
