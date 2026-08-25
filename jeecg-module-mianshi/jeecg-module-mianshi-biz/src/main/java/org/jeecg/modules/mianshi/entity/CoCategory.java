package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
@TableName("co_category")
@Schema(description = "题库分类")
public class CoCategory implements Serializable {

    @TableId(type = IdType.INPUT)
    @Excel(name = "分类ID", width = 22)
    @Schema(description = "Hutool 雪花数字ID")
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @Excel(name = "名称", width = 16)
    private String name;
    @Excel(name = "图标", width = 8)
    private String icon;
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String parentId;
    @Excel(name = "分组", width = 14)
    private String groupName;
    @Excel(name = "来源", width = 12)
    private String source;
    private String path;
    @Excel(name = "排序", width = 8)
    private Integer orderNum;
    @Excel(name = "题目数", width = 8)
    private Integer articleCount;
    @Excel(name = "状态", width = 8)
    private Integer status;
}
