package org.jeecg.modules.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_blog_favorite")
public class CoBlogFavorite implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Date createTime;
    private String articleId;
    private Long userId;
    private String title;
}
