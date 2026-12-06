package org.jeecg.modules.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 专栏积分解锁记录。
 */
@Data
@TableName("co_blog_unlock")
public class CoBlogUnlock implements Serializable {
    @TableId(type = IdType.INPUT)
    private String id;
    private String articleId;
    private Long userId;
    private Integer payPoints;
    private Date createTime;
}
