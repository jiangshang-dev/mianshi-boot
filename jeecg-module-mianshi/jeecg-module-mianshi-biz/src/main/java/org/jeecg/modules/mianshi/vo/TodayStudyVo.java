package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class TodayStudyVo {

    private Integer questionCount = 0;
    private Integer minutes = 0;
    private Integer mastered = 0;
    private Integer toReview = 0;

    public static TodayStudyVo empty() {
        TodayStudyVo vo = new TodayStudyVo();
        vo.setQuestionCount(0);
        vo.setMinutes(0);
        vo.setMastered(0);
        vo.setToReview(0);
        return vo;
    }
}
