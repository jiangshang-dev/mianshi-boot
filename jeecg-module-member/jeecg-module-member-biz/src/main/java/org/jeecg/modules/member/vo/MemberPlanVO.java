package org.jeecg.modules.member.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "App 会员套餐")
public class MemberPlanVO {
    private String id;
    private String code;
    private String name;
    private String subtitle;
    private Integer durationDays;
    private Integer priceFen;
    private Integer originalPriceFen;
    private String iapProductId;
    private String iapType;
}
