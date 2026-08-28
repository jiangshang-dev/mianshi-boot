package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class CommentVoteRequest {
    private String userId;
    private String commentId;
    /** 1赞 -1踩，再点一次同按钮取消 */
    private Integer vote;
}
