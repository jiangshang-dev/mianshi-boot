package org.jeecg.modules.blog.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "用户投稿专栏")
public class BlogSubmitDTO {
    private String id;
    private String categoryId;
    private String title;
    private String summary;
    private String coverUrl;
    private String content;
}
