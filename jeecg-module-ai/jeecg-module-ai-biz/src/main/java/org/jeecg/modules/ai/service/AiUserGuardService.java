package org.jeecg.modules.ai.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.api.dto.AiChatChunk;
import org.jeecg.modules.ai.config.AliyunGreenProperties;
import org.jeecg.modules.ai.mapper.CoAiUserGuardMapper;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * 账号 AI 开关：审核拒绝累计次数，达到上限后关闭 AI。
 */
@Service
@RequiredArgsConstructor
public class AiUserGuardService {

    public static final String DISABLED_MSG = "因多次违规提问，AI 功能已禁用";

    private final CoAiUserGuardMapper mapper;
    private final AliyunGreenProperties greenProperties;

    public boolean isEnabled(String userId) {
        if (isAnonymous(userId)) {
            return true;
        }
        Integer enabled = mapper.findAiEnabled(userId);
        return enabled == null || enabled != 0;
    }

    public String disabledMessage() {
        return DISABLED_MSG;
    }

    public Flux<AiChatChunk> error(String sessionId, String message) {
        long createdAt = System.currentTimeMillis();
        return Flux.just(AiChatChunk.error(sessionId, message, message, message, createdAt));
    }

    /**
     * 记一次违规。返回提示文案：未达上限告知剩余次数，达到上限则关闭 AI。
     */
    public String onRejected(String userId, String rejectPrefix) {
        String prefix = StringUtils.defaultIfBlank(rejectPrefix, "提问不合规，请换个问题");
        if (isAnonymous(userId)) {
            return prefix;
        }
        int maxViolate = Math.max(1, greenProperties.getMaxViolateCount());
        long now = System.currentTimeMillis();
        mapper.incrementViolate(userId, now);
        mapper.disableIfReached(userId, maxViolate, now);
        int used = nvl(mapper.findViolateCount(userId));
        int remaining = Math.max(0, maxViolate - used);
        if (remaining <= 0 || !isEnabled(userId)) {
            return prefix + "。" + DISABLED_MSG;
        }
        return prefix + "。你还有 " + remaining + " 次违规将禁用 AI 功能";
    }

    private static boolean isAnonymous(String userId) {
        return StringUtils.isBlank(userId) || "anonymous".equals(userId);
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
