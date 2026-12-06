package org.jeecg.modules.space.api;

import org.jeecg.modules.space.api.model.SpaceMemberPlanView;
import org.jeecg.modules.space.api.model.SpaceMemberState;

import java.util.List;

/**
 * 空间会员对外能力：只负责会员状态与权益，不涉及内容权限判定。
 */
public interface SpaceMemberFacade {

    /** 用户是否为该空间的有效会员 */
    boolean isActiveMember(Long userId, String spaceId);

    /** 用户在该空间的会员状态 */
    SpaceMemberState state(Long userId, String spaceId);

    /** 空间可售套餐 */
    List<SpaceMemberPlanView> listPlans(String spaceId);

    /** 支付成功后授予/续期空间会员（按 orderId 幂等） */
    void grant(Long userId, String spaceId, String planId, String orderId, String source);

    /** 退款按订单撤销（只回滚该订单对应权益） */
    void revokeByOrder(String orderId, String reason);
}
