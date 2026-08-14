package org.jeecg.modules.docs.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CdCreateNodeDTO {
    @NotBlank
    @Schema(description = "folder/doc/bitable/sheet/slides/...")
    private String nodeType;
    private String title;
    private String spaceId;
    private String parentId;
    @Schema(description = "blank_doc / blank_bitable")
    private String tplCode;
}
