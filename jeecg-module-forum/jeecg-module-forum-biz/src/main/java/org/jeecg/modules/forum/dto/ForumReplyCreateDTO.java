package org.jeecg.modules.forum.dto;

import lombok.Data;

@Data
public class ForumReplyCreateDTO {
    private String postId;
    private String parentId;
    private String content;
}
