package org.jeecg.modules.member.api;

/**
 * 商城积分兑会员等跨模块开通，不直接依赖 member-biz。
 */
public interface MemberGrantFacade {

    /**
     * 按天数开通或续期。同一 orderId 只发一次。days &lt;= 0 忽略。
     */
    void grantDays(Long userId, int days, String source, String orderId, String remark);
}
