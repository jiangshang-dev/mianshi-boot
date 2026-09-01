package org.jeecg.modules.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "后台赠送会员")
public class MemberGiftDTO {
    private Long userId;
    private String planCode;
    private String remark;
}
