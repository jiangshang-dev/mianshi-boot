package org.jeecg.modules.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_forum_post")
@Schema(description = "广场主帖")
public class CoForumPost implements Serializable {
    public static final int STATUS_REJECTED = 0;
    public static final int STATUS_PUBLIC = 1;
    public static final int STATUS_PENDING = 2;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    private String categoryId;
    @TableField(exist = false)
    @Excel(name = "分类", width = 12)
    private String categoryName;
    private Long userId;
    @TableField(exist = false)
    @Excel(name = "昵称", width = 14)
    private String nickname;
    @Excel(name = "标题", width = 28)
    private String title;
    private String content;
    private String images;
    @Excel(name = "状态", width = 8)
    private Integer status;
    private String rejectReason;
    private Integer pinned;
    private Integer featured;
    private Integer viewCount;
    private Integer likeCount;
    private Integer replyCount;
    private Integer favoriteCount;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastReplyTime;
    private String ipAddress;
}
