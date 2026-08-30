package org.jeecg.modules.ai.api.dto;

import lombok.Data;

/**
 * 模拟面试对话请求。与题目讲解 {@link AiChatRequest} 分离，避免共用系统提示词。
 * action: start | chat | finish
 */
@Data
public class AiInterviewRequest {

    private String sessionId;
    private String userId;
    private String role;
    private String level;
    private String difficulty;
    private String resumeId;
    private String resumeFileName;
    private String resumePreview;
    /** 本场考察模块，如 Java 集合、Spring、简历项目 */
    private String focus;
    /** 对应面试官人设 */
    private String interviewerTitle;
    /** start=开场；chat=候选人作答；finish=结束并出报告 */
    private String action;
    private String message;
    /** 登录设备型号，如 HUAWEI Mate 60；也可走请求头 X-Login-Device */
    private String userDevice;
}
