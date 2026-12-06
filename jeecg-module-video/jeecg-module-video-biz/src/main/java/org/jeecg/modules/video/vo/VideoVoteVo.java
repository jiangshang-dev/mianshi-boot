package org.jeecg.modules.video.vo;

import lombok.Data;

@Data
public class VideoVoteVo {
    private String videoId;
    private int likeCount;
    private int dislikeCount;
    private int myVote;
}
