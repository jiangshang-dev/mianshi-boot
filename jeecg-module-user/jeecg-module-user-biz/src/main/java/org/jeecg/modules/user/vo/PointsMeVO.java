package org.jeecg.modules.user.vo;

import lombok.Data;
import org.jeecg.modules.mall.api.PointsLedgerItem;

import java.util.ArrayList;
import java.util.List;

@Data
public class PointsMeVO {
    private int points;
    private int streak;
    private boolean todayChecked;
    private int cycleDay;
    private int todayReward;
    private int studyMinutes;
    private int studyPointsToday;
    private int studyBucketMinutes;
    private int studyPointsPerBucket;
    private int studyMaxBuckets;
    private List<CheckinDayVO> week = new ArrayList<>();
    private List<MemberBonusVO> memberBonuses = new ArrayList<>();
    private List<PointsLedgerItem> recent = new ArrayList<>();
}
