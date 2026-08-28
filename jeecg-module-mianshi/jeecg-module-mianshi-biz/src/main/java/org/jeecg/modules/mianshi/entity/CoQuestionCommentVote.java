package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_question_comment_vote")
public class CoQuestionCommentVote implements Serializable {
    public static final int LIKE = 1;
    public static final int DISLIKE = -1;

    @TableId(type = IdType.INPUT)
    private String id;
    private String commentId;
    private String userId;
    /** 1赞 -1踩 */
    private Integer vote;
    private Date createTime;
}
