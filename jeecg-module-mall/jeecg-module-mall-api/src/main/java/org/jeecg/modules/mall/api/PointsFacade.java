package org.jeecg.modules.mall.api;

import java.util.List;

/**
 * 积分增减与流水。签到、刷题、会员开通只依赖此门面，不直接碰积分表。
 */
public interface PointsFacade {

    int balance(Long userId);

    /**
     * 加积分并写流水。amount &lt;= 0 时忽略。
     * @return 加完后的余额
     */
    int add(Long userId, int amount, String bizType, String bizId, String remark);

    /**
     * 同一 userId + bizType + bizId 只发一次。已发过返回 false。
     */
    boolean addOnce(Long userId, int amount, String bizType, String bizId, String remark);

    /**
     * 扣积分。余额不足抛业务异常。
     */
    int deduct(Long userId, int amount, String bizType, String bizId, String remark);

    int sumToday(Long userId, String bizType);

    List<PointsLedgerItem> recent(Long userId, int limit);
}
