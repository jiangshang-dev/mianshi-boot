package org.jeecg.modules.forum.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class ForumReplyVo {
    private String id;
    private String postId;
    private Long userId;
    private String nickname;
    private String avatar;
    private String parentId;
    private String replyToNickname;
    private String content;
    private boolean rejected;
    private boolean pending;
    private boolean author;
    private String rejectHint;
    private boolean featured;
    private boolean liked;
    private boolean mine;
    private int likeCount;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String ipAddress;
}
