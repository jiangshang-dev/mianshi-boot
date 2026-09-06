package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
@TableName("co_question_comment")
@Schema(description = "题目评论")
public class CoQuestionComment implements Serializable {

    public static final int STATUS_REJECTED = 0;
    public static final int STATUS_PUBLIC = 1;
    public static final int STATUS_PENDING = 2;

    @TableId(type = IdType.INPUT)
    private String id;
    private String questionId;
    private String userId;
    private String parentId;
    private String rootId;
    private String replyToUserId;
    private String replyToNickname;
    private String content;
    /** 1公开 0审核不通过仅作者可见 */
    private Integer status;
    private String rejectReason;
    private Integer likeCount;
    private Integer dislikeCount;
    private String ipAddress;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @TableField(exist = false)
    private String nickname;
    @TableField(exist = false)
    private String avatar;
    @TableField(exist = false)
    private List<CoQuestionComment> replies = new ArrayList<>();
    /** 后台树表用，空则不要返回空数组以免出现无意义展开箭头 */
    @TableField(exist = false)
    private List<CoQuestionComment> children;
    @TableField(exist = false)
    private Integer replyCount;
}
