package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import org.jeecg.modules.base.moderation.ContentAuditHandler;
import org.jeecg.modules.base.moderation.ContentAuditMessage;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestionCommentAuditHandler implements ContentAuditHandler {

    private final CoQuestionCommentService questionCommentService;

    @Override
    public boolean supports(String biz) {
        return ContentAuditMessage.QUESTION_COMMENT.equals(biz);
    }

    @Override
    public void audit(String biz, String targetId) {
        questionCommentService.auditComment(targetId);
    }
}
