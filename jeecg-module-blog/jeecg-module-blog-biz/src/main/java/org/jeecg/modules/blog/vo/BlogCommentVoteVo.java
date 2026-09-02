package org.jeecg.modules.blog.vo;

import lombok.Data;

@Data
public class BlogCommentVoteVo {
    private String commentId;
    private int likeCount;
    private int dislikeCount;
    private int myVote;
}
