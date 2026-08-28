package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class CommentPostRequest {
    private String userId;
    private String questionId;
    private String parentId;
    private String content;
}
