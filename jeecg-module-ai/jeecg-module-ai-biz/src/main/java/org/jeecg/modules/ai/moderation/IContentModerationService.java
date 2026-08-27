package org.jeecg.modules.ai.moderation;

public interface IContentModerationService {

    ModerationResult moderate(String content);
}
