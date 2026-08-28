package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.config.AliyunGreenProperties;
import org.jeecg.modules.mianshi.mapper.CoCommentUserGuardMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CommentUserGuardService {

    public static final String DISABLED_MSG = "因多次违规评论，评论功能已禁用，请联系管理员开启";

    private final CoCommentUserGuardMapper mapper;
    private final AliyunGreenProperties greenProperties;

    public boolean isEnabled(String userId) {
        if (StringUtils.isBlank(userId) || "anonymous".equals(userId)) {
            return true;
        }
        Integer enabled = mapper.findCommentEnabled(userId);
        return enabled == null || enabled != 0;
    }

    public String disabledMessage() {
        return DISABLED_MSG;
    }

    /**
     * 记一次违规。返回提示：未达上限告知剩余次数，达到上限则关闭评论。
     */
    public String onRejected(String userId, String rejectReason) {
        String reason = StringUtils.defaultIfBlank(rejectReason, "内容不符合社区规范");
        if (StringUtils.isBlank(userId) || "anonymous".equals(userId)) {
            return reason;
        }
        int maxViolate = Math.max(1, greenProperties.getMaxViolateCount());
        long now = System.currentTimeMillis();
        mapper.incrementViolate(userId, now);
        mapper.disableIfReached(userId, maxViolate, now);
        return hintForExisting(userId, reason);
    }

    /** 列表回显：不重复计数，只告知审核结果和剩余次数。 */
    public String hintForExisting(String userId, String rejectReason) {
        if (StringUtils.isBlank(userId) || "anonymous".equals(userId)) {
            return "审核不通过，仅自己可见";
        }
        if (!isEnabled(userId)) {
            return "审核不通过，仅自己可见。" + DISABLED_MSG;
        }
        int maxViolate = Math.max(1, greenProperties.getMaxViolateCount());
        int remaining = Math.max(0, maxViolate - nvl(mapper.findViolateCount(userId)));
        if (remaining <= 0) {
            return "审核不通过，仅自己可见。" + DISABLED_MSG;
        }
        return "审核不通过，仅自己可见。你还有 " + remaining + " 次违规将禁用评论";
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
