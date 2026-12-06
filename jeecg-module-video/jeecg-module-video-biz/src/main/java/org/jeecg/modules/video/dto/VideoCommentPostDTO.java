package org.jeecg.modules.video.dto;

import lombok.Data;

@Data
public class VideoCommentPostDTO {
    private String parentId;
    private String content;
}
