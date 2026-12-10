package org.jeecg.modules.space.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 博主空间会员对外展示 + 当前用户状态。
 */
@Data
public class SpaceMemberPublicVo {

    private Long ownerUserId;
    private String spaceId;
    private String spaceName;
    /** 0 未开启 / 1 已开启 */
    private Integer memberEnabled;
    /** 当前用户是否有效会员 */
    private boolean joined;
    /** 当前用户所在套餐 */
    private String planId;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;
    private List<Plan> plans = new ArrayList<>();

    @Data
    public static class Plan {
        private String id;
        private String name;
        private String subtitle;
        private Integer durationDays;
        private Integer priceFen;
        private Integer originalPriceFen;
        private String benefits;
    }
}
