package org.jeecg.modules.video.dto;

import lombok.Data;

@Data
public class VideoVoteDTO {
    /** 1 赞，-1 踩 */
    private Integer vote;
}
