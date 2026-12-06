package org.jeecg.modules.video.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 视频评论点赞/点踩。
 */
@Data
@TableName("co_video_comment_vote")
public class CoVideoCommentVote implements Serializable {
    public static final int LIKE = 1;
    public static final int DISLIKE = -1;

    @TableId(type = IdType.INPUT)
    private String id;
    private String commentId;
    private Long userId;
    private Integer vote;
    private Date createTime;
}
