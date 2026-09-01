package org.jeecg.modules.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.mall.api.PointsRules;
import org.jeecg.modules.user.entity.CoAppCheckin;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.mapper.CoAppCheckinMapper;
import org.jeecg.modules.user.mapper.PointsAppMapper;
import org.jeecg.modules.user.util.UserIds;
import org.jeecg.modules.user.vo.CheckinDayVO;
import org.jeecg.modules.user.vo.CheckinResultVO;
import org.jeecg.modules.user.vo.MemberBonusVO;
import org.jeecg.modules.user.vo.PointsMeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PointsAppService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final IFdUserService userService;
    private final CoAppCheckinService checkinService;
    private final CoAppCheckinMapper checkinMapper;
    private final PointsAppMapper pointsAppMapper;
    private final PointsFacade pointsFacade;

    public PointsMeVO me(String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        LocalDate today = LocalDate.now(ZONE);
        CoAppCheckin last = latest(user.getId());
        boolean todayChecked = last != null && today.equals(toLocal(last.getCheckinDate()));
        boolean yesterday = last != null && today.minusDays(1).equals(toLocal(last.getCheckinDate()));
        int streak = 0;
        int cycleDay = 1;
        if (todayChecked) {
            streak = nvl(last.getStreakCount());
            cycleDay = PointsRules.cycleDay(streak);
        } else if (yesterday) {
            streak = nvl(last.getStreakCount());
            cycleDay = PointsRules.cycleDay(streak + 1);
        }
        PointsMeVO vo = new PointsMeVO();
        vo.setPoints(nvl(user.getPoints()));
        vo.setStreak(streak);
        vo.setTodayChecked(todayChecked);
        vo.setCycleDay(cycleDay);
        vo.setTodayReward(PointsRules.checkinPoints(cycleDay));
        vo.setStudyMinutes(todayStudyMinutes(String.valueOf(user.getId())));
        vo.setStudyPointsToday(pointsFacade.sumToday(user.getId(), "study"));
        vo.setStudyBucketMinutes(PointsRules.STUDY_BUCKET_MINUTES);
        vo.setStudyPointsPerBucket(PointsRules.STUDY_POINTS_PER_BUCKET);
        vo.setStudyMaxBuckets(PointsRules.STUDY_MAX_BUCKETS);
        int reachedUntil = todayChecked ? cycleDay : (yesterday ? PointsRules.cycleDay(streak) : 0);
        for (int d = 1; d <= 7; d++) {
            CheckinDayVO day = new CheckinDayVO();
            day.setDay(d);
            day.setPoints(PointsRules.checkinPoints(d));
            day.setReached(d <= reachedUntil);
            vo.getWeek().add(day);
        }
        vo.setMemberBonuses(loadMemberBonuses());
        vo.setRecent(pointsFacade.recent(user.getId(), 20));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public CheckinResultVO checkin(String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        LocalDate today = LocalDate.now(ZONE);
        CoAppCheckin last = latest(user.getId());
        if (last != null && today.equals(toLocal(last.getCheckinDate()))) {
            CheckinResultVO vo = new CheckinResultVO();
            vo.setAlready(true);
            vo.setPoints(nvl(user.getPoints()));
            vo.setAwarded(0);
            vo.setStreak(nvl(last.getStreakCount()));
            vo.setCycleDay(PointsRules.cycleDay(vo.getStreak()));
            return vo;
        }
        int streak = 1;
        if (last != null && today.minusDays(1).equals(toLocal(last.getCheckinDate()))) {
            streak = nvl(last.getStreakCount()) + 1;
        }
        int cycleDay = PointsRules.cycleDay(streak);
        int award = PointsRules.checkinPoints(cycleDay);
        CoAppCheckin row = new CoAppCheckin();
        row.setId(UserIds.snowflake());
        row.setCreateTime(new java.util.Date());
        row.setUserId(String.valueOf(user.getId()));
        row.setCheckinDate(Date.valueOf(today));
        row.setStreakCount(streak);
        checkinService.save(row);
        user.setCheckInDays(streak);
        userService.updateById(user);
        String bizId = today.toString();
        pointsFacade.addOnce(user.getId(), award, "checkin", bizId, "连续签到第" + cycleDay + "天");
        int after = pointsFacade.balance(user.getId());
        log.info("每日签到 userId={} streak={} cycle={} award={}", user.getId(), streak, cycleDay, award);
        CheckinResultVO vo = new CheckinResultVO();
        vo.setAlready(false);
        vo.setPoints(after);
        vo.setAwarded(award);
        vo.setStreak(streak);
        vo.setCycleDay(cycleDay);
        return vo;
    }

    private CoAppCheckin latest(Long userId) {
        return checkinMapper.selectLatestByUserId(String.valueOf(userId));
    }

    private int todayStudyMinutes(String userId) {
        try {
            Integer minutes = pointsAppMapper.selectTodayStudyMinutes(userId);
            return minutes == null ? 0 : minutes;
        } catch (Exception e) {
            log.warn("读取今日学习时长失败: {}", e.getMessage());
            return 0;
        }
    }

    private List<MemberBonusVO> loadMemberBonuses() {
        try {
            List<MemberBonusVO> rows = pointsAppMapper.listActiveMemberBonuses();
            if (rows == null || rows.isEmpty()) {
                return defaultMemberBonuses();
            }
            for (MemberBonusVO row : rows) {
                int bonus = row.getBonusPoints();
                if (bonus <= 0) {
                    row.setBonusPoints(PointsRules.memberBonus(row.getCode()));
                }
            }
            return rows;
        } catch (Exception e) {
            log.warn("读取会员开通积分失败，用默认规则: {}", e.getMessage());
            return defaultMemberBonuses();
        }
    }

    private static List<MemberBonusVO> defaultMemberBonuses() {
        String[] codes = new String[]{"month", "quarter", "year", "lifetime"};
        String[] names = new String[]{"月会员", "季会员", "年会员", "永久会员"};
        List<MemberBonusVO> list = new ArrayList<>();
        for (int i = 0; i < codes.length; i++) {
            MemberBonusVO row = new MemberBonusVO();
            row.setCode(codes[i]);
            row.setName(names[i]);
            row.setBonusPoints(PointsRules.memberBonus(codes[i]));
            list.add(row);
        }
        return list;
    }

    private static LocalDate toLocal(java.util.Date date) {
        if (date == null) {
            throw new JeecgBootException("签到日期异常");
        }
        if (date instanceof Date) {
            return ((Date) date).toLocalDate();
        }
        return date.toInstant().atZone(ZONE).toLocalDate();
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
