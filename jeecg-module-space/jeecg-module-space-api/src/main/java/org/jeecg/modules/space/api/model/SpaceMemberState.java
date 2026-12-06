package org.jeecg.modules.space.api.model;

/**
 * 用户与某个空间的会员关系状态。
 */
public enum SpaceMemberState {
    /** 未开通 */
    NONE,
    /** 有效期内 */
    ACTIVE,
    /** 已过期 */
    EXPIRED
}
