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

    /** 博主用户 ID 对应的空间 ID，未建空间返回 null */
    String spaceIdOfOwner(Long ownerUserId);

    /** 用户是否为该博主空间的有效会员（内容鉴权用） */
    boolean isActiveMemberOfOwner(Long userId, Long ownerUserId);

    /** 用户在该博主空间的当前有效套餐 ID，非会员返回 null */
    String activePlanIdOfOwner(Long userId, Long ownerUserId);

    /** 支付成功后授予/续期空间会员（按 orderId 幂等） */
    void grant(Long userId, String spaceId, String planId, String orderId, String source);

    /** 退款按订单撤销（只回滚该订单对应权益） */
    void revokeByOrder(String orderId, String reason);
}
