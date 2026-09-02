package org.jeecg.modules.base.moderation;

import lombok.Data;

import java.io.Serializable;

@Data
public class ContentAuditMessage implements Serializable {
    public static final String FORUM_POST = "forum_post";
    public static final String FORUM_REPLY = "forum_reply";
    public static final String BLOG_COMMENT = "blog_comment";
    public static final String QUESTION_COMMENT = "question_comment";
    public static final String QUEUE = "co.content.audit";
    public static final String HINT_PENDING = "审核中，仅自己可见";

    private String biz;
    private String targetId;
}
