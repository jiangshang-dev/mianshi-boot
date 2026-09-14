package org.jeecg.modules.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.servlet.http.HttpServletRequest;
import org.jeecg.modules.user.dto.ChangePasswordDTO;
import org.jeecg.modules.user.dto.EmailLoginDTO;
import org.jeecg.modules.user.dto.HuaweiLoginDTO;
import org.jeecg.modules.user.dto.PasswordLoginDTO;
import org.jeecg.modules.user.dto.ResetPasswordDTO;
import org.jeecg.modules.user.dto.SendResetPasswordCodeDTO;
import org.jeecg.modules.user.dto.ThirdPartyLoginDTO;
import org.jeecg.modules.user.dto.UpdateUserProfileDTO;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.vo.AccountDeletePreviewVO;
import org.jeecg.modules.user.vo.LoginResultVO;
import org.jeecg.modules.user.vo.UserInfoVO;

/**
 * @Description: App用户表 Service接口
 * @Author: jeecg-boot
 * @Date:   2024-01-01
 * @Version: V1.0
 */
public interface IFdUserService extends IService<FdUser> {

    /**
     * 第三方登录
     * @param loginDTO 登录信息
     * @return 登录结果
     */
    LoginResultVO thirdPartyLogin(ThirdPartyLoginDTO loginDTO, HttpServletRequest request);

    /**
     * 邮箱验证码登录
     * @param loginDTO 登录信息
     * @return 登录结果
     */
    LoginResultVO emailLogin(EmailLoginDTO loginDTO);

    /**
     * 账号密码登录
     * @param loginDTO 登录信息
     * @return 登录结果
     */
    LoginResultVO passwordLogin(PasswordLoginDTO loginDTO);

    /**
     * 用户名密码注册（PC / App 共用）
     */
    void register(org.jeecg.modules.user.dto.RegisterDTO registerDTO);

    /**
     * 华为账号一键登录
     */
    LoginResultVO huaweiLogin(HuaweiLoginDTO loginDTO, HttpServletRequest request);

    /**
     * 根据ID获取用户信息
     * @param userId 用户ID
     * @return 用户信息
     */
    FdUser getUserById(Long userId);

    /**
     * 根据账号获取用户信息（支持用户名、手机号、邮箱）
     * @param account 账号
     * @return 用户信息
     */
    FdUser getUserByAccount(String account);

    /**
     * 创建账号密码用户（已存在则直接返回）。密码走 PasswordUtil + salt，与登录校验一致。
     */
    FdUser createPasswordUser(String username, String password, String nickname);

    /**
     * 根据 Token 获取当前登录用户信息
     */
    UserInfoVO getUserInfo(String authorization);

    /**
     * 解析并校验 App Authorization，返回有效 C 端用户
     */
    FdUser requireActiveUser(String authorization);

    /**
     * 更新当前用户资料
     */
    UserInfoVO updateUserProfile(String authorization, UpdateUserProfileDTO dto);

    /**
     * 注销前验证信息预览
     */
    AccountDeletePreviewVO getAccountDeletePreview(String authorization);

    /**
     * 发送注销验证码
     */
    void sendAccountDeleteCode(String authorization);

    /**
     * 注销当前账号
     */
    void deleteAccount(String authorization, String code);

    /**
     * 修改密码（已登录）
     */
    void changePassword(String authorization, ChangePasswordDTO dto);

    /**
     * 发送重置密码验证码
     */
    void sendResetPasswordCode(SendResetPasswordCodeDTO dto);

    /**
     * 重置密码（忘记密码）
     */
    void resetPassword(ResetPasswordDTO dto);
}
