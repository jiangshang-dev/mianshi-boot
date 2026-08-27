package org.jeecg.modules.mianshi.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "发送站内信")
public class CoInboxSendRequest {

    private String title;
    private String content;
    /** ALL / USERS */
    private String targetType;
    private List<String> userIds;
}
