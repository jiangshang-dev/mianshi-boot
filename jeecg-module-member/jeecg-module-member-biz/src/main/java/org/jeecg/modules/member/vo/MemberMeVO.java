package org.jeecg.modules.member.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "当前用户会员与额度")
public class MemberMeVO {
    /** 运营总开关：false 时客户端不展示会员门槛 */
    private boolean memberEnabled = true;
    private boolean member;
    /** 曾经付费开通过。签到、赠送的会员为 false。 */
    private boolean paidMember;
    private boolean lifetime;
    private String planCode;
    private String planName;
    private Long expireTime;
    private MemberQuotaVO questionAi;
    private MemberQuotaVO interviewAi;
    private MemberQuotaVO listenAi;
    private List<MemberPlanVO> plans = new ArrayList<>();
}
