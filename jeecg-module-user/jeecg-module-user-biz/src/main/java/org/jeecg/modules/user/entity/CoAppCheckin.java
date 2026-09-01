package org.jeecg.modules.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_user_checkin")
public class CoAppCheckin implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Date createTime;
    private String userId;
    private Date checkinDate;
    private Integer streakCount;
}
