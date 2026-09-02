package org.jeecg.modules.blog.service;

import lombok.RequiredArgsConstructor;
import org.jeecg.modules.base.moderation.ContentAuditHandler;
import org.jeecg.modules.base.moderation.ContentAuditMessage;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlogCommentAuditHandler implements ContentAuditHandler {

    private final BlogCommentAppService blogCommentAppService;

    @Override
    public boolean supports(String biz) {
        return ContentAuditMessage.BLOG_COMMENT.equals(biz);
    }

    @Override
    public void audit(String biz, String targetId) {
        blogCommentAppService.auditComment(targetId);
    }
}
