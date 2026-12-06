package org.jeecg.modules.video.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 视频评论（多级）。
 */
@Data
@TableName("co_video_comment")
public class CoVideoComment implements Serializable {
    public static final int STATUS_HIDDEN = 0;
    public static final int STATUS_PUBLIC = 1;

    @TableId(type = IdType.INPUT)
    private String id;
    private String videoId;
    private Long userId;
    private String parentId;
    private String rootId;
    private Long replyToUserId;
    private String replyToNickname;
    private String content;
    private Integer likeCount;
    private Integer dislikeCount;
    private Integer status;
    private Date createTime;
    private Date updateTime;
}
