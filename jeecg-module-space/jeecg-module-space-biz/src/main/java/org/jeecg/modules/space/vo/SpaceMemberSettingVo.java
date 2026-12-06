package org.jeecg.modules.space.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SpaceMemberSettingVo {
    private String spaceId;
    private String spaceName;
    /** 0 未开通 / 1 已开通 */
    private Integer memberEnabled;
    private List<SpaceMemberPlanVo> plans = new ArrayList<>();
}
