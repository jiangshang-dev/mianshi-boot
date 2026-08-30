package org.jeecg.modules.ai.entity;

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
@TableName("co_ai_chat_session")
@Schema(description = "AI助手会话")
public class CoAiChatSession implements Serializable {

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
    @Excel(name = "题目ID", width = 20)
    private String questionId;
    @Excel(name = "题目标题", width = 40)
    private String questionTitle;
    private String airagAppId;
    @Excel(name = "登录IP", width = 16)
    private String ipAddress;
    @Excel(name = "登录设备", width = 20)
    private String userDevice;
    /** 用户昵称，仅查询展示 */
    @TableField(exist = false)
    private String username;
    /** chat / interview，仅查询 */
    @TableField(exist = false)
    private String scene;
}
