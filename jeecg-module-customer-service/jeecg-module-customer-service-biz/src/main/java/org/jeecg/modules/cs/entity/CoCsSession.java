package org.jeecg.modules.cs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_cs_session")
public class CoCsSession implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    private Long userId;
    private String userNickname;
    private String userAvatar;
    private String clientSource;
    /** 客户端 IP */
    private String clientIp;
    /** 设备信息（型号等） */
    private String deviceInfo;
    /** 0排队 1进行中 2已关闭 */
    private Integer status;
    private String agentId;
    private String agentName;
    private String lastMsg;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastMsgTime;
    private Integer unreadUser;
    private Integer unreadAgent;
}
