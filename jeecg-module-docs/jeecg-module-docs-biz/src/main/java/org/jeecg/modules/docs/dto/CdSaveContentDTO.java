package org.jeecg.modules.docs.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

@Data
@Schema(description = "保存文档正文")
public class CdSaveContentDTO {
    private Long revision;
    private String title;
    private String markdown;
    private String plainText;
    private Map<String, Object> content;
}
