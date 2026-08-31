package org.jeecg.modules.mianshi.entity;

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
@TableName("co_question_report")
@Schema(description = "题目纠错")
public class CoQuestionReport implements Serializable, CoHasUsername {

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
    @Excel(name = "用户ID", width = 20)
    private String userId;
    @Excel(name = "用户名", width = 20)
    @TableField(exist = false)
    private String username;
    @Excel(name = "题目ID", width = 20)
    private String questionId;
    @Excel(name = "题目标题", width = 40)
    private String questionTitle;
    @Excel(name = "类型", width = 16)
    private String reportType;
    @Excel(name = "说明", width = 50)
    private String content;
    @Excel(name = "联系方式", width = 20)
    private String contact;
    @Excel(name = "状态", width = 10)
    private Integer status;
    private String remark;
}
