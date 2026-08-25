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
@TableName("co_resume")
@Schema(description = "用户简历")
public class CoResume implements Serializable, CoHasUsername {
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
    @Excel(name = "文件名", width = 24)
    private String fileName;
    @Excel(name = "文件路径", width = 30)
    private String fileUrl;
    private Long fileSize;
    private String mimeType;
    private String textContent;
    @Excel(name = "预览", width = 40)
    private String textPreview;
    @Excel(name = "解析状态", width = 12)
    private String parseStatus;
    private String parseError;
    @Excel(name = "当前简历", width = 10)
    private Integer isCurrent;
}
