package org.jeecg.modules.ai.api.dto;

import lombok.Data;

@Data
public class AiChatRequest {

    private String questionId;
    private String title;
    private String message;
    private String sessionId;
    private String userId;
    /** 登录设备型号，如 HUAWEI Mate 60；也可走请求头 X-Login-Device */
    private String userDevice;
}
