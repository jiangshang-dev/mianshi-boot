package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class CommentVoteResult {
    private String commentId;
    private Integer likeCount;
    private Integer dislikeCount;
    /** 当前用户：1赞 -1踩 0未表态 */
    private Integer myVote;
}
