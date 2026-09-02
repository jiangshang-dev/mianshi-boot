package org.jeecg.modules.blog.dto;

import lombok.Data;

@Data
public class BlogCommentPostDTO {
    private String parentId;
    private String content;
}
