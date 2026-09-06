package org.jeecg.modules.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_content_report")
@Schema(description = "内容举报")
public class CoContentReport implements Serializable {

    public static final String TYPE_FORUM_POST = "FORUM_POST";
    public static final String TYPE_FORUM_REPLY = "FORUM_REPLY";
    public static final String TYPE_BLOG_ARTICLE = "BLOG_ARTICLE";
    public static final String TYPE_BLOG_COMMENT = "BLOG_COMMENT";
    public static final String TYPE_QUESTION_COMMENT = "QUESTION_COMMENT";

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    private Long userId;
    private String targetType;
    private String targetId;
    private String targetTitle;
    private String reportType;
    private String content;
    private String ipAddress;
    /** 0待处理 1已处理 2已忽略 */
    private Integer status;
    @TableField(exist = false)
    private String username;
}
