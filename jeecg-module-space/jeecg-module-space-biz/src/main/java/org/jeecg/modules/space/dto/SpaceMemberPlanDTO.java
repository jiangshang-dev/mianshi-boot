package org.jeecg.modules.space.dto;

import lombok.Data;

@Data
public class SpaceMemberPlanDTO {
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
