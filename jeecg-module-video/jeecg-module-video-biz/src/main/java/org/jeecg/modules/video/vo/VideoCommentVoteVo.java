package org.jeecg.modules.video.vo;

import lombok.Data;

@Data
public class VideoCommentVoteVo {
    private String commentId;
    private int likeCount;
    private int dislikeCount;
    private int myVote;
}
