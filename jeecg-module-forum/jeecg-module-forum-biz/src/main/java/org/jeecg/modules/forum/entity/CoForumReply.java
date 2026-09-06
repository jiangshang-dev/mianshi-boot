package org.jeecg.modules.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
@TableName("co_forum_reply")
public class CoForumReply implements Serializable {
    public static final int STATUS_REJECTED = 0;
    public static final int STATUS_PUBLIC = 1;
    public static final int STATUS_PENDING = 2;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    private String postId;
    private Long userId;
    @TableField(exist = false)
    private String nickname;
    private String parentId;
    private Long replyToUserId;
    private String replyToNickname;
    private String content;
    private Integer status;
    private String rejectReason;
    private Integer likeCount;
    private Integer featured;
    private String ipAddress;
    @TableField(exist = false)
    private Integer depth;
    @TableField(exist = false)
    private List<CoForumReply> children;
}
