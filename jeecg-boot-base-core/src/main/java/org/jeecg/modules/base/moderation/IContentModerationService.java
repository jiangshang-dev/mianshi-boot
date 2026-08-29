package org.jeecg.modules.base.moderation;

public interface IContentModerationService {

    ModerationResult moderate(String content);
}
