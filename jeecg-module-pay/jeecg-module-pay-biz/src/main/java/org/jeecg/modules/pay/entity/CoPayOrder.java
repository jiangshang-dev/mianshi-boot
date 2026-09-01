package org.jeecg.modules.pay.entity;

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
@TableName("co_pay_order")
@Schema(description = "IAP 支付订单")
public class CoPayOrder implements Serializable {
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
    @Excel(name = "订单号", width = 22)
    private String orderNo;
    @Excel(name = "用户ID", width = 16)
    private Long userId;
    private String planId;
    @Excel(name = "套餐", width = 12)
    private String planCode;
    @Excel(name = "金额分", width = 10)
    private Integer amountFen;
    @Excel(name = "渠道", width = 14)
    private String channel;
    @Excel(name = "状态", width = 10)
    private String status;
    @Excel(name = "IAP商品", width = 18)
    private String iapProductId;
    private String purchaseToken;
    @Excel(name = "华为订单", width = 22)
    private String iapOrderId;
    private String rawPayload;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date paidTime;
    private String failReason;
}
