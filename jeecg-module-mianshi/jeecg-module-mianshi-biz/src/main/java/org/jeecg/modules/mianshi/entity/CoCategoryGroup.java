package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
@TableName("co_category_group")
@Schema(description = "题库分区（首页技能/公司/专项等）")
public class CoCategoryGroup implements Serializable {

    @TableId(type = IdType.INPUT)
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @Excel(name = "分区编码", width = 14)
    @Schema(description = "与 co_category.group_name 对应，如 技能/公司/专项")
    private String name;
    @Excel(name = "展示标题", width = 16)
    @Schema(description = "App 首页分区标题，如 热门技能")
    private String title;
    @Excel(name = "标签底色", width = 12)
    private String bgColor;
    @Excel(name = "文字颜色", width = 12)
    private String textColor;
    @Excel(name = "排序", width = 8)
    private Integer orderNum;
    @Excel(name = "状态", width = 8)
    private Integer status;
    private String remark;
}
