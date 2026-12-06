package org.jeecg.modules.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 空间会员当前状态聚合。
 */
@Data
@TableName("co_space_member")
public class CoSpaceMember implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private Long userId;
    private String planId;
    private String planCode;
    /** 1 有效 / 2 过期 / 3 已撤销 */
    private Integer status;
    private Date startTime;
    private Date endTime;
    private String lastOrderId;
    private Date createTime;
    private Date updateTime;
}
