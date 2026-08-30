package org.jeecg.modules.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 华为账号一键登录 DTO（HarmonyOS Account Kit）
 */
@Data
@Schema(description = "华为账号一键登录DTO")
public class HuaweiLoginDTO {

    @Schema(description = "华为 Account Kit 返回的授权码")
    private String authorizationCode;

    @Schema(description = "华为返回的 idToken")
    private String idToken;

    @Schema(description = "防 CSRF 的 state")
    private String state;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像 URL")
    private String avatar;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "华为 OpenID（无 token 时兜底）")
    private String openId;

    @Schema(description = "华为 UnionID（无 token 时兜底）")
    private String unionId;

    @Schema(description = "登录端：harmony / ios / android")
    private String clientSource;

    @Schema(description = "登录设备型号，如 HUAWEI Mate 60")
    private String loginDevice;
}
