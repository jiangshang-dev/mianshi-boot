package org.jeecg.modules.ai.api.dto;

import lombok.Data;

/**
 * 打开一场 AI 辅助面试。只带简历，不带模拟面试的岗位/难度/面试官人设。
 */
@Data
public class AiListenSessionRequest {

    private String userId;
    private String resumeId;
    private String resumeFileName;
    private String resumePreview;
    private String userDevice;
}
