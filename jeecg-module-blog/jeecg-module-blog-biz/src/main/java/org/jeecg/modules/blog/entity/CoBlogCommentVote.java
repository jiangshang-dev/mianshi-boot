package org.jeecg.modules.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_blog_comment_vote")
public class CoBlogCommentVote implements Serializable {
    public static final int LIKE = 1;
    public static final int DISLIKE = -1;

    @TableId(type = IdType.INPUT)
    private String id;
    private Date createTime;
    private String commentId;
    private Long userId;
    private Integer vote;
}
