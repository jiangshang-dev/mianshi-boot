package org.jeecg.modules.space.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 空间会员套餐展示对象（仅订阅制，durationDays 必须大于 0）。
 */
@Data
public class SpaceMemberPlanView implements Serializable {
    private String id;
    private String spaceId;
    private String code;
    private String name;
    private String subtitle;
    /** 有效天数，必须大于 0 */
    private Integer durationDays;
    private Integer priceFen;
    private Integer originalPriceFen;
    /** 权益说明，换行分隔 */
    private String benefits;
    private Integer sortNo;
}
