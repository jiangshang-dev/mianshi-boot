package org.jeecg.modules.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 空间会员套餐（仅订阅制，durationDays 必须大于 0）。
 */
@Data
@TableName("co_space_member_plan")
public class CoSpaceMemberPlan implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private String code;
    private String name;
    private String subtitle;
    /** 有效天数，必须大于 0 */
    private Integer durationDays;
    private Integer priceFen;
    private Integer originalPriceFen;
    private String benefits;
    private Integer sortNo;
    private Integer status;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
    private String remark;
}
