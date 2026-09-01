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
@TableName("co_member_plan")
@Schema(description = "会员套餐")
public class CoMemberPlan implements Serializable {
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
    @Excel(name = "编码", width = 14)
    private String code;
    @Excel(name = "名称", width = 16)
    private String name;
    @Excel(name = "说明", width = 24)
    private String subtitle;
    @Excel(name = "天数", width = 10)
    @Schema(description = "有效天数，0=永久")
    private Integer durationDays;
    @Excel(name = "价格分", width = 10)
    private Integer priceFen;
    @Excel(name = "划线价分", width = 10)
    private Integer originalPriceFen;
    @Excel(name = "IAP商品ID", width = 20)
    private String iapProductId;
    @Excel(name = "IAP类型", width = 16)
    @Schema(description = "auto_sub/nonrenew_sub/nonconsumable")
    private String iapType;
    @Excel(name = "开通奖励积分", width = 12)
    @Schema(description = "开通该套餐一次性奖励积分")
    private Integer bonusPoints;
    @Excel(name = "排序", width = 8)
    private Integer sortNo;
    @Excel(name = "状态", width = 8)
    private Integer status;
    private String remark;
}
