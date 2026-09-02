package org.jeecg.modules.blog.dto;

import lombok.Data;

@Data
public class BlogCommentVoteDTO {
    private String commentId;
    private Integer vote;
}
