package org.jeecg.modules.mianshi.vo;

import lombok.Data;

@Data
public class CoInboxItemVo {

    private String id;
    private String title;
    private String content;
    private boolean read;
    private String createTime;
    private String targetType;
}
