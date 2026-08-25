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
@TableName("co_interview_question")
@Schema(description = "模拟面试题库")
public class CoInterviewQuestion implements Serializable {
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
    @Excel(name = "岗位", width = 16)
    private String role;
    @Excel(name = "经验", width = 12)
    private String level;
    @Excel(name = "难度", width = 12)
    private String difficulty;
    @Excel(name = "主题", width = 16)
    private String topic;
    @Excel(name = "问题", width = 50)
    private String question;
    @Excel(name = "关键词", width = 30)
    private String keywords;
    @Excel(name = "追问", width = 40)
    private String followUp;
    @Excel(name = "排序", width = 8)
    private Integer orderNum;
    @Excel(name = "状态", width = 8)
    private Integer status;
}
