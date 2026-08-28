package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class AppFeatureVo {
    /** App 题目详情是否展示评论区 */
    private boolean commentEnabled = true;
    /** 题目详情页 AI 问答 */
    private boolean questionAiEnabled = true;
    /** 底部 Tab AI 模拟面试 */
    private boolean interviewAiEnabled = true;
}
