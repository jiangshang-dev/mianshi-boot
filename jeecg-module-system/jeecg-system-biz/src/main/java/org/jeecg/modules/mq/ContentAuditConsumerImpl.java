package org.jeecg.modules.mq;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.base.moderation.AliyunContentModerationService;
import org.jeecg.modules.base.moderation.ModerationResult;
import org.jeecg.modules.base.mq.ContentAuditConsumer;
import org.jeecg.modules.base.mq.MessageEntity;
import org.jeecg.modules.blog.entity.CoBlogComment;
import org.jeecg.modules.blog.mapper.CoBlogArticleMapper;
import org.jeecg.modules.blog.service.BlogCommentUserGuardService;
import org.jeecg.modules.blog.service.CoBlogCommentService;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.forum.entity.CoForumReply;
import org.jeecg.modules.forum.mapper.CoForumPostMapper;
import org.jeecg.modules.forum.service.CoForumPostService;
import org.jeecg.modules.forum.service.CoForumReplyService;
import org.jeecg.modules.forum.service.ForumPostRewardService;
import org.jeecg.modules.forum.service.ForumUserGuardService;
import org.jeecg.modules.mianshi.entity.CoQuestionComment;
import org.jeecg.modules.mianshi.mapper.CoQuestionCommentMapper;
import org.jeecg.modules.mianshi.service.CommentUserGuardService;
import org.springframework.stereotype.Service;

import java.util.Date;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContentAuditConsumerImpl implements ContentAuditConsumer {

    private final AliyunContentModerationService moderationService;
    private final CoForumPostService forumPostService;
    private final CoForumReplyService forumReplyService;
    private final CoForumPostMapper forumPostMapper;
    private final ForumUserGuardService forumGuardService;
    private final ForumPostRewardService forumPostRewardService;
    private final CoBlogCommentService blogCommentService;
    private final CoBlogArticleMapper blogArticleMapper;
    private final BlogCommentUserGuardService blogGuardService;
    private final CoQuestionCommentMapper questionCommentMapper;
    private final CommentUserGuardService questionGuardService;

    @Override
    public void audit(MessageEntity message) {
        String id = message.getKey();
        String text = message.getData();
        if (StringUtils.isBlank(text)) {
            text = loadText(message.getType(), id);
        }
        if (StringUtils.isBlank(text)) {
            return;
        }
        ModerationResult result = moderationService.moderate(text);
        boolean pass = !result.isReject();
        String reason = pass ? null : StringUtils.defaultIfBlank(result.getReason(), "内容不符合社区规范");
        save(message.getType(), id, pass, reason);
        log.info("内容审核 {} type={} id={}", pass ? "通过" : "拒绝", message.getType(), id);
    }

    private String loadText(MessageEntity.MessageType type, String id) {
        switch (type) {
            case FORUM_POST:
                CoForumPost post = forumPostService.getById(id);
                if (post == null || post.getStatus() == null || post.getStatus() != CoForumPost.STATUS_PENDING) {
                    return null;
                }
                return StringUtils.defaultString(post.getTitle()) + "\n" + StringUtils.defaultString(post.getContent());
            case FORUM_REPLY:
                CoForumReply reply = forumReplyService.getById(id);
                if (reply == null || reply.getStatus() == null || reply.getStatus() != CoForumReply.STATUS_PENDING) {
                    return null;
                }
                return StringUtils.defaultString(reply.getContent());
            case BLOG_COMMENT:
                CoBlogComment blog = blogCommentService.getById(id);
                if (blog == null || blog.getStatus() == null || blog.getStatus() != CoBlogComment.STATUS_PENDING) {
                    return null;
                }
                return StringUtils.defaultString(blog.getContent());
            case QUESTION_COMMENT:
                CoQuestionComment question = questionCommentMapper.selectById(id);
                if (question == null || question.getStatus() == null || question.getStatus() != CoQuestionComment.STATUS_PENDING) {
                    return null;
                }
                return StringUtils.defaultString(question.getContent());
            default:
                return null;
        }
    }

    private void save(MessageEntity.MessageType type, String id, boolean pass, String reason) {
        Date now = new Date();
        switch (type) {
            case FORUM_POST:
                CoForumPost post = forumPostService.getById(id);
                if (post == null) {
                    return;
                }
                post.setStatus(pass ? CoForumPost.STATUS_PUBLIC : CoForumPost.STATUS_REJECTED);
                post.setRejectReason(reason);
                post.setUpdateTime(now);
                forumPostService.updateById(post);
                if (pass) {
                    // onApproved 内会同步 ES，避免审核消费者直接依赖 SearchSyncProducer 形成循环依赖
                    forumPostRewardService.onApproved(post);
                } else if (post.getUserId() != null) {
                    forumGuardService.onRejected(post.getUserId(), reason);
                }
                break;
            case FORUM_REPLY:
                CoForumReply reply = forumReplyService.getById(id);
                if (reply == null) {
                    return;
                }
                reply.setStatus(pass ? CoForumReply.STATUS_PUBLIC : CoForumReply.STATUS_REJECTED);
                reply.setRejectReason(reason);
                reply.setUpdateTime(now);
                forumReplyService.updateById(reply);
                if (pass && StringUtils.isNotBlank(reply.getPostId())) {
                    forumPostMapper.addReply(reply.getPostId(), 1);
                }
                if (!pass && reply.getUserId() != null) {
                    forumGuardService.onRejected(reply.getUserId(), reason);
                }
                break;
            case BLOG_COMMENT:
                CoBlogComment blog = blogCommentService.getById(id);
                if (blog == null) {
                    return;
                }
                blog.setStatus(pass ? CoBlogComment.STATUS_PUBLIC : CoBlogComment.STATUS_REJECTED);
                blog.setRejectReason(reason);
                blog.setUpdateTime(now);
                blogCommentService.updateById(blog);
                if (pass && StringUtils.isNotBlank(blog.getArticleId())) {
                    blogArticleMapper.addComment(blog.getArticleId(), 1);
                }
                if (!pass && blog.getUserId() != null) {
                    blogGuardService.onRejected(blog.getUserId(), reason);
                }
                break;
            case QUESTION_COMMENT:
                CoQuestionComment question = questionCommentMapper.selectById(id);
                if (question == null) {
                    return;
                }
                question.setStatus(pass ? CoQuestionComment.STATUS_PUBLIC : CoQuestionComment.STATUS_REJECTED);
                question.setRejectReason(reason);
                question.setUpdateTime(now);
                questionCommentMapper.updateById(question);
                if (!pass && StringUtils.isNotBlank(question.getUserId())) {
                    questionGuardService.onRejected(question.getUserId(), reason);
                }
                break;
            default:
        }
    }
}
