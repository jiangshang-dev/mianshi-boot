package org.jeecg.modules.space.vo;

import lombok.Data;

@Data
public class SpaceMemberPlanVo {
    private String id;
    private String name;
    private String subtitle;
    private Integer durationDays;
    private Integer priceFen;
    private Integer originalPriceFen;
    private String benefits;
    private Integer sortNo;
    private Integer status;
}
