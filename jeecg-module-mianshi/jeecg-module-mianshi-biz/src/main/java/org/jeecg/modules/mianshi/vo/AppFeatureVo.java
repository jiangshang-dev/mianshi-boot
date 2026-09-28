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
    /** 会员总开关：关闭后不校验额度、不展示会员标识与付费入口 */
    private boolean memberEnabled = true;
    /** 底部专栏 Tab，关闭后 App 彻底不显示 */
    private boolean blogEnabled = true;
    /** 底部广场 Tab，关闭后 App 彻底不显示 */
    private boolean forumEnabled = true;
    /** 首页「AI辅助面试」：听真人面试官，给候选人答法 */
    private boolean listenAiEnabled = true;
}
