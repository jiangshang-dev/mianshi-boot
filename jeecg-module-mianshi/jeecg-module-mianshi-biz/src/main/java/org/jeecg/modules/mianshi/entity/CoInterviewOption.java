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
@TableName("co_interview_option")
@Schema(description = "模拟面试选项")
public class CoInterviewOption implements Serializable {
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
    @Excel(name = "类型", width = 14)
    @Schema(description = "role/level/difficulty")
    private String optionType;
    @Excel(name = "名称", width = 16)
    private String name;
    @Excel(name = "面试官", width = 20)
    private String interviewerTitle;
    @Excel(name = "匹配词", width = 24)
    private String aliases;
    @Excel(name = "考察方向", width = 30)
    private String focusModules;
    @Excel(name = "默认", width = 8)
    private Integer isDefault;
    @Excel(name = "排序", width = 8)
    private Integer orderNum;
    @Excel(name = "状态", width = 8)
    private Integer status;
    private String remark;
}
