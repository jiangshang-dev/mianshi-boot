package org.jeecg.modules.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_ai_quota_usage")
public class CoAiQuotaUsage implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private Date createTime;
    private Date updateTime;
    private Long userId;
    private String scene;
    private String periodKey;
    private Integer usedCount;
    private Date lastUseTime;
}
