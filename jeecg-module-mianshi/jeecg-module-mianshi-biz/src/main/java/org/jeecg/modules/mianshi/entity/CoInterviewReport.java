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
@TableName("co_interview_report")
@Schema(description = "模拟面试报告")
public class CoInterviewReport implements Serializable {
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
    @Excel(name = "会话ID", width = 20)
    private String sessionId;
    @Excel(name = "综合分", width = 8)
    private Integer score;
    @Excel(name = "正确性", width = 8)
    private Integer accuracy;
    @Excel(name = "深度", width = 8)
    private Integer depth;
    @Excel(name = "表达", width = 8)
    private Integer expression;
    private String advantages;
    private String problems;
    private String suggestions;
    @Excel(name = "评语", width = 40)
    private String summary;
}
