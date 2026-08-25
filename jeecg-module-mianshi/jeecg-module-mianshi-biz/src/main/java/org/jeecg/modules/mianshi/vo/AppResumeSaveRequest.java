package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class AppResumeSaveRequest {
    private String userId;
    private String fileName;
    private Long fileSize;
    private String mimeType;
    private String textPreview;
    private String textContent;
}
