package org.jeecg.modules.video.dto;

import lombok.Data;

@Data
public class VideoCommentVoteDTO {
    private String commentId;
    /** 1 赞，-1 踩 */
    private Integer vote;
}
