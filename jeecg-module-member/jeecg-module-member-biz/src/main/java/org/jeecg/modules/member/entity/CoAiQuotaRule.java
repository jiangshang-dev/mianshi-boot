package org.jeecg.modules.member.entity;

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
@TableName("co_ai_quota_rule")
@Schema(description = "AI 次数规则")
public class CoAiQuotaRule implements Serializable {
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
    @Excel(name = "场景", width = 16)
    @Schema(description = "question_ai/interview_ai/listen_ai")
    private String scene;
    @Excel(name = "周期", width = 10)
    @Schema(description = "day/month")
    private String periodType;
    @Excel(name = "免费次数", width = 10)
    @Schema(description = "未开通会员每周期次数，0=必须会员")
    private Integer freeQuota;
    @Excel(name = "会员次数", width = 10)
    @Schema(description = "会员每周期次数，-1不限")
    private Integer memberQuota;
    @Excel(name = "状态", width = 8)
    private Integer status;
}
