package org.jeecg.modules.base.moderation;

public interface ContentAuditHandler {
    boolean supports(String biz);

    void audit(String biz, String targetId);
}
