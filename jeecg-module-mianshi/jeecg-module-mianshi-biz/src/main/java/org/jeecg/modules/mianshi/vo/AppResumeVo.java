package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class AppResumeVo {
    private String id;
    private String fileName;
    private String fileUrl;
    private Long fileSize;
    private String mimeType;
    private String textPreview;
    private String textContent;
    private String parseStatus;
}
