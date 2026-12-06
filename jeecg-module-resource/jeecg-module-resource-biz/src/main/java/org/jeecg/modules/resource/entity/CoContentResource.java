package org.jeecg.modules.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 内容与资源关联。同一资源可被多个内容引用，不重复维护链接。
 */
@Data
@TableName("co_content_resource")
public class CoContentResource implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    /** BLOG/FORUM/VIDEO/COLUMN */
    private String contentType;
    private String contentId;
    private String resourceId;
    private Integer isPrimary;
    private Integer sortNo;
    private Date createTime;
}
