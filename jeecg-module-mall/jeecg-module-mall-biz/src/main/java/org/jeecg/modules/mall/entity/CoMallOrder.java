package org.jeecg.modules.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_mall_order")
@Schema(description = "商城订单")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CoMallOrder implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @Excel(name = "订单号", width = 22)
    private String orderNo;
    @Excel(name = "用户ID", width = 16)
    private Long userId;
    @TableField(exist = false)
    @Schema(description = "用户昵称，列表回填")
    private String nickname;
    private String productId;
    @Excel(name = "商品", width = 20)
    private String productName;
    private String coverUrl;
    @Excel(name = "形态", width = 10)
    private String goodsType;
    @Excel(name = "支付", width = 10)
    private String payType;
    private Integer quantity;
    private Integer pointsCost;
    private Integer amountFen;
    private Integer freightFen;
    private Integer payAmountFen;
    @Excel(name = "状态", width = 12)
    @Schema(description = "pending_pay/paid/shipped/received/cancelled")
    private String status;
    private String payChannel;
    private String iapProductId;
    private String iapOrderId;
    private String iapPurchaseToken;
    @TableField(exist = false)
    private String iapType;
    private String receiverName;
    private String receiverPhone;
    private String receiverRegion;
    private String receiverDetail;
    private String logisticsCompany;
    private String logisticsNo;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date paidTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date shipTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date receiveTime;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date cancelTime;
    private String buyerRemark;
    private String adminRemark;
    @Schema(description = "成交后下发的网盘链接")
    private String panUrl;
    @Schema(description = "成交后下发的提取码")
    private String panCode;
}
