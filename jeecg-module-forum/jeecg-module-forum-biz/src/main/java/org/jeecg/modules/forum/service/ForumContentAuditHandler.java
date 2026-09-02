package org.jeecg.modules.forum.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.base.moderation.ContentAuditHandler;
import org.jeecg.modules.base.moderation.ContentAuditMessage;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ForumContentAuditHandler implements ContentAuditHandler {

    private final ForumAppService forumAppService;

    @Override
    public boolean supports(String biz) {
        return ContentAuditMessage.FORUM_POST.equals(biz) || ContentAuditMessage.FORUM_REPLY.equals(biz);
    }

    @Override
    public void audit(String biz, String targetId) {
        if (ContentAuditMessage.FORUM_POST.equals(biz)) {
            forumAppService.auditPost(targetId);
            return;
        }
        forumAppService.auditReply(targetId);
    }
}
