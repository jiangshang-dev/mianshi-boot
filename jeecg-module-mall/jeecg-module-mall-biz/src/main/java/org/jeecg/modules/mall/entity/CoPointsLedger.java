package org.jeecg.modules.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_points_ledger")
@Schema(description = "积分流水")
public class CoPointsLedger implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private Long userId;
    @TableField(exist = false)
    @Schema(description = "用户昵称，列表回填")
    private String nickname;
    @Schema(description = "正增加负扣减")
    private Integer changeAmount;
    private Integer balanceAfter;
    @Schema(description = "mall_pay/mall_refund/admin_adjust")
    private String bizType;
    private String bizId;
    private String remark;
}
