package org.jeecg.modules.member.api;

/**
 * AI 次数拦截。题目讲解、模拟面试在真正调模型前调用。
 */
public interface AiQuotaFacade {

    String SCENE_QUESTION_AI = "question_ai";
    String SCENE_INTERVIEW_AI = "interview_ai";
    /** AI 辅助面试：每提交一道面试官问题扣一次 */
    String SCENE_LISTEN_AI = "listen_ai";
    String QUOTA_PREFIX = "[MEMBER_QUOTA]";

    /**
     * 扣一次额度。返回 null 表示通过；返回文案（带 {@link #QUOTA_PREFIX}）表示拦截。
     * 会员总开关关闭时直接放行。
     */
    String consume(String userId, String scene);

    /**
     * 会员总开关是否打开。关闭时不校验额度、不强制开通。
     */
    boolean isMemberGateOn();
}
