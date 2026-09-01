package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.mall.api.PointsRules;
import org.jeecg.modules.mianshi.entity.CoUserQuestionProgress;
import org.jeecg.modules.mianshi.entity.CoUserStudyDaily;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.TodayStudyVo;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoStudyService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MASTERED_MIN = 80;
    private static final int MINUTES_PER_VIEW = 1;
    private static final int MINUTES_CAP = 240;

    private final CoUserStudyDailyService dailyService;
    private final CoUserQuestionProgressService progressService;
    private final ObjectProvider<PointsFacade> pointsFacade;

    public TodayStudyVo getToday(String userId) {
        TodayStudyVo vo = TodayStudyVo.empty();
        if (StringUtils.isBlank(userId)) {
            return vo;
        }
        CoUserStudyDaily daily = findToday(userId);
        if (daily != null) {
            vo.setQuestionCount(n(daily.getQuestionCount()));
            vo.setMinutes(n(daily.getMinutes()));
        }
        vo.setMastered((int) progressService.count(new LambdaQueryWrapper<CoUserQuestionProgress>()
                .eq(CoUserQuestionProgress::getUserId, userId)
                .ge(CoUserQuestionProgress::getMastery, MASTERED_MIN)));
        vo.setToReview((int) progressService.count(new LambdaQueryWrapper<CoUserQuestionProgress>()
                .eq(CoUserQuestionProgress::getUserId, userId)
                .gt(CoUserQuestionProgress::getStudyCount, 0)
                .and(w -> w.isNull(CoUserQuestionProgress::getMastery)
                        .or()
                        .lt(CoUserQuestionProgress::getMastery, MASTERED_MIN))));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public TodayStudyVo recordView(String userId, String questionId) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(questionId)) {
            return getToday(userId);
        }
        Date now = new Date();
        CoUserQuestionProgress progress = progressService.getOne(new LambdaQueryWrapper<CoUserQuestionProgress>()
                .eq(CoUserQuestionProgress::getUserId, userId)
                .eq(CoUserQuestionProgress::getQuestionId, questionId), false);
        boolean firstToday = progress == null || !isSameDay(progress.getLastStudiedTime(), now);
        if (progress == null) {
            progress = new CoUserQuestionProgress();
            progress.setId(MianshiIds.snowflake());
            progress.setUserId(userId);
            progress.setQuestionId(questionId);
            progress.setMastery(0);
            progress.setStudyCount(1);
            progress.setLastStudiedTime(now);
            progressService.save(progress);
        } else {
            progress.setStudyCount(n(progress.getStudyCount()) + 1);
            progress.setLastStudiedTime(now);
            progressService.updateById(progress);
        }

        CoUserStudyDaily daily = findToday(userId);
        if (daily == null) {
            daily = new CoUserStudyDaily();
            daily.setId(MianshiIds.snowflake());
            daily.setUserId(userId);
            daily.setStudyDate(java.sql.Date.valueOf(LocalDate.now(ZONE)));
            daily.setQuestionCount(0);
            daily.setMinutes(0);
            daily.setMasteredCount(0);
            daily.setToReviewCount(0);
            dailyService.save(daily);
        }
        if (firstToday) {
            daily.setQuestionCount(n(daily.getQuestionCount()) + 1);
        }
        daily.setMinutes(Math.min(MINUTES_CAP, n(daily.getMinutes()) + MINUTES_PER_VIEW));
        TodayStudyVo vo = getToday(userId);
        daily.setMasteredCount(vo.getMastered());
        daily.setToReviewCount(vo.getToReview());
        dailyService.updateById(daily);
        rewardStudyPoints(userId, n(daily.getMinutes()));
        vo.setQuestionCount(n(daily.getQuestionCount()));
        vo.setMinutes(n(daily.getMinutes()));
        return vo;
    }

    private void rewardStudyPoints(String userId, int minutes) {
        PointsFacade facade = pointsFacade.getIfAvailable();
        Long uid = parseUserId(userId);
        if (facade == null || uid == null || minutes < PointsRules.STUDY_BUCKET_MINUTES) {
            return;
        }
        int buckets = Math.min(PointsRules.STUDY_MAX_BUCKETS, minutes / PointsRules.STUDY_BUCKET_MINUTES);
        String day = LocalDate.now(ZONE).toString();
        int granted = 0;
        for (int i = 1; i <= buckets; i++) {
            int threshold = i * PointsRules.STUDY_BUCKET_MINUTES;
            if (facade.addOnce(uid, PointsRules.STUDY_POINTS_PER_BUCKET, "study",
                    day + "#" + threshold,
                    "今日刷题满" + threshold + "分钟")) {
                granted++;
            }
        }
        if (granted > 0) {
            log.info("刷题积分 userId={} minutes={} buckets={} granted={}", userId, minutes, buckets, granted);
        }
    }

    private static Long parseUserId(String userId) {
        if (StringUtils.isBlank(userId)) {
            return null;
        }
        try {
            return Long.parseLong(userId.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private CoUserStudyDaily findToday(String userId) {
        return dailyService.getOne(new LambdaQueryWrapper<CoUserStudyDaily>()
                .eq(CoUserStudyDaily::getUserId, userId)
                .apply("study_date = CURDATE()"), false);
    }

    private static boolean isSameDay(Date last, Date now) {
        if (last == null || now == null) {
            return false;
        }
        LocalDate a = java.time.Instant.ofEpochMilli(last.getTime()).atZone(ZONE).toLocalDate();
        LocalDate b = java.time.Instant.ofEpochMilli(now.getTime()).atZone(ZONE).toLocalDate();
        return a.equals(b);
    }

    private static int n(Integer v) {
        return v == null ? 0 : v;
    }
}
