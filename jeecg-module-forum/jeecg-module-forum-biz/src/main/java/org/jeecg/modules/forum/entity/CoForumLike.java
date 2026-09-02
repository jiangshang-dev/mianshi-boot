package org.jeecg.modules.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_forum_like")
public class CoForumLike implements Serializable {
    public static final String TYPE_POST = "post";
    public static final String TYPE_REPLY = "reply";

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Date createTime;
    private Long userId;
    private String targetType;
    private String targetId;
}
