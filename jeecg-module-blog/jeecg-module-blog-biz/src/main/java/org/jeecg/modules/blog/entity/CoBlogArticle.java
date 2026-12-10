package org.jeecg.modules.blog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_blog_article")
@Schema(description = "专栏文章")
public class CoBlogArticle implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    private String categoryId;
    @TableField(exist = false)
    @Excel(name = "分类", width = 12)
    private String categoryName;
    @Excel(name = "标题", width = 28)
    private String title;
    private String summary;
    private String coverUrl;
    @Schema(description = "Markdown 正文")
    private String content;
    @Excel(name = "作者", width = 12)
    private String authorName;
    @Schema(description = "投稿用户ID，后台发布可为空")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long authorUserId;
    @Schema(description = "驳回原因")
    private String rejectReason;
    @Excel(name = "会员全文", width = 10)
    private Integer vipOnly;
    /** FREE/PLATFORM_VIP/SPACE_VIP/PAID */
    private String accessType;
    /** 付费阅读所需积分（accessType=PAID 时生效） */
    private Integer payPoints;
    /** SPACE_VIP 可阅读的套餐ID，逗号分隔；空表示该博主任意套餐 */
    private String spacePlanIds;
    private String vipPreview;
    @Excel(name = "推荐", width = 8)
    private Integer recommend;
    @Excel(name = "状态", width = 8)
    @Schema(description = "0待审核/下架 1已上架 2已驳回")
    private Integer status;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    private Integer favoriteCount;
    private Integer sortNo;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date publishTime;
    private String remark;
    private String ipAddress;
}
