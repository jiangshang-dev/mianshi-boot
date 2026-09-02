package org.jeecg.modules.forum.dto;

import lombok.Data;

import java.util.List;

@Data
public class ForumPostCreateDTO {
    private String categoryId;
    private String title;
    private String content;
    private List<String> images;
}
