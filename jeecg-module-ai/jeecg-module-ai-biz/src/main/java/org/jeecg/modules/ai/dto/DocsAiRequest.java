package org.jeecg.modules.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 云文档 AI：润色 / 帮写 / 对话 / 多维表格搭建。
 */
@Data
@Schema(description = "云文档AI请求")
public class DocsAiRequest {
    @NotBlank
    @Schema(description = "polish/write/chat/bitable_build")
    private String scene;
    @NotBlank
    private String content;
    @Schema(description = "文档上下文摘录")
    private String context;
    @Schema(description = "会话ID，仅 chat 使用")
    private String sessionId;
    @Schema(description = "关联节点")
    private String nodeId;
}
