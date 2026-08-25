package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class AppInterviewOptionItem {
    private String name;
    private String interviewerTitle;
    private String aliases;
    private String focusModules;
    private Integer isDefault;
}
