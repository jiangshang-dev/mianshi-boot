package org.jeecg.modules.mianshi.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "码上 Offer 运营概览")
public class CoDashboardOverviewVO {
    private Long totalUsers;
    private Long todayNewUsers;
    private Long todayActiveUsers;
    private Long enabledQuestions;
    private Long enabledCategories;
    private Long todayQuestionCount;
    private Long todayLearners;
    private Long todayInterviews;
    private Long todayAvgScore;
    private Long resumeCount;
    private Long todayCheckins;
    private Long favoriteCount;
    private Long aiSessionCount;
    private Long emptyCategoryCount;
    private Long disabledUserCount;
    private Long interviewNoReportCount;
    private Long skillQuestions;
    private Long companyQuestions;
    private Long specialQuestions;
}
