package org.jeecg.modules.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_forum_favorite")
public class CoForumFavorite implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Date createTime;
    private String postId;
    private Long userId;
    private String title;
}
