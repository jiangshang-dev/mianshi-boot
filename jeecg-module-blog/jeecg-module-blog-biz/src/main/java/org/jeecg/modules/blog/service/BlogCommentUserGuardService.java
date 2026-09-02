package org.jeecg.modules.blog.service;

import lombok.RequiredArgsConstructor;
import org.jeecg.config.AliyunGreenProperties;
import org.jeecg.modules.blog.mapper.CoBlogUserGuardMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BlogCommentUserGuardService {

    public static final String DISABLED_MSG = "因多次违规，专栏评论功能已禁用，请联系管理员开启";

    private final CoBlogUserGuardMapper mapper;
    private final AliyunGreenProperties greenProperties;

    public boolean isEnabled(Long userId) {
        if (userId == null) {
            return false;
        }
        Integer enabled = mapper.findCommentEnabled(userId);
        return enabled == null || enabled != 0;
    }

    public String disabledMessage() {
        return DISABLED_MSG;
    }

    public String onRejected(Long userId, String rejectReason) {
        String reason = (rejectReason == null || rejectReason.isBlank()) ? "内容不符合社区规范" : rejectReason;
        if (userId == null) {
            return reason;
        }
        int maxViolate = Math.max(1, greenProperties.getMaxViolateCount());
        long now = System.currentTimeMillis();
        mapper.incrementViolate(userId, now);
        mapper.disableIfReached(userId, maxViolate, now);
        return hintForExisting(userId, reason);
    }

    public String hintForExisting(Long userId, String rejectReason) {
        if (userId == null) {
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
