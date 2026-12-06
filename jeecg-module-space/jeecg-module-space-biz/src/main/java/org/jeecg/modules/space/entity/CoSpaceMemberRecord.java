package org.jeecg.modules.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 空间会员开通/续费/退款流水。orderId 唯一，作为支付回调幂等闸门。
 */
@Data
@TableName("co_space_member_record")
public class CoSpaceMemberRecord implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String spaceId;
    private Long userId;
    private String planId;
    private String planCode;
    private String orderId;
    /** purchase/renew/refund/admin_gift/restore */
    private String source;
    private Date startTime;
    private Date endTime;
    private Integer amountFen;
    private String remark;
    private Date createTime;
}
