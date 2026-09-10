package org.jeecg.modules.book.entity;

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
@TableName("co_book")
@Schema(description = "技术图书")
public class CoBook implements Serializable {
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
    @Excel(name = "书名", width = 28)
    private String title;
    private String subtitle;
    @Excel(name = "作者", width = 12)
    private String authorName;
    private String coverUrl;
    @Schema(description = "图书文件地址，仅后台与阅读接口使用")
    private String pdfUrl;
    private String quoteText;
    private String tag;
    private Integer pageCount;
    private Integer viewCount;
    private Integer likeCount;
    @Excel(name = "本周精选", width = 10)
    private Integer recommend;
    @Excel(name = "精选", width = 8)
    private Integer featured;
    @Excel(name = "排序", width = 8)
    private Integer sortNo;
    @Excel(name = "状态", width = 8)
    private Integer status;
    private String remark;
}
