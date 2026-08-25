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
@TableName("co_user_study_daily")
@Schema(description = "每日学习统计")
public class CoUserStudyDaily implements Serializable, CoHasUsername {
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
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "学习日期", width = 14, format = "yyyy-MM-dd")
    private Date studyDate;
    @Excel(name = "刷题数", width = 10)
    private Integer questionCount;
    @Excel(name = "分钟", width = 10)
    private Integer minutes;
    @Excel(name = "新掌握", width = 10)
    private Integer masteredCount;
    @Excel(name = "待复习", width = 10)
    private Integer toReviewCount;
}
